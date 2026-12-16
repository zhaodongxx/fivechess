package fiveshess;

import java.util.Arrays;
import static fiveshess.ChessmanEnum.*;

public final class Regression {
    private static int checks;

    static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    static void at(Point p, int x, int y, String reason) {
        check(p != null && p.getX() == x && p.getY() == y, reason);
    }

    static int[][] middle() {
        int[][] b = new int[15][15];
        int[][] moves = {{7,7},{8,8},{7,9},{7,8},{6,8},{8,6},{9,7},{5,9},{9,8},{6,6},{8,9}};
        for (int i = 0; i < moves.length; i++) b[moves[i][0]][moves[i][1]] = i % 2 + 1;
        return b;
    }

    public static void main(String[] args) throws Exception {
        for (ChessmanEnum side : ChessmanEnum.values()) {
            int color = side.getCode();
            for (int[] d : Judge.DIRECTIONS) {
                int[][] b = new int[15][15];
                int y = d[1] < 0 ? 14 : 0;
                for (int i = 0; i < 6; i++) {
                    b[i * d[0]][y + i * d[1]] = color;
                    check(Judge.win(b, color, new Point(0, y)) == (i >= 4), "edge or overline");
                }
            }
            int[][] b = new int[15][15];
            for (int x : new int[] {0, 1, 3, 4}) b[x][14] = color;
            at(AI.bingo(b, side.next(), 4), 2, 14, "block broken four");
            for (int x = 0; x < 4; x++) b[x][0] = side.next().getCode();
            at(AI.alpha_beta(b, side), 2, 14, "win before block");
            int[][] mid = middle();
            String before = Arrays.deepToString(mid);
            Point move = AI.alpha_beta(mid, side);
            check(move != null && mid[move.getX()][move.getY()] == 0, "legal move");
            check(before.equals(Arrays.deepToString(mid)), "search leaked a stone");
        }
        at(AI.bingo(new int[15][15], BLACK_CHESS, 0), 7, 7, "center opening");
        int[][] draw = new int[15][15];
        for (int x = 0; x < 15; x++) {
            for (int y = 0; y < 15; y++) draw[x][y] = 1 + ((x + 2 * y) % 4) / 2;
        }
        check(Judge.full(draw) && AI.alpha_beta(draw, WHITE_CHESS) == null, "full board");
        System.out.println("PASS " + checks + " checks");
    }
}
