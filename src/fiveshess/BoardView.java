package fiveshess;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import java.util.function.Consumer;

import static fiveshess.Theme.*;

/** 只绘图和转换坐标。棋盘底纹按尺寸缓存，移动鼠标时只需重绘棋子。 */
final class BoardView extends JPanel {
    private Game game;
    private Point hover, hint;
    private boolean numbered = true, interactive;
    private BufferedImage wood;
    private int spacing, x0, y0;

    BoardView(Consumer<Point> onPlay) {
        setOpaque(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                hover = hit(e.getX(), e.getY());
                setCursor(Cursor.getPredefinedCursor(hover == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                repaint();
            }

            @Override public void mouseExited(MouseEvent e) {
                hover = null;
                repaint();
            }

            @Override public void mousePressed(MouseEvent e) {
                Point p = hit(e.getX(), e.getY());
                if (p != null && SwingUtilities.isLeftMouseButton(e)) onPlay.accept(p);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void update(Game current, Point suggestion, boolean numbers, boolean enabled) {
        game = current;
        hint = suggestion;
        numbered = numbers;
        interactive = enabled;
        hover = null;
        repaint();
    }

    private void measure() {
        spacing = Math.max(1, (Math.min(getWidth(), getHeight()) - 10) / 16);
        x0 = getWidth() / 2 - 7 * spacing;
        y0 = getHeight() / 2 - 7 * spacing - 2;
    }

    Point hit(int x, int y) {
        if (!interactive) return null;
        measure();
        int col = Math.round((float) (x - x0) / spacing);
        int row = Math.round((float) (y - y0) / spacing);
        Point p = new Point(col, row);
        double distance = Math.hypot(x - x0 - col * spacing, y - y0 - row * spacing);
        return distance <= spacing * 0.48 && game.legal(p) ? p : null;
    }

    @Override protected void paintComponent(Graphics g) {
        if (game == null) return;
        measure();
        int size = spacing * 16;
        Graphics2D a = smooth(g);
        a.translate(x0, y0);
        if (wood == null || wood.getWidth() != size) wood = background(size);
        a.setColor(new Color(60, 40, 12, 32));
        a.fillRoundRect(-spacing, -spacing + 4, size, size, 25, 25);
        a.drawImage(wood, -spacing, -spacing, null);
        for (int i = 0; i < game.step(); i++) {
            Point p = game.move(i);
            int x = p.getX() * spacing, y = p.getY() * spacing;
            int radius = (int) (spacing * 0.446);
            stone(a, x, y, radius, i % 2 == 0);
            if (i == game.step() - 1) {
                a.setStroke(new BasicStroke(2.4f));
                a.setColor(new Color(0xE35C37));
                a.drawOval(x - radius + 1, y - radius + 1, 2 * radius - 2, 2 * radius - 2);
            }
            if (numbered) {
                a.setFont(new Font("SansSerif", Font.BOLD, Math.round(spacing * (i < 99 ? .36f : .29f))));
                a.setColor(i % 2 == 0 ? Color.WHITE : new Color(0x222823));
                center(a, String.valueOf(i + 1), x, y);
            }
        }
        Point[] line = game.line();
        if (line != null) {
            a.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            a.setColor(new Color(229, 78, 33, 200));
            a.drawLine(line[0].getX() * spacing, line[0].getY() * spacing,
                       line[1].getX() * spacing, line[1].getY() * spacing);
        }
        if (game.reviewing() && hint != null) {
            Point actual = game.move(game.step());
            if (!actual.toString().equals(hint.toString())) marker(a, actual, RED, "实");
        }
        if (hint != null) marker(a, hint, JADE, "荐");
        if (hover != null && interactive) {
            a.setComposite(AlphaComposite.SrcOver.derive(.48f));
            stone(a, hover.getX() * spacing, hover.getY() * spacing, (int) (spacing * .43),
                    game.human == ChessmanEnum.BLACK_CHESS);
        }
        a.dispose();
    }

    private void marker(Graphics2D a, Point p, Color color, String label) {
        int x = p.getX() * spacing, y = p.getY() * spacing, r = spacing / 3;
        a.setColor(color);
        a.fillOval(x - r, y - r, r * 2, r * 2);
        a.setColor(Color.WHITE);
        a.setFont(font(spacing / 3, true));
        center(a, label, x, y - 1);
    }

    static void stone(Graphics2D a, int x, int y, int r, boolean black) {
        a.setColor(new Color(47, 30, 10, 64));
        a.fillOval(x - r + 1, y - r + 2, 2 * r, 2 * r);
        Color[] colors = black
                ? new Color[] {new Color(0x606461), new Color(0x282C2C), new Color(0x101313)}
                : new Color[] {Color.WHITE, new Color(0xFBFAF4), new Color(0xD4D2C9)};
        a.setPaint(new RadialGradientPaint(x - r * .32f, y - r * .42f, r * 1.48f,
                new float[]{0f, .52f, 1f}, colors));
        a.fillOval(x - r, y - r, r * 2, r * 2);
        a.setColor(black ? new Color(0x181B19) : new Color(0xBCBAAE));
        a.setStroke(new BasicStroke(.8f));
        a.drawOval(x - r, y - r, 2 * r, 2 * r);
    }

    private BufferedImage background(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new RoundRectangle2D.Double(0, 0, size, size, 24, 24));
        g.setPaint(new GradientPaint(0, 0, new Color(0xF4D7A0), size, size, new Color(0xDDA967)));
        g.fillRect(0, 0, size, size);
        Random random = new Random(15);
        for (int y = 0; y < size; y++) {
            int offset = random.nextInt(15) - 7;
            g.setColor(y % 3 == 0 ? new Color(255, 240, 188, random.nextInt(40))
                    : new Color(140, 76, 19, random.nextInt(17)));
            g.draw(new CubicCurve2D.Double(0, y, size * .32, y + offset,
                    size * .72, y - offset, size, y));
        }
        g.setColor(new Color(114, 66, 25, 120));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(1, 1, size - 2, size - 2, 23, 23);
        g.translate(spacing, spacing);
        int end = 14 * spacing;
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(11, spacing * 3 / 10)));
        for (int i = 0; i < 15; i++) {
            int at = i * spacing;
            g.setColor(new Color(0x73522E));
            center(g, String.valueOf((char) ('A' + i)), at, end + spacing * .58);
            center(g, String.valueOf(15 - i), -spacing * .59, at);
            g.setColor(new Color(92, 58, 24, 196));
            g.setStroke(new BasicStroke(i == 0 || i == 14 ? 1.8f : 1f));
            g.drawLine(at, 0, at, end);
            g.drawLine(0, at, end, at);
        }
        g.setColor(new Color(0x57391E));
        for (int[] star : new int[][] {{3,3},{3,11},{7,7},{11,3},{11,11}}) {
            g.fillOval(star[0] * spacing - 4, star[1] * spacing - 4, 8, 8);
        }
        g.dispose();
        return image;
    }
}
