package fiveshess;

import java.awt.*;
import javax.swing.*;

/** 保持棋盘正方形，左右两栏等高，超宽屏将两栏整体居中。 */
final class PlayArea extends JPanel {
    private final JComponent board, sidebar;
    private int percent;

    PlayArea(JComponent board, JComponent sidebar) {
        super(null);
        setOpaque(false);
        this.board = board;
        this.sidebar = sidebar;
        add(board);
        add(sidebar);
    }

    @Override public void doLayout() {
        int margin = Math.max(12, Math.min(36, getWidth() / 65));
        int available = getWidth() - 3 * margin;
        int height = getHeight() - 2 * margin;
        int right = Math.max(320, Math.min(available / 3, height * 2 / 3));
        int size = Math.min(height, available - right);
        int left = (getWidth() - size - margin - right) / 2;
        int top = (getHeight() - size) / 2;
        board.setBounds(left, top, size, size);
        sidebar.setBounds(left + size + margin, top, right, size);
        int next = (int) Math.round(100 * scale(right, size));
        if (next != percent) {
            percent = next;
            resizeControls(sidebar, next / 100f);
        }
    }

    static double scale(int width, int height) {
        return Math.max(1, Math.min(2.4, Math.min(width / 330.0, height / 640.0)));
    }

    private void resizeControls(Container parent, float ratio) {
        if (parent instanceof Theme.Card) {
            int pad = Math.round(16 * ratio);
            ((Theme.Card) parent).setBorder(BorderFactory.createEmptyBorder(pad / 2, pad, pad, pad));
        }
        if (parent.getLayout() instanceof GridLayout) {
            GridLayout grid = (GridLayout) parent.getLayout();
            grid.setHgap(Math.round(7 * ratio));
            grid.setVgap(Math.round(6 * ratio));
        }
        for (Component item : parent.getComponents()) {
            if (item instanceof JLabel || item instanceof Theme.Button) {
                JComponent control = (JComponent) item;
                Font base = (Font) control.getClientProperty("baseFont");
                if (base == null) {
                    base = control.getFont();
                    control.putClientProperty("baseFont", base);
                }
                control.setFont(base.deriveFont(base.getSize2D() * ratio));
                if (control instanceof Theme.Button && control.isPreferredSizeSet()) {
                    control.setPreferredSize(new Dimension(Math.round(86 * ratio), Math.round(25 * ratio)));
                }
            } else if (item instanceof JPanel) {
                resizeControls((JPanel) item, ratio);
            }
        }
    }
}
