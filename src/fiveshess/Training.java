package fiveshess;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import static fiveshess.ChessmanEnum.*;
import static fiveshess.Theme.*;

/** 独立训练窗口，不修改主窗口的对局。 */
final class Training extends JDialog {
    static final String[] OPENINGS = {
        "H8 I9 G8", "H8 H9 I8", "H8 I9 H10", "H8 H9 I10",
        "H8 I8 G9", "H8 G7 I7", "H8 H7 J8", "H8 G9 G7"
    };
    static final String[] TASKS = {
        "F8 H9 G8 G9 I8 J7 J8 F6",
        "D8 E5 H9 G7 H10 F6 I11 I9",
        "D4 D5 E5 E6 F6 F7 H8 H9",
        "E8 E7 F8 F7 H8 G7 I7 H7",
        "G8 H6 I8 I7 H8 G7",
        "H9 F7 G8 G7 I8 I7 H7 J6"
    };
    private static final String[] GOALS = {"一步成五", "堵住白棋的成五点", "一步成五",
            "堵住白棋的成五点", "制造活四", "制造双活三"};
    static final String[] EXAMPLES = {"H8", "H8", "G7", "D7", "F8", "H8"};

    private final boolean duel;
    private final Difficulty level;
    private final BoardView board = new BoardView(this::answer);
    private final JLabel status = label("", 17, true, INK);
    private final Theme.Button action = new Theme.Button("开始", Style.PRIMARY, this::advance);
    private final Timer clock = new Timer(420, e -> calculate());
    private SwingWorker<AI.Result, Void> worker;
    private Game game;
    private int index, correct;
    private boolean running, answered;

    static Game setup(String moves, Difficulty level) {
        String[] points = moves.split(" ");
        Game g = new Game(points.length % 2 == 0 ? BLACK_CHESS : WHITE_CHESS, level);
        for (String p : points) {
            if (!g.play(Point.parse(p))) throw new IllegalArgumentException("无效棋局 " + p);
        }
        return g;
    }

    static boolean solves(int index, Game game, Point move) {
        Position state = new Position(game.snapshot());
        int p = move.getY() * 15 + move.getX();
        int own = state.scores(game.turn().getCode())[p];
        int rival = state.scores(game.turn().next().getCode())[p];
        switch (index) {
            case 1: case 3: return rival >= Pattern.FIVE;
            case 4: return own >= Pattern.OPEN_FOUR && own < Pattern.FIVE;
            case 5: return own == 7000;
            default: return own >= Pattern.FIVE;
        }
    }

    Training(Component owner, Difficulty level, boolean duel) {
        super(SwingUtilities.getWindowAncestor(owner), duel ? "电脑自我对弈" : "残局闯关 · 战术测评",
                ModalityType.APPLICATION_MODAL);
        this.level = level;
        this.duel = duel;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(PAPER);
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(CARD);
        bar.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        bar.add(status, BorderLayout.CENTER);
        // 训练窗口独立缩放，切换“暂停 / 继续 / 下一题”时保持宽度稳定。
        getContentPane().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) {
                Container content = getContentPane();
                double ratio = Math.max(1, Math.min(2.5,
                        Math.min(content.getWidth() / 820.0, content.getHeight() / 780.0)));
                int pad = (int) Math.round(12 * ratio);
                bar.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));
                status.setFont(Theme.font((int) Math.round(17 * ratio), true));
                action.setFont(Theme.font((int) Math.round(16 * ratio), true));
                int width = action.getFontMetrics(action.getFont()).stringWidth("下一题") + 5 * pad;
                action.setPreferredSize(new Dimension(width, (int) Math.round(44 * ratio)));
                bar.revalidate();
            }
        });
        bar.add(action, BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        setMinimumSize(new Dimension(620, 550));
        setSize(Math.min(820, owner.getWidth()), Math.min(900, owner.getHeight()));
        setLocationRelativeTo(owner);
        clock.setRepeats(false);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { stop(); }
        });
        if (duel) {
            game = setup(OPENINGS[0], level);
            advance();
        } else question();
    }

    private void question() {
        game = setup(TASKS[index], level);
        status.setText((index + 1) + " / " + TASKS.length + "    " + game.turn().getName() + " · " + GOALS[index]);
        action.setText("看答案");
        answered = false;
        board.update(game, null, false, true);
    }

    private void answer(Point move) {
        if (duel || answered) return;
        answered = true;
        boolean pass = move != null && solves(index, game, move);
        if (pass) correct++;
        Point solution = pass ? move : Point.parse(EXAMPLES[index]);
        status.setText((pass ? "正确  " : "参考落点  ") + solution + "    " + GOALS[index]);
        board.update(game, solution, false, false);
        action.setText(index + 1 == TASKS.length ? "看成绩" : "下一题");
    }

    private void advance() {
        if (!duel) {
            if (!answered) answer(null);
            else if (++index < TASKS.length) question();
            else {
                String grade = correct == 6 ? "熟练" : correct >= 4 ? "进阶" : "基础";
                JOptionPane.showMessageDialog(this, "答对 " + correct + " / 6，战术水平 " + grade
                        + "。\n仅评价本组题，不代表正式段位。");
                dispose();
            }
            return;
        }
        if (running) {
            stop();
            status.setText("已暂停 · 第 " + game.step() + " 手");
            action.setText("继续");
        } else {
            if (game.finished()) game = setup(OPENINGS[++index % OPENINGS.length], level);
            running = true;
            action.setText("暂停");
            showGame();
        }
    }

    private void showGame() {
        board.update(game, null, true, false);
        String result = game.line() == null ? "和棋" : game.turn().next().getName() + "获胜";
        status.setText(level + " · 第 " + game.step() + " 手    "
                + (game.finished() ? result : game.turn().getName() + "思考中"));
        if (game.finished()) {
            running = false;
            action.setText("下一局");
        } else clock.restart();
    }

    private void stop() {
        running = false;
        clock.stop();
        if (worker != null) worker.cancel(true);
        worker = null;
    }

    private void calculate() {
        if (!running || worker != null) return;
        int[][] copy = game.snapshot();
        ChessmanEnum side = game.turn();
        worker = new SwingWorker<AI.Result, Void>() {
            @Override protected AI.Result doInBackground() { return AI.think(copy, side, level); }
            @Override protected void done() {
                if (worker != this || isCancelled()) return;
                worker = null;
                try {
                    if (!game.play(get().move)) throw new IllegalStateException("无效落点");
                    showGame();
                } catch (Exception ex) {
                    stop();
                    status.setText("搜索中断");
                    action.setText("重试");
                }
            }
        };
        worker.execute();
    }
}
