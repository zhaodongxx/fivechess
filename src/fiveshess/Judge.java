package fiveshess;

/** 自由五子棋。坐标从 0 起，棋盘按 board[x][y] 存储。 */
public final class Judge {
    public static final int SIZE = 15;
    static final int[][] DIRECTIONS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};

    private Judge() {}

    public static boolean inside(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    public static boolean win(int[][] board, int color, Point move) {
        return winningLine(board, color, move) != null;
    }

    /** 返回经过最后一手的连线两个端点，长连也算赢。 */
    static Point[] winningLine(int[][] board, int color, Point move) {
        if (move == null || color == 0) return null;
        int x = move.getX(), y = move.getY();
        if (!inside(x, y) || board[x][y] != color) return null;
        for (int[] d : DIRECTIONS) {
            int dx = d[0], dy = d[1];
            int a = count(board, color, x, y, dx, dy);
            int b = count(board, color, x, y, -dx, -dy);
            if (a + b >= 4) {
                return new Point[] {new Point(x - b * dx, y - b * dy),
                                    new Point(x + a * dx, y + a * dy)};
            }
        }
        return null;
    }

    private static int count(int[][] board, int color, int x, int y, int dx, int dy) {
        int n = 0;
        while (inside(x += dx, y += dy) && board[x][y] == color) n++;
        return n;
    }

    static boolean full(int[][] board) {
        for (int[] column : board) {
            for (int cell : column) if (cell == 0) return false;
        }
        return true;
    }
}
