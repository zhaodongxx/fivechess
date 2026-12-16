package fiveshess;

/** 不可变坐标，棋盘左上角为 A15，中心为 H8。 */
public final class Point {
    private final int x, y;

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() { return x; }
    public int getY() { return y; }

    @Override public String toString() {
        return String.valueOf((char) ('A' + x)) + (Judge.SIZE - y);
    }

    static Point parse(String text) {
        if (!text.matches("[A-O]([1-9]|1[0-5])")) throw new IllegalArgumentException("无效坐标 " + text);
        return new Point(text.charAt(0) - 'A', Judge.SIZE - Integer.parseInt(text.substring(1)));
    }
}
