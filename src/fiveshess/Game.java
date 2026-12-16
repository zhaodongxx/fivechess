package fiveshess;

import java.util.ArrayList;
import java.util.List;
import static fiveshess.ChessmanEnum.*;
import static fiveshess.Judge.SIZE;

/** 棋局只负责落子、终局和历史，不接触 Swing 或搜索线程。 */
final class Game {
    final ChessmanEnum human;
    Difficulty difficulty;
    private final List<Point> history = new ArrayList<>();
    private final int[][] board = new int[SIZE][SIZE];
    private int cursor;
    private int trialStart;
    private Point[] line;

    Game(ChessmanEnum human, Difficulty difficulty) {
        this.human = human;
        this.difficulty = difficulty;
    }

    int step() { return cursor; }
    int total() { return history.size(); }
    Point move(int index) { return history.get(index); }
    Point last() { return cursor == 0 ? null : move(cursor - 1); }
    Point[] line() { return line; }
    boolean reviewing() { return cursor < total(); }
    boolean finished() { return line != null || cursor == SIZE * SIZE; }
    ChessmanEnum turn() { return cursor % 2 == 0 ? BLACK_CHESS : WHITE_CHESS; }
    boolean humanTurn() { return !reviewing() && !finished() && turn() == human; }

    int[][] snapshot() {
        int[][] copy = new int[SIZE][];
        for (int i = 0; i < SIZE; i++) copy[i] = board[i].clone();
        return copy;
    }

    // 复盘允许查询空点，但不能直接往原谱里落子。
    boolean empty(Point p) {
        return p != null && Judge.inside(p.getX(), p.getY())
                && board[p.getX()][p.getY()] == 0;
    }

    boolean legal(Point p) {
        return !reviewing() && !finished() && empty(p);
    }

    Game trial() {
        if (!reviewing()) throw new IllegalStateException("请先回到想试下的局面");
        Game copy = new Game(turn(), difficulty);
        copy.history.addAll(history.subList(0, cursor));
        copy.seek(cursor);
        copy.trialStart = cursor;
        return copy;
    }

    boolean play(Point p) {
        if (!legal(p)) return false;
        history.add(p);
        seek(total());
        return true;
    }

    // 回放只移动游标，不修改棋谱。到达末尾才恢复实战。
    void seek(int step) {
        if (step < 0 || step > total()) throw new IllegalArgumentException("手数超出棋谱范围");
        while (cursor > step) {
            Point p = move(--cursor);
            board[p.getX()][p.getY()] = 0;
        }
        while (cursor < step) {
            Point p = move(cursor);
            board[p.getX()][p.getY()] = turn().getCode();
            cursor++;
        }
        line = Judge.winningLine(board, turn().next().getCode(), last());
    }

    boolean canUndo() {
        return !reviewing() && total() > trialStart && total() > (human == BLACK_CHESS ? 0 : 1);
    }

    void undo() {
        if (!canUndo()) return;
        // 电脑还在思考时只撤一手；已应答就撤两手。
        seek(cursor - (turn() == human ? 2 : 1));
        history.subList(cursor, total()).clear();
    }
}
