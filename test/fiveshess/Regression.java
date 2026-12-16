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
        engine();
        defense();
        GameTest.run();
        InterfaceTest.run();
        System.out.println("PASS " + checks + " checks");
    }

    private static void defense() {
        String[] oldMoves = {"F7", "I10", "K6", "E9"};
        for (int i = 0; i < oldMoves.length; i++) {
            int[][] b = DefenseBenchmark.game(i);
            Difficulty level = i == 0 ? Difficulty.EASY : Difficulty.NORMAL;
            int depth = i == 0 ? 3 : 4;
            check(DefenseBenchmark.reply(b, Point.parse(oldMoves[i]), depth) >= 0, "old counterattack " + i);
            AI.Result answer = AI.search(b, BLACK_CHESS, level, level.depth, 5000);
            check(DefenseBenchmark.reply(b, answer.move, depth) < 0, "avoid forcing line " + i);
        }
        at(AI.counterAfter(DefenseBenchmark.game(1), BLACK_CHESS, Point.parse("I10")),
                7, 7, "explain H8 counter");
        int[][] finalMove = new int[15][15];
        for (int x = 0; x < 4; x++) finalMove[x][0] = 1;
        for (int x = 0; x < 4; x++) finalMove[x][1] = 2;
        check(AI.counterAfter(finalMove, BLACK_CHESS, Point.parse("E15")) == null, "no reply after win");
        // 反色后同样应识别连续威胁。
        int[][] b = DefenseBenchmark.game(1);
        for (int[] col : b) {
            for (int i = 0; i < col.length; i++) if (col[i] != 0) col[i] = 3 - col[i];
        }
        Point white = AI.search(b, WHITE_CHESS, Difficulty.NORMAL, 5, 5000).move;
        check(DefenseBenchmark.reply(DefenseBenchmark.game(1), white, 4) < 0, "reverse colors");

        // 无法救回的棋局也必须给出合法应手。
        int[][] lost = new int[15][15];
        for (int x = 4; x < 8; x++) lost[x][7] = 1;
        Point p = AI.think(lost, WHITE_CHESS, Difficulty.NORMAL).move;
        check(p.getY() == 7 && (p.getX() == 3 || p.getX() == 8), "lost but legal");
    }

    private static void engine() {
        int[][] b = new int[15][15];
        java.util.Random random = new java.util.Random(106);
        Position state = new Position(b);
        int[] order = new int[100];
        for (int i = 0; i < 200; i++) {
            if (i < 100) {
                int p;
                do { p = random.nextInt(225); } while (state.stones[p] != 0);
                order[i] = p;
                state.play(p, i % 2 + 1);
                b[p % 15][p / 15] = i % 2 + 1;
            } else {
                int p = order[199 - i];
                state.undo(p);
                b[p % 15][p / 15] = 0;
            }
            Position rebuilt = new Position(b);
            check(state.hash == rebuilt.hash && state.count == rebuilt.count, "hash after make/unmake");
            check(Arrays.equals(state.nearby, rebuilt.nearby), "neighbors after make/unmake");
            check(Arrays.equals(state.black, rebuilt.black) && Arrays.equals(state.white, rebuilt.white),
                    "incremental patterns");
            int balance = 0;
            for (int p = 0; p < 225; p++) {
                if (state.stones[p] != 0) continue;
                balance += state.black[p] - state.white[p];
                if (i % 10 != 0) continue;
                for (int color = 1; color <= 2; color++) {
                    b[p % 15][p / 15] = color;
                    boolean wins = Judge.win(b, color, Position.point(p));
                    check(wins == (state.scores(color)[p] >= Pattern.FIVE), "line vs table");
                    b[p % 15][p / 15] = 0;
                }
            }
            check(balance == state.balance, "incremental score");
        }
        check(state.hash == 0 && state.balance == 0, "empty restore");
        b[3][7] = b[4][7] = b[6][7] = b[5][5] = b[5][6] = 1;
        b[2][7] = 2;
        state = new Position(b);
        long original = state.hash;
        ThreatSearch vcf = new ThreatSearch(state, System.nanoTime() + 2_000_000_000L, 20000);
        check(vcf.find(1, 3, false) == 7 * 15 + 5, "VCF cross");
        check(original == state.hash, "VCF undo");
        b = new int[15][15];
        b[6][7] = b[8][7] = b[7][6] = b[7][8] = 2;
        state = new Position(b);
        check(state.white[112] == 7000, "double three");
        ThreatSearch vct = new ThreatSearch(state, System.nanoTime() + 2_000_000_000L, 100000);
        check(vct.find(2, 2, false) < 0, "no continuous four");
        check(vct.find(2, 2, true) == 112, "VCT double three");
        at(AI.think(b, WHITE_CHESS, Difficulty.HARD).move, 7, 7, "find winning fork");
        b[0][0] = b[1][0] = b[2][0] = 1;
        check(new ThreatSearch(new Position(b), System.nanoTime() + 2_000_000_000L, 50000)
                .find(2, 2, true) < 0, "do not overlook a counter-four");
        AI.Result timeout = AI.search(middle(), WHITE_CHESS, Difficulty.MASTER, 8, 0);
        check(timeout.depth == 0 && timeout.move != null, "deadline fallback");
        for (Difficulty level : Difficulty.values()) {
            AI.Result r = AI.search(middle(), WHITE_CHESS, level, 3, 1000);
            check(r.move != null && r.depth == 3, "complete depth " + level);
        }
    }
}
