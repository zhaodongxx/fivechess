package fiveshess;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.Random;

/** 统一颜色、字体和按钮画法，无外部主题依赖。 */
final class Theme {
    static final Color INK = new Color(0x193E37), JADE = new Color(0x23705C);
    static final Color PAPER = new Color(0xF2F1EA), CARD = new Color(0xFFFEFA);
    static final Color MUTED = new Color(0x63766E), PALE = new Color(0xE6F0E9);
    static final Color RED = new Color(0xC14D32), GOLD = new Color(0xEAC487);
    static final Color LINE = new Color(0xE2E5DC);

    static Font font(int size, boolean bold) {
        Font f = new Font("Microsoft YaHei", bold ? Font.BOLD : Font.PLAIN, size);
        return f.canDisplay('棋') ? f : new Font("Dialog", f.getStyle(), size);
    }

    static Graphics2D smooth(Graphics g) {
        Graphics2D a = (Graphics2D) g.create();
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return a;
    }

    static void center(Graphics2D g, String s, double x, double y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (x - fm.stringWidth(s) / 2.0),
                (float) (y + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    static class Card extends JPanel {
        Card(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D a = smooth(g);
            a.setColor(new Color(28, 55, 40, 14));
            a.fillRoundRect(0, 2, getWidth(), getHeight() - 2, 24, 24);
            a.setColor(CARD);
            a.fillRoundRect(0, 0, getWidth(), getHeight() - 2, 24, 24);
            a.dispose();
        }
    }

    enum Style { PRIMARY, SECONDARY, TAB, HEADER, PLAIN }

    static class Button extends JButton {
        final Style style;
        private boolean active;

        Button(String name, Style style, Runnable action) {
            super(name);
            this.style = style;
            setFont(font(style == Style.PRIMARY ? 16 : 14, style == Style.PRIMARY));
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setMargin(new Insets(0, 0, 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> action.run());
        }

        void select(boolean selected) {
            active = selected;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D a = smooth(g);
            boolean hover = isEnabled() && (getModel().isRollover() || hasFocus());
            boolean dark = style == Style.PRIMARY || active;
            int w = getWidth(), h = getHeight();
            if (style == Style.HEADER) {
                a.setColor(hover ? new Color(0x407966) : new Color(0x315D52));
            } else if (dark) {
                a.setColor(hover ? INK : JADE);
            } else if (style == Style.PLAIN && !hover) {
                a.setColor(new Color(0, true));
            } else {
                a.setColor(hover ? new Color(0xD7E8DD) : new Color(0xF0F3ED));
            }
            if (isEnabled() && getModel().isPressed()) a.setColor(MUTED);
            int arc = Math.max(12, h / 3);
            a.fillRoundRect(0, 0, w, h, arc, arc);
            if (style == Style.HEADER) {
                a.setColor(new Color(255, 255, 255, 78));
                a.drawRoundRect(1, 1, w - 2, h - 2, arc, arc);
            }
            if (hasFocus()) {
                a.setColor(GOLD);
                a.setStroke(new BasicStroke(2));
                a.drawRoundRect(1, 1, w - 2, h - 2, arc, arc);
            }
            a.setFont(getFont());
            a.setColor(!isEnabled() ? (dark || style == Style.HEADER ? new Color(0xB7CFC4) : new Color(0x83948A)) :
                    dark || style == Style.HEADER ? CARD : INK);
            center(a, getText(), w / 2.0, h / 2.0 - 1);
            a.dispose();
        }
    }

    /** 远山、落日与棋子印记都用矢量绘制。 */
    static final class Banner extends JPanel {
        Banner() { super(null); }

        // 同时考虑宽和高，避免超宽但很矮的窗口被标题栏挤占。
        @Override public Dimension getPreferredSize() {
            Container parent = getParent();
            if (parent == null) return new Dimension(0, 68);
            double scale = Math.min(parent.getWidth() / 1170.0, parent.getHeight() / 760.0);
            return new Dimension(0, (int) Math.round(68 * Math.max(1, Math.min(2.5, scale))));
        }

        @Override public void doLayout() {
            double ratio = getHeight() / 68.0;
            int gap = (int) Math.round(10 * ratio);
            int x = getWidth() - 2 * gap;
            Font face = font((int) Math.round(17 * ratio), true);
            FontMetrics metrics = getFontMetrics(face);
            // 用较长的状态文案预留空间，保存后不引起其他按钮跳动。
            for (int i = getComponentCount() - 1; i >= 0; i--) {
                Button b = (Button) getComponent(i);
                b.setFont(face);
                String text = b.getText().length() > 2 ? "保存棋谱" : b.getText();
                int width = metrics.stringWidth(text) + (int) Math.round(48 * ratio);
                x -= width;
                b.setBounds(x, gap, width, getHeight() - gap * 2);
                x -= gap;
            }
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D a = smooth(g);
            double ratio = getHeight() / 68.0;
            a.scale(ratio, ratio);
            int w = (int) Math.ceil(getWidth() / ratio);
            a.setPaint(new GradientPaint(0, 0, INK, w, 0, new Color(0x255148)));
            a.fillRect(0, 0, w, 68);
            int sun = Math.min(w * 55 / 100, w - 525);
            a.setColor(GOLD);
            a.fillOval(sun - 14, 14, 28, 28);
            Random r = new Random(85);
            for (int layer = 0; layer < 3; layer++) {
                Path2D ridge = new Path2D.Double();
                ridge.moveTo(245, 68);
                for (int x = 245; x < w; x += 4) {
                    double height = 29 - layer * 7 + 10 * Math.sin(x * 0.029 + layer * 2)
                            + 4 * Math.sin(x * 0.077) + r.nextDouble() * 2;
                    ridge.lineTo(x, 68 - height * Math.min(1, (x - 245) / 125.0));
                }
                ridge.lineTo(w, 68);
                a.setColor(new Color[] {new Color(0x618075), new Color(0x3E685E), INK}[layer]);
                a.fill(ridge);
            }
            a.setColor(new Color(0xC55840));
            a.fillRoundRect(24, 15, 38, 38, 10, 10);
            a.setColor(CARD);
            a.setStroke(new BasicStroke(1.3f));
            for (int i = 0; i <= 2; i++) {
                a.drawLine(33 + i * 10, 23, 33 + i * 10, 45);
                a.drawLine(32, 24 + i * 10, 54, 24 + i * 10);
            }
            a.fillOval(38, 29, 10, 10);
            a.setFont(font(23, true));
            a.drawString("松间五子棋", 76, 42);
            a.setFont(font(13, false));
            a.setColor(new Color(0xD3E2D6));
            if (w > 940) a.drawString("自由规则   /   15 × 15", 213, 40);
            a.dispose();
        }
    }
}
