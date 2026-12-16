package fiveshess;

import java.util.Random;
import static fiveshess.Judge.SIZE;

/** 搜索专用的可撤销快照。格子编号 = y * 15 + x，黑 1，白 2。 */
final class Position {
    static final int CELLS = SIZE * SIZE;
    static final int CENTER = CELLS / 2;
    private static final long[][] KEYS = new long[3][CELLS];
    private static final int[][] NEIGHBORS = new int[CELLS][];
    private static final int[][] LINES = new int[CELLS][];
    private static final int[][] WEIGHTS = new int[CELLS][];
    private static final int[] WALLS = new int[CELLS * 4];

    static {
        Random random = new Random(20210329L);
        for (int p = 0; p < CELLS; p++) {
            KEYS[1][p] = random.nextLong();
            KEYS[2][p] = random.nextLong();
            int x = p % SIZE, y = p / SIZE;
            int[] around = new int[24], lines = new int[32], weights = new int[32];
            int n = 0, k = 0;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if ((dx != 0 || dy != 0) && Judge.inside(x + dx, y + dy)) {
                        around[n++] = p + dx + dy * SIZE;
                    }
                }
            }
            for (int d = 0; d < 4; d++) {
                int[] axis = Judge.DIRECTIONS[d];
                for (int step = -4; step <= 4; step++) {
                    if (step == 0) continue;
                    int a = x + step * axis[0], b = y + step * axis[1];
                    if (!Judge.inside(a, b)) {
                        WALLS[p * 4 + d] += 2 * Pattern.WEIGHT[4 + step];
                    } else {
                        // 从相邻点看回来，原点在相反方向。
                        lines[k] = (b * SIZE + a) * 4 + d;
                        weights[k++] = Pattern.WEIGHT[4 - step];
                    }
                }
            }
            NEIGHBORS[p] = java.util.Arrays.copyOf(around, n);
            LINES[p] = java.util.Arrays.copyOf(lines, k);
            WEIGHTS[p] = java.util.Arrays.copyOf(weights, k);
        }
    }

    final int[] stones = new int[CELLS];
    final int[] nearby = new int[CELLS];
    final int[] black = new int[CELLS], white = new int[CELLS];
    private final int[] blackLines = WALLS.clone(), whiteLines = WALLS.clone();
    int count;
    long hash;
    int balance; // 所有空位潜力之和，黑减白

    Position(int[][] board) {
        for (int p = 0; p < CELLS; p++) {
            black[p] = white[p] = value(blackLines, p);
        }
        for (int p = 0; p < CELLS; p++) {
            int color = board[p % SIZE][p / SIZE];
            if (color != 0) play(p, color);
        }
    }

    static Point point(int p) {
        return new Point(p % SIZE, p / SIZE);
    }

    int[] scores(int color) {
        return color == 1 ? black : white;
    }

    void play(int p, int color) {
        if (stones[p] != 0) throw new IllegalArgumentException("该处已有棋子");
        balance -= black[p] - white[p];
        stones[p] = color;
        update(p, color, 1);
    }

    void undo(int p) {
        int color = stones[p];
        stones[p] = 0;
        update(p, color, -1);
        balance += black[p] - white[p];
    }

    // 只更新经过落子的四条线，每侧至多四格。撤销是落子的逆运算。
    private void update(int p, int color, int sign) {
        count += sign;
        hash ^= KEYS[color][p];
        for (int q : NEIGHBORS[p]) nearby[q] += sign;
        for (int i = 0; i < LINES[p].length; i++) {
            int line = LINES[p][i], q = line / 4;
            int delta = WEIGHTS[p][i] * sign;
            blackLines[line] += color * delta;
            whiteLines[line] += (3 - color) * delta;
            int old = black[q] - white[q];
            black[q] = value(blackLines, q);
            white[q] = value(whiteLines, q);
            if (stones[q] == 0) balance += black[q] - white[q] - old;
        }
    }

    private static int value(int[] lines, int p) {
        int i = p * 4;
        int[] v = Pattern.VALUE;
        return Pattern.combine(v[lines[i]] + v[lines[i + 1]] + v[lines[i + 2]] + v[lines[i + 3]]);
    }
}
