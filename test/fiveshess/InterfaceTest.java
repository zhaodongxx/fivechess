package fiveshess;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import static fiveshess.Regression.check;
import static fiveshess.ChessmanEnum.*;

/** 在独立的无窗口 Swing 面板上测试，不向用户正在玩的窗口发送输入。 */
final class InterfaceTest {
    private static ChessBoard view;
    private static BoardView board;
    private static Game game;

    static void run() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            view = new ChessBoard();
            checkResizing();
            view.setSize(848, 610);
            layout(view);
            board = find(view, BoardView.class, null);
            check(board != null && board.getWidth() > 400, "board layout");
            BufferedImage image = new BufferedImage(848, 610, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            view.printAll(g);
            g.dispose();
            game = new Game(BLACK_CHESS, Difficulty.MASTER);
            view.replace(game);
            int x = board.getWidth() / 2, y = board.getHeight() / 2 - 2;
            check(board.hit(0, 0) == null && "H8".equals(board.hit(x, y).toString()), "hit test");
            board.dispatchEvent(new MouseEvent(board, MouseEvent.MOUSE_PRESSED,
                    System.currentTimeMillis(), 0, x, y, 1, false, MouseEvent.BUTTON1));
            check(game.total() == 1 && board.hit(x, y) == null, "lock during search");
            click("悔棋");
            check(game.total() == 0 && game.humanTurn(), "undo during search");
            click("提示");
            view.replace(new Game(WHITE_CHESS, Difficulty.NORMAL));
            view.replace(game);
        });
        Thread.sleep(150);
        SwingUtilities.invokeAndWait(() -> {
            check(game.total() == 0, "cancelled work cannot play in new game");
            game = new Game(WHITE_CHESS, Difficulty.EASY);
            view.replace(game);
        });
        awaitOpening();
        SwingUtilities.invokeAndWait(() -> {
            check(game.last().toString().equals("H8") && game.humanTurn(), "AI black");
            click("上一步");
            check(game.step() == 0 && game.total() == 1, "review from start");
            click("分析");
        });
        waitForButton("分析");
        SwingUtilities.invokeAndWait(() -> {
            check(game.step() == 0 && game.total() == 1, "analysis does not play");
            click("从此试下");
            int x = board.getWidth() / 2, y = board.getHeight() / 2 - 2;
            check(board.hit(x, y) != null, "trial accepts alternative move");
            board.dispatchEvent(new MouseEvent(board, MouseEvent.MOUSE_PRESSED,
                    System.currentTimeMillis(), 0, x, y, 1, false, MouseEvent.BUTTON1));
            click("返回原局");
            check(board.hit(x, y) == null && game.reviewing(), "trial returns to review");
            click("最新");
            check(game.step() == 1 && game.humanTurn(), "review to end");
            click("播放");
            click("暂停");
            check(game.reviewing(), "pause at start");
            click("下一步");
            click("大师");
            check(game.difficulty == Difficulty.MASTER && game.total() == 1, "switch level");
            click("提示");
        });
        waitForButton("提示");
        SwingUtilities.invokeAndWait(() -> check(game.total() == 1, "hint does not play"));
    }

    private static void waitForButton(String name) throws Exception {
        for (int i = 0; i < 100; i++) {
            Thread.sleep(30);
            boolean[] done = {false};
            SwingUtilities.invokeAndWait(() -> done[0] = find(view, JButton.class, name).isEnabled());
            if (done[0]) return;
        }
        throw new AssertionError("hint timeout");
    }

    private static void awaitOpening() throws Exception {
        for (int i = 0; i < 100; i++) {
            Thread.sleep(30);
            boolean[] done = {false};
            SwingUtilities.invokeAndWait(() -> done[0] = game.total() == 1);
            if (done[0]) return;
        }
        throw new AssertionError("opening timeout");
    }

    private static void checkResizing() {
        JButton save = find(view, JButton.class, "保存棋谱");
        int compact = 0;
        for (int[] size : new int[][] {{832, 610}, {1366, 720}, {1920, 1040},
                {2560, 1390}, {3440, 900}, {3840, 2060}, {900, 1150}, {832, 610}}) {
            view.setSize(size[0], size[1]);
            layout(view);
            checkButtons(view);
            if (compact == 0) compact = save.getWidth();
            if (size[0] >= 1920) check(save.getWidth() > compact, "header grows");
            if (size[0] == 832) check(save.getWidth() == compact, "no cumulative scaling");
        }
    }

    private static void checkButtons(Container parent) {
        for (Component c : parent.getComponents()) {
            if (c instanceof Theme.Button) {
                JButton b = (JButton) c;
                FontMetrics fm = b.getFontMetrics(b.getFont());
                String name = b.getText();
                check(b.getWidth() >= fm.stringWidth(name) + 8, "text width " + name);
                check(b.getHeight() >= fm.getHeight() + 2, "text height " + name);
                check(new Rectangle(parent.getSize()).contains(b.getBounds()), "clipping " + name);
                for (Component sibling : parent.getComponents()) {
                    if (sibling != b) check(!sibling.getBounds().intersects(b.getBounds()), "overlap " + name);
                }
            } else if (c instanceof Container) checkButtons((Container) c);
        }
    }

    private static void click(String name) {
        JButton button = find(view, JButton.class, name);
        check(button != null && button.isEnabled(), "button: " + name);
        button.doClick(0);
    }

    private static void layout(Container panel) {
        panel.doLayout();
        for (Component c : panel.getComponents()) if (c instanceof Container) layout((Container) c);
    }

    private static <T> T find(Container panel, Class<T> type, String name) {
        for (Component c : panel.getComponents()) {
            if (type.isInstance(c) && (name == null || name.equals(((JButton) c).getText()))) {
                return type.cast(c);
            }
            if (c instanceof Container) {
                T result = find((Container) c, type, name);
                if (result != null) return result;
            }
        }
        return null;
    }
}
