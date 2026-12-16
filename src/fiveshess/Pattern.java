package fiveshess;

/**
 * 假设在中心落子，看左右各四格。每格三种状态，共 3^8 种棋型。
 * 查表在启动时只算一次，搜索时不用反复扫描棋盘。
 */
final class Pattern {
    static final int THREE = 1_000, FOUR = 10_000, OPEN_FOUR = 100_000, FIVE = 1_000_000;
    static final int[] WEIGHT = {1, 3, 9, 27, 0, 81, 243, 729, 2187};
    static final int[] VALUE = new int[6561];

    static {
        for (int code = 0; code < VALUE.length; code++) {
            int[] line = new int[9];
            for (int i = 0; i < 9; i++) {
                line[i] = i == 4 ? 1 : (code / WEIGHT[i]) % 3;
            }
            VALUE[code] = classify(line);
        }
    }

    // 0 空位，1 己方，2 对方或边界。只检查覆盖中心的五格窗口。
    private static int classify(int[] line) {
        int best = 0, windows = 0;
        for (int start = 0; start <= 4; start++) {
            int stones = 0;
            for (int j = start; j < start + 5; j++) {
                if (line[j] == 2) {
                    stones = -1;
                    break;
                }
                stones += line[j];
            }
            if (stones < 0) continue;
            if (stones > best) {
                best = stones;
                windows = 0;
            }
            if (stones == best) windows++;
        }
        if (best == 5) return FIVE;
        if (best == 4) return winningEnds(line) >= 2 ? OPEN_FOUR : FOUR;
        if (best == 3) {
            // 能一步走成两头均可赢的四，才算活三（包括跳三）。
            for (int i = 0; i < 9; i++) {
                if (line[i] != 0) continue;
                line[i] = 1;
                int ends = winningEnds(line);
                line[i] = 0;
                if (ends >= 2) return THREE;
            }
            return 120;
        }
        return best == 2 ? 12 * windows : windows;
    }

    private static int winningEnds(int[] line) {
        int mask = 0;
        for (int start = 0; start <= 4; start++) {
            int stones = 0, gap = -1;
            for (int j = start; j < start + 5; j++) {
                if (line[j] == 1) stones++;
                if (line[j] == 0) gap = j;
            }
            if (stones == 4 && gap >= 0) mask |= 1 << gap;
        }
        return Integer.bitCount(mask);
    }

    static int combine(int sum) {
        if (sum >= OPEN_FOUR) return sum;
        if (sum >= 2 * FOUR) return OPEN_FOUR;  // 双四
        if (sum >= FOUR + THREE) return 40_000; // 四三
        if (sum >= FOUR) return sum;
        if (sum >= 2 * THREE) return 7_000;     // 双活三
        return sum;
    }
}
