package fiveshess;

import java.util.ArrayList;
import java.util.List;

import static fiveshess.Judge.SIZE;

public class AI {
    private static final int WIN = 500_000_000;

    public static Point bingo(int[][] board, ChessmanEnum side, int order) {
        return choose(board, side, order < 11 ? 1 : 3);
    }

    public static Point alpha_beta(int[][] board, ChessmanEnum side) {
        return choose(board, side, 3);
    }

    private static Point choose(int[][] board, ChessmanEnum side, int depth) {
        List<Point> moves = candidates(board);
        Point best = null;
        int score = -WIN;
        for (Point p : moves) {
            if (wins(board, side, p)) return p;
        }
        for (Point p : moves) {
            if (wins(board, side.next(), p)) return p;
        }
        for (Point p : moves) {
            int value = search(board, side, p, depth, score, WIN);
            if (best == null || value > score) {
                best = p;
                score = value;
            }
        }
        return best;
    }

    private static boolean wins(int[][] board, ChessmanEnum side, Point p) {
        board[p.getX()][p.getY()] = side.getCode();
        boolean win = Judge.win(board, side.getCode(), p);
        board[p.getX()][p.getY()] = 0;
        return win;
    }

    // 每一层都从当前落子方的视角计分，换边就取负。
    private static int search(int[][] board, ChessmanEnum side, Point move,
                              int depth, int alpha, int beta) {
        board[move.getX()][move.getY()] = side.getCode();
        try {
            if (Judge.win(board, side.getCode(), move)) return WIN - 4 + depth;
            if (Judge.full(board)) return 0;
            if (depth == 1) {
                int white = Judge.evaluate(board, side);
                return side == ChessmanEnum.WHITE_CHESS ? white : -white;
            }
            for (Point reply : candidates(board)) {
                beta = Math.min(beta, -search(board, side.next(), reply, depth - 1, -beta, -alpha));
                if (beta <= alpha) break;
            }
            return beta;
        } finally {
            board[move.getX()][move.getY()] = 0;
        }
    }

    static List<Point> candidates(int[][] board) {
        List<Point> moves = new ArrayList<>();
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                if (board[x][y] == 0 && nearStone(board, x, y)) moves.add(new Point(x, y));
            }
        }
        if (moves.isEmpty() && !Judge.full(board)) moves.add(new Point(SIZE / 2, SIZE / 2));
        return moves;
    }

    private static boolean nearStone(int[][] board, int x, int y) {
        for (int i = Math.max(0, x - 2); i <= Math.min(SIZE - 1, x + 2); i++) {
            for (int j = Math.max(0, y - 2); j <= Math.min(SIZE - 1, y + 2); j++) {
                if (board[i][j] != 0) return true;
            }
        }
        return false;
    }
}
