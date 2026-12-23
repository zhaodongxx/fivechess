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
        int panelHeight = Math.min(height, Math.max(size, Math.min(680, size + 90)));
        int left = (getWidth() - size - margin - right) / 2;
        int top = (getHeight() - size) / 2;
        board.setBounds(left, top, size, size);
        sidebar.setBounds(left + size + margin, (getHeight() - panelHeight) / 2, right, panelHeight);
        int next = (int) Math.round(100 * scale(right, panelHeight));
        if (next != percent) {
            percent = next;
            resizeControls(sidebar, next / 100f);
        }
    }

    static double scale(int width, int height) {
        return Math.max(1, Math.min(2.4, Math.min(width / 315.0, height / 553.0)));
    }

    private void resizeControls(Container parent, float ratio) {
        if (parent instanceof Theme.Card) {
            int pad = Math.round(14 * ratio);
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
                if (control instanceof Theme.Button && parent.getLayout() instanceof BorderLayout) {
                    int text = control.getFontMetrics(control.getFont()).stringWidth("从此试下");
                    control.setPreferredSize(new Dimension(text + Math.round(28 * ratio), 0));
                }
            } else if (item instanceof JPanel) {
                resizeControls((JPanel) item, ratio);
            }
        }
    }

    /** 按行分配高度，标题、滑块与操作按钮各有不同权重。 */
    static final class Rows extends GridLayout {
        private final double[] weights;

        Rows(double... weights) {
            super(weights.length, 1);
            this.weights = weights;
        }

        @Override public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int width = parent.getWidth() - in.left - in.right;
            int available = parent.getHeight() - in.top - in.bottom - (weights.length - 1) * getVgap();
            double total = 0;
            for (double weight : weights) total += weight;
            int y = in.top;
            for (int i = 0; i < weights.length; i++) {
                int h = (int) Math.round(available * weights[i] / total);
                parent.getComponent(i).setBounds(in.left, y, width, h);
                y += h + getVgap();
                available -= h;
                total -= weights[i];
            }
        }
    }
}
