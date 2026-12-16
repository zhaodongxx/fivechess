package fiveshess;

import static fiveshess.ChessmanEnum.BLACK_CHESS;

/** 同一批中盘同时供回归测试和跨版本对比使用。每行先黑后白，各 7 手。 */
public final class DefenseBenchmark {
    static final String[][] GAMES = {
        {"F12 H12 E11 E8 G7 H5 D4", "I12 H9 G8 I8 H7 L5 E4"},
        {"G12 E11 G10 H10 I9 G5 K4", "H11 H9 G8 I8 K8 H7 I5"},
        {"E12 H11 G9 I9 H6 F5 J5", "H9 K9 D8 G8 I8 H7 K5"},
        {"E11 E8 F6 H6 E5 K5 K4", "F12 L11 H9 G8 I8 K8 H7"}
    };

    static int[][] game(int index) {
        int[][] board = new int[15][15];
        for (int color = 1; color <= 2; color++) {
            for (String s : GAMES[index][color - 1].split(" ")) {
                Point p = Point.parse(s);
                board[p.getX()][p.getY()] = color;
            }
        }
        return board;
    }

    static int reply(int[][] board, Point black, int depth) {
        Position position = new Position(board);
        position.play(black.getY() * 15 + black.getX(), 1);
        return new ThreatSearch(position, System.nanoTime() + 1_000_000_000L, 100_000)
                .find(2, depth, true);
    }

    public static void main(String[] args) {
        for (int i = 0; i < GAMES.length; i++) {
            Difficulty level = i == 0 ? Difficulty.EASY : Difficulty.NORMAL;
            int[][] board = game(i);
            AI.Result result = AI.think(board, BLACK_CHESS, level);
            int counter = reply(board, result.move, i == 0 ? 3 : 4);
            System.out.printf("#%d %-6s %s  reply=%s  nodes=%d  ms=%d%n", i + 1, level.name(),
                    result.move, counter < 0 ? "-" : Position.point(counter), result.nodes, result.millis);
        }
    }
}
