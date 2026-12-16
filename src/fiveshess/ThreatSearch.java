package fiveshess;

import static fiveshess.Pattern.*;
import static fiveshess.Position.CELLS;

/**
 * 有界的连续威胁证明。进攻方找到一种赢法即可，防守方的所有应对都必须被排除。
 * 超时、达到节点上限或不能证明时返回 -1，交给常规搜索。
 */
final class ThreatSearch {
    private final Position board;
    private final long deadline;
    private final int limit;
    int nodes;

    ThreatSearch(Position board, long deadline, int limit) {
        this.board = board;
        this.deadline = deadline;
        this.limit = limit;
    }

    private boolean stopped() {
        return nodes >= limit || Thread.currentThread().isInterrupted()
                || System.nanoTime() - deadline >= 0;
    }

    int find(int color, int remaining, boolean allowThrees) {
        if (stopped()) return -1;
        nodes++;
        int[] attack = board.scores(color), defense = board.scores(3 - color);
        int mustBlock = -1, fork = -1, dangers = 0;
        for (int p = 0; p < CELLS; p++) {
            if (board.stones[p] != 0) continue;
            if (attack[p] >= FIVE) return p;
            if (defense[p] >= FIVE) {
                mustBlock = p;
                dangers++;
            }
            if (attack[p] >= OPEN_FOUR) fork = p;
        }
        if (dangers > 1 || remaining == 0) return -1;
        if (mustBlock < 0 && fork >= 0) return fork;
        if (mustBlock >= 0 && attack[mustBlock] >= OPEN_FOUR) return mustBlock;

        // 单冲四至少还需要一手，双胜点已由上面的 OPEN_FOUR 判定。
        if (remaining == 1) return -1;
        // 先冲四，再考虑双三和单活三。强制应手也必须能延续威胁。
        for (int pass = 0; pass <= (allowThrees ? 2 : 0); pass++) {
            for (int p = 0; p < CELLS; p++) {
                if (board.stones[p] != 0 || (mustBlock >= 0 && mustBlock != p)) continue;
                int kind = attack[p] >= FOUR ? 0 : attack[p] >= 7000 ? 1 : 2;
                if (attack[p] < THREE || pass != kind) continue;
                if (stopped()) return -1;
                board.play(p, color);
                try {
                    if (allRepliesLose(color, remaining - 1, allowThrees)) return p;
                } finally {
                    board.undo(p);
                }
            }
        }
        return -1;
    }

    private boolean allRepliesLose(int color, int remaining, boolean allowThrees) {
        int[] own = board.scores(color), other = board.scores(3 - color);
        int forced = -1, wins = 0, fork = -1;
        for (int p = 0; p < CELLS; p++) {
            if (board.stones[p] != 0) continue;
            if (other[p] >= FIVE) return false;
            if (own[p] >= OPEN_FOUR) fork = p;
            if (own[p] >= FIVE) {
                forced = p;
                wins++;
            }
        }
        if (wins > 1) return true;
        if (remaining == 0 || (wins == 0 && !allowThrees)) return false;
        if (forced >= 0) return losesAfter(forced, color, remaining, allowThrees);

        // 先试反冲四和直接占据活四点。其余防守若连该点的四条线都没碰到，
        // 攻方仍能在该点形成两个胜点，无需再模拟这条分支。
        if (fork >= 0 && !losesAfter(fork, color, remaining, true)) return false;
        for (int pass = 0; pass < 2; pass++) {
            for (int p = 0; p < CELLS; p++) {
                if (board.stones[p] != 0 || p == fork) continue;
                boolean counter = other[p] >= FOUR;
                if (counter != (pass == 0)) continue;
                if (!counter && fork >= 0 && !affects(p, fork)) continue;
                if (!losesAfter(p, color, remaining, true)) return false;
            }
        }
        return board.count < CELLS;
    }

    private boolean losesAfter(int p, int color, int remaining, boolean allowThrees) {
        board.play(p, 3 - color);
        try {
            return find(color, remaining, allowThrees) >= 0;
        } finally {
            board.undo(p);
        }
    }

    private boolean affects(int p, int target) {
        int dx = Math.abs(p % Judge.SIZE - target % Judge.SIZE);
        int dy = Math.abs(p / Judge.SIZE - target / Judge.SIZE);
        return Math.max(dx, dy) <= 4 && (dx == 0 || dy == 0 || dx == dy);
    }
}
