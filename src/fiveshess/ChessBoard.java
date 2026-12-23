package fiveshess;

import javax.swing.*;
import java.nio.file.Path;
import java.awt.*;
import java.awt.event.*;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.Locale;
import static fiveshess.ChessmanEnum.*;
import static fiveshess.Theme.*;
import static fiveshess.Theme.Button;

/** 游戏入口。棋局和界面始终在 Swing 事件线程更新，后台线程只读棋盘快照。 */
public final class ChessBoard extends JPanel {
    public static final int GRIDS_NUM = Judge.SIZE;
    private Game original; // 试下时保留原局和回放位置
    private Game game = new Game(BLACK_CHESS, Difficulty.NORMAL);
    private final BoardView board = new BoardView(this::play);
    private final Status status = new Status();
    private SwingWorker<AI.Result, Void> worker;
    private AI.Result stats;
    private Point hint, counter;
    private boolean numbers = true, updatingSlider;
    private String error;
    private final Timer replay = new Timer(800, e -> seek(game.step() + 1));

    private final Button black = new Button("执黑 · 先手", Style.TAB, () -> switchColor(BLACK_CHESS));
    private final Button white = new Button("执白 · 后手", Style.TAB, () -> switchColor(WHITE_CHESS));
    private final Button[] levels = new Button[Difficulty.values().length];
    private final Button undo = new Button("悔棋", Style.SECONDARY, this::undo);
    private final Button suggest = new Button("提示", Style.SECONDARY, this::suggest);
    private final Button number = new Button("手数", Style.SECONDARY, this::toggleNumbers);
    private final Button trial = new Button("从此试下", Style.SECONDARY, this::toggleTrial);
    private final Button previous = new Button("上一步", Style.PLAIN, () -> manualSeek(game.step() - 1));
    private final Button next = new Button("下一步", Style.PLAIN, () -> manualSeek(game.step() + 1));
    private final Button auto = new Button("播放", Style.SECONDARY, this::toggleReplay);
    private final Button live = new Button("最新", Style.PLAIN, () -> manualSeek(game.total()));
    private final Button restartButton = new Button("开始新局", Style.PRIMARY, () -> restart(game.human));
    private final Button saveButton = header("保存棋谱", () -> files(true));
    private final Timer saved = new Timer(2000, e -> saveButton.setText("保存棋谱"));
    private final Button loadButton = header("载入棋谱", () -> files(false));
    private final JSlider slider = new JSlider(0, 0, 0);
    private final JLabel progress = label("0 / 0", 13, false, MUTED);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("松间五子棋");
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setContentPane(new ChessBoard());
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int height = Math.min(830, screen.height - 16);
            frame.setMinimumSize(new Dimension(848, 650));
            frame.setSize(Math.min(screen.width, height + 269), height);
            frame.setLocationRelativeTo(null);
            if (java.util.Arrays.asList(args).contains("--maximized")) frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setVisible(true);
        });
    }

    public ChessBoard() {
        super(new BorderLayout());
        setBackground(PAPER);
        Banner banner = new Banner();
        saved.setRepeats(false);
        banner.add(header("训练", this::training));
        banner.add(saveButton);
        banner.add(loadButton);
        banner.add(header("帮助", this::help));
        add(banner, BorderLayout.NORTH);

        JPanel sidebar = panel(new GridBagLayout());
        addCard(sidebar, status, 0, 0.34);
        addCard(sidebar, controls(), 1, 0.42);
        addCard(sidebar, timeline(), 2, 0.24);
        add(new PlayArea(board, sidebar), BorderLayout.CENTER);
        bind("control Z", this::undo);
        bind("control N", () -> restart(game.human));
        bind("control S", () -> files(true));
        bind("control O", () -> files(false));
        bind("H", this::suggest);
        bind("LEFT", () -> manualSeek(game.step() - 1));
        bind("RIGHT", () -> manualSeek(game.step() + 1));
        bind("END", () -> manualSeek(game.total()));
        refresh();
    }

    private static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private Button header(String text, Runnable action) {
        return new Button(text, Style.HEADER, action);
    }

    private void bind(String key, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    private void addCard(JPanel panel, JComponent card, int row, double weight) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 1;
        c.weighty = weight;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(row == 0 ? 4 : 10, 0, 0, 0);
        card.setMinimumSize(new Dimension(0, 0));
        card.setPreferredSize(new Dimension(0, 0));
        panel.add(card, c);
    }

    private JPanel row(Component... children) {
        JPanel p = panel(new GridLayout(1, children.length, 6, 0));
        for (Component child : children) p.add(child);
        return p;
    }

    private JPanel controls() {
        Card card = new Card(new PlayArea.Rows(1, .62, 1, 1, 1.1));
        card.setBorder(BorderFactory.createEmptyBorder(12, 17, 16, 17));
        card.add(row(black, white));
        JPanel title = panel(new BorderLayout());
        title.add(label("电脑难度", 14, true, INK), BorderLayout.WEST);
        title.add(label("可随时切换", 12, false, MUTED), BorderLayout.EAST);
        card.add(title);
        for (Difficulty level : Difficulty.values()) {
            levels[level.ordinal()] = new Button(level.toString(), Style.TAB, () -> changeLevel(level));
        }
        card.add(row(levels));
        card.add(row(undo, suggest, number));
        card.add(restartButton);
        black.setToolTipText("切换执子会开始新局");
        white.setToolTipText(black.getToolTipText());
        undo.setToolTipText("撤回至上一次由你落子的位置  Ctrl+Z");
        number.setToolTipText("显示或隐藏棋子序号");
        suggest.setToolTipText("为当前局面推荐一手  H");
        return card;
    }

    private JPanel timeline() {
        Card card = new Card(new PlayArea.Rows(1, .65, 1.1));
        card.setBorder(BorderFactory.createEmptyBorder(8, 17, 13, 17));
        JPanel title = panel(new BorderLayout());
        title.add(label("棋局回放", 15, true, INK), BorderLayout.WEST);
        trial.setToolTipText("回到之前的任意一步，从轮到的一方试下，原棋谱会保留");
        title.add(trial, BorderLayout.EAST);
        progress.setHorizontalAlignment(SwingConstants.CENTER);
        title.add(progress, BorderLayout.CENTER);
        card.add(title);
        slider.setOpaque(false);
        slider.setFocusable(false);
        slider.setForeground(JADE);
        slider.setUI(new TimelineUI(slider));
        slider.addChangeListener(e -> {
            if (!updatingSlider) manualSeek(slider.getValue());
        });
        card.add(slider);
        card.add(row(previous, auto, next, live));
        return card;
    }

    private void play(Point p) {
        if (!game.humanTurn() || !game.legal(p)) return;
        cancel();
        game.play(p);
        resume();
    }

    private void switchColor(ChessmanEnum color) {
        if (game.human != color) restart(color);
    }

    private void restart(ChessmanEnum human) {
        if (original != null || !confirmReplace()) return;
        replace(new Game(human, game.difficulty));
    }

    private boolean confirmReplace() {
        replay.stop();
        refresh();
        return game.total() == 0 || game.finished() || JOptionPane.showConfirmDialog(this,
                "当前棋局会被替换，是否继续？", "确认换局",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    void replace(Game newGame) {
        cancel();
        replay.stop();
        game = newGame;
        stats = null;
        resume();
    }

    private void changeLevel(Difficulty level) {
        if (game.difficulty == level) return;
        cancel();
        game.difficulty = level;
        resume();
    }

    private void undo() {
        if (!game.canUndo()) return;
        cancel();
        game.undo();
        stats = null;
        resume();
    }

    private void toggleNumbers() {
        numbers = !numbers;
        refresh();
    }

    private void suggest() {
        if (worker != null || !(game.humanTurn() || game.reviewing())) return;
        replay.stop();
        search(true);
    }

    private void toggleTrial() {
        if (original != null) {
            Game saved = original;
            original = null;
            replace(saved);
        } else if (game.reviewing()) {
            original = game;
            Point recommendation = hint;
            AI.Result analysis = stats;
            replace(game.trial());
            if (recommendation != null) {
                hint = recommendation;
                stats = analysis;
                refresh();
            }
        }
    }

    private void cancel() {
        if (worker != null) worker.cancel(true);
        worker = null;
        if (hint != null) stats = null;
        hint = null;
        counter = null;
        error = null;
    }

    private void resume() {
        if (!game.reviewing() && !game.finished() && game.turn() != game.human) search(false);
        else refresh();
    }

    private void search(boolean forHint) {
        stats = null;
        hint = null;
        counter = null;
        error = null;
        int[][] copy = game.snapshot();
        ChessmanEnum side = game.turn();
        Difficulty level = game.difficulty;
        Point actual = game.reviewing() ? game.move(game.step()) : null;
        worker = new SwingWorker<AI.Result, Void>() {
            private Point reply;

            @Override protected AI.Result doInBackground() {
                AI.Result result = AI.think(copy, side, level);
                if (actual != null && !actual.toString().equals(result.move.toString())) {
                    reply = AI.counterAfter(copy, side, actual);
                }
                return result;
            }

            @Override protected void done() {
                // 悔棋、换局、换档、回放之后，旧任务即使迟到也不能再落子。
                if (this != worker || isCancelled()) return;
                worker = null;
                try {
                    AI.Result result = get();
                    if (!game.empty(result.move)) throw new IllegalStateException("无效落子");
                    stats = result;
                    counter = reply;
                    if (forHint) hint = result.move;
                    else game.play(result.move);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    error = "搜索已中断";
                } catch (ExecutionException | IllegalStateException ex) {
                    error = "搜索失败，请切换难度或悔棋";
                    ex.printStackTrace();
                }
                refresh();
            }
        };
        worker.execute();
        refresh();
    }

    private void manualSeek(int step) {
        replay.stop();
        seek(step);
    }

    private void seek(int step) {
        if (step < 0 || step > game.total()) {
            refresh();
            return;
        }
        cancel();
        game.seek(step);
        stats = null;
        if (!game.reviewing()) replay.stop();
        resume();
    }

    private void toggleReplay() {
        if (game.total() == 0) return;
        if (replay.isRunning()) replay.stop();
        else {
            if (!game.reviewing()) seek(0);
            replay.start();
        }
        refresh();
    }

    private void refresh() {
        board.update(game, hint, numbers, game.humanTurn());
        black.select(game.human == BLACK_CHESS);
        white.select(game.human == WHITE_CHESS);
        for (Difficulty d : Difficulty.values()) levels[d.ordinal()].select(game.difficulty == d);
        number.select(numbers);
        undo.setEnabled(game.canUndo());
        boolean trying = original != null;
        black.setEnabled(!trying);
        white.setEnabled(!trying);
        loadButton.setEnabled(!trying);
        restartButton.setEnabled(!trying);
        suggest.setText(game.reviewing() ? "分析" : "提示");
        suggest.setEnabled((game.humanTurn() || game.reviewing()) && worker == null);
        trial.setText(trying ? "返回原局" : "从此试下");
        trial.setEnabled(trying || game.reviewing());
        trial.select(trying);
        previous.setEnabled(game.step() > 0);
        next.setEnabled(game.reviewing());
        live.setEnabled(game.reviewing());
        auto.setEnabled(game.total() > 0);
        auto.setText(replay.isRunning() ? "暂停" : "播放");
        progress.setText(game.step() + " / " + game.total() + " 手");
        updatingSlider = true;
        slider.setMaximum(game.total());
        slider.setValue(game.step());
        slider.setEnabled(game.total() > 0);
        updatingSlider = false;
        status.repaint();
    }

    private void training() {
        replay.stop();
        refresh();
        Object[] choices = {"残局测评", "电脑对弈", "开局库", "取消"};
        int choice = JOptionPane.showOptionDialog(this, "选择训练项目 · 当前难度 " + game.difficulty,
                "训练", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
        if (choice == 0 || choice == 1) {
            new Training(this, game.difficulty, choice == 1).setVisible(true);
        } else if (choice == 2) {
            if (original != null) {
                JOptionPane.showMessageDialog(this, "请先返回原局再切换开局。");
                return;
            }
            String moves = (String) JOptionPane.showInputDialog(this, "选择前三手，之后由你执白",
                    "开局库", JOptionPane.PLAIN_MESSAGE, null, Training.OPENINGS, Training.OPENINGS[0]);
            if (moves != null && confirmReplace()) replace(Training.setup(moves, game.difficulty));
        }
    }

    private void files(boolean save) {
        if (!save && original != null) return;
        replay.stop();
        refresh();
        Library library = Library.documents();
        try {
            if (save) {
                Path file = library.save(game, original != null);
                saveButton.setToolTipText(file.toString());
                saveButton.setText("已保存 ✓");
                saved.restart();
                return;
            }
            java.util.List<Path> games = library.recent();
            if (games.isEmpty()) {
                JOptionPane.showMessageDialog(this, "暂无棋谱。点击「保存棋谱」即可收藏当前对局。");
                return;
            }
            String[] names = games.stream().map(p -> p.getFileName().toString().replace(".gomoku", ""))
                    .toArray(String[]::new);
            JList<String> list = new JList<>(names);
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            list.setSelectedIndex(0);
            list.setFixedCellHeight(44);
            list.setVisibleRowCount(Math.min(7, games.size()));
            list.setFont(font(16, false));
            list.setSelectionBackground(JADE);
            list.setSelectionForeground(CARD);
            int answer = JOptionPane.showOptionDialog(this, new JScrollPane(list), "我的棋谱 · 最近保存优先",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                    new String[]{"载入对局", "取消"}, "载入对局");
            if (answer == 0 && list.getSelectedIndex() >= 0) {
                Game loaded = GameRecord.load(games.get(list.getSelectedIndex()));
                if (confirmReplace()) replace(loaded);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "棋谱读写失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void help() {
        JOptionPane.showMessageDialog(this,
                "黑先白后，横、竖或斜线连成五子及以上即胜，无禁手。\n"
                + "橙圈标记最新落子。提示只推荐位置，不自动落子。\n"
                + "切换执子会重新开局。切换难度保留棋局。\n"
                + "拖动进度条可回看棋局，点「最新」回到实战。保存包含完整棋谱。\n\n"
                + "回放中按 H 分析当前一手，橙色「实」是原谱下一手，绿色「荐」是推荐。\n"
                + "「从此试下」可走另一条路线，点「返回原局」丢弃试下并恢复原棋谱。\n\n"
                + "保存后在「载入棋谱」中选择最近对局，文件保存在文档下的松间五子棋／棋谱。\n"
                + "Ctrl+N 新局      Ctrl+Z 悔棋      H 提示\n"
                + "Ctrl+S 保存      Ctrl+O 载入      左右键逐手回放      End 最新",
                "玩法与快捷键", JOptionPane.PLAIN_MESSAGE);
    }

    private String message() {
        if (error != null) return error;
        if (game.reviewing()) {
            if (worker != null) return "正在分析";
            return game.turn().getName() + (hint == null ? "待落子" : " · 第 " + (game.step() + 1) + " 手");
        }
        if (game.finished()) {
            if (game.line() == null) return "和棋";
            return game.turn().next() == game.human ? "你赢了" : "电脑获胜";
        }
        if (worker != null) return game.humanTurn() ? "正在分析" : "电脑思考中";
        return hint == null ? (original == null ? "轮到你落子" : "试下 · 轮到你") : "推荐 " + hint;
    }

    private final class Status extends Card {
        Status() { super(null); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D a = smooth(g);
            double scale = PlayArea.scale(getWidth(), (getHeight() - 2) * 3);
            a.scale(scale, scale);
            int w = (int) (getWidth() / scale), h = (int) ((getHeight() - 2) / scale);
            a.setColor(error == null ? INK : RED);
            a.setFont(font(error == null ? 21 : 15, true));
            a.drawString(message(), 19, (int) (h * .18));
            a.setColor(PALE);
            a.fillRoundRect(w - 104, (int) (h * .12) - 13, 86, 26, 20, 20);
            a.setColor(JADE);
            a.setFont(font(12, true));
            center(a, game.last() == null ? "黑棋先行" : "上手  " + game.last(), w - 61, h * .12);
            int y = (int) (h * .35);
            if (game.reviewing()) {
                a.setFont(font(15, true));
                a.setColor(RED);
                a.drawString("实战  " + game.move(game.step()), 22, y + 5);
                a.setColor(JADE);
                if (hint != null) {
                    boolean same = hint.toString().equals(game.move(game.step()).toString());
                    a.drawString((same ? "与推荐一致  " : "推荐  ") + hint, w / 2 + 8, y + 5);
                } else {
                    a.setFont(font(13, false));
                    a.drawString(worker == null ? "按 H 分析这一步" : "正在计算推荐点", w / 2 + 5, y + 5);
                }
            } else {
                for (int i = 0; i < 2; i++) {
                    int x = i == 0 ? 32 : w - 126;
                    ChessmanEnum color = i == 0 ? game.human : game.human.next();
                    BoardView.stone(a, x, y, 12, color == BLACK_CHESS);
                    a.setFont(font(14, true));
                    a.setColor(INK);
                    a.drawString(i == 0 ? "玩家" : "电脑", x + 21, y + 5);
                    a.setColor(MUTED);
                    a.setFont(font(13, false));
                    a.drawString(color.getName(), x + 57, y + 5);
                }
                a.setFont(new Font("SansSerif", Font.BOLD, 11));
                center(a, "VS", w / 2, y);
            }
            a.setColor(LINE);
            a.drawLine(18, h / 2, w - 18, h / 2);
            a.setColor(MUTED);
            a.setFont(font(13, false));
            boolean advising = hint != null || (worker != null && game.humanTurn());
            String title = game.reviewing() ? "复盘分析" : advising ? "提示分析" : "电脑分析";
            a.drawString(title, 19, (int) (h * .64));
            String detail = stats != null ? stats.reason : worker != null ? "搜索中" : "等待搜索";
            if (counter != null) {
                detail = "实战后" + game.turn().next().getName() + "可走 " + counter + " 连攻";
            }
            a.setColor(counter == null ? JADE : RED);
            a.drawString(detail, w - 19 - a.getFontMetrics().stringWidth(detail), (int) (h * .64));
            String[] labels = {"完成深度", "搜索节点", "用时"};
            String[] values = stats == null ? new String[]{"—", "—", "—"} :
                    new String[]{stats.depth == 0 ? (stats.nodes == 0 ? "直判" : "战术") : stats.depth + " 层",
                            String.format(Locale.ROOT, "%,d", stats.nodes), stats.millis + " ms"};
            for (int i = 0; i < 3; i++) {
                double x = w * (i + .5) / 3;
                a.setColor(INK);
                a.setFont(font(16, true));
                center(a, values[i], x, h * .78);
                a.setColor(MUTED);
                a.setFont(font(12, false));
                center(a, labels[i], x, h * .91);
            }
            a.dispose();
        }
    }

    private static final class TimelineUI extends javax.swing.plaf.basic.BasicSliderUI {
        TimelineUI(JSlider slider) { super(slider); }
        @Override public void paint(Graphics g, JComponent c) {
            calculateGeometry();
            super.paint(g, c);
        }
        @Override protected Dimension getThumbSize() {
            int d = Math.max(14, Math.min(32, slider.getWidth() / 21));
            return new Dimension(d, d);
        }
        @Override public void paintTrack(Graphics g) {
            Graphics2D a = smooth(g);
            int y = trackRect.y + trackRect.height / 2 - 2;
            a.setColor(LINE);
            a.fillRoundRect(trackRect.x, y, trackRect.width, 4, 4, 4);
            a.setColor(JADE);
            a.fillRoundRect(trackRect.x, y, thumbRect.x + thumbRect.width / 2 - trackRect.x, 4, 4, 4);
            a.dispose();
        }
        @Override public void paintThumb(Graphics g) {
            Graphics2D a = smooth(g);
            a.setColor(slider.isEnabled() ? JADE : MUTED);
            a.fillOval(thumbRect.x, thumbRect.y, thumbRect.width, thumbRect.height);
            a.dispose();
        }
    }
}
