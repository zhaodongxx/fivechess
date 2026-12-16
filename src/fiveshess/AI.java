package fiveshess;

import static fiveshess.Pattern.*;
import static fiveshess.Position.*;

/** 一次搜索一个实例，互不共享棋盘、计时器或缓存。 */
public final class AI {
    private static final int WIN = 100_000_000, INF = 200_000_000;
    private static final int EXTRA_BLOCKS = 6;
    private static final int TABLE_SIZE = 1 << 16;
    private final Entry[] table = new Entry[TABLE_SIZE];
    private final Position board;
    private final Difficulty level;
    private final long start = System.nanoTime();
    private final long budget;
    private final int maxDepth;
    private final int[][] moves, priorities;
    private final boolean[] unsafe = new boolean[CELLS];
    private long searchBudget;
    private int rootMove, completed;
    private long nodes, hits;

    public static final class Result {
        public final Point move;
        public final int depth;
        public final long nodes, millis, hits;
        public final String reason;

        Result(Point move, int depth, long nodes, long millis, long hits, String reason) {
            this.move = move;
            this.depth = depth;
            this.nodes = nodes;
            this.millis = millis;
            this.hits = hits;
            this.reason = reason;
        }
    }

    private AI(int[][] source, Difficulty level, int depth, int millis) {
        this.level = level;
        board = new Position(source);
        maxDepth = depth;
        budget = millis * 1_000_000L;
        moves = new int[depth + 1][level.width];
        priorities = new int[depth + 1][level.width];
    }

    public static Result think(int[][] source, ChessmanEnum side, Difficulty level) {
        return search(source, side, level, level.depth, level.millis);
    }

    static Result search(int[][] source, ChessmanEnum side, Difficulty level, int depth, int millis) {
        return new AI(source, level, depth, millis).choose(side.getCode());
    }

    /** 复盘时仅检查原谱下一手留下的反击，不能证明时不作断言。 */
    static Point counterAfter(int[][] source, ChessmanEnum side, Point actual) {
        if (actual == null || Thread.currentThread().isInterrupted()) return null;
        int p = actual.getY() * Judge.SIZE + actual.getX();
        Position position = new Position(source);
        int color = side.getCode();
        if (position.stones[p] != 0 || position.scores(color)[p] >= FIVE) return null;
        position.play(p, color);
        ThreatSearch reply = new ThreatSearch(position, System.nanoTime() + 150_000_000L, 8000);
        int counter = reply.find(3 - color, 4, true);
        return counter < 0 ? null : point(counter);
    }

    // 保留原项目调用入口。
    public static Point bingo(int[][] source, ChessmanEnum side, int order) {
        return think(source, side, Difficulty.NORMAL).move;
    }

    public static Point alpha_beta(int[][] source, ChessmanEnum side) {
        return search(source, side, Difficulty.NORMAL, 3, 700).move;
    }

    private Result result(int p, String reason) {
        return new Result(p < 0 ? null : point(p), completed, nodes,
                          (System.nanoTime() - start) / 1_000_000L, hits, reason);
    }

    private Result choose(int color) {
        if (board.count == CELLS) return result(-1, "和棋");
        if (board.count == 0) return result(CENTER, "天元开局");
        if (board.count == 1) {
            return result(board.stones[CENTER] == 0 ? CENTER : CENTER + 16, "开局应手");
        }
        int count = generate(color, 0, -1);
        int best = moves[0][0]; // 超时也能退回一个合法着法
        if (board.scores(color)[best] >= FIVE) return result(best, "直接成五");
        if (board.scores(3 - color)[best] >= FIVE) return result(best, "阻止成五");
        if (board.scores(color)[best] >= OPEN_FOUR) return result(best, "双向制胜");

        if (level.forcing > 0) {
            ThreatSearch forcing = new ThreatSearch(board, start + budget / 5, 12_000);
            int move = forcing.find(color, level.forcing, false);
            boolean vcf = move >= 0;
            if (!vcf && level != Difficulty.NORMAL) move = forcing.find(color, level.forcing, true);
            nodes += forcing.nodes;
            if (move >= 0) return result(move, vcf ? "连续冲四" : "连续威胁");
        }
        // 给反击检查留出时间。一般只需验证主搜索选出的一个点。
        searchBudget = budget * 4 / 5;
        int original = iterative(color, best);
        int originalDepth = completed;
        best = original;
        searchBudget = budget;
        for (int i = 0; i < count; i++) {
            if (!refuted(color, best)) {
                return result(best, best == original ? explain(color, best) : "防连续威胁");
            }
            unsafe[best] = true;
            if (i + 1 == count || System.nanoTime() - start >= budget) break;
            // 只改变根节点的候选集，子树仍可使用前一轮缓存。
            generate(color, 0, -1);
            best = iterative(color, moves[0][0]);
        }
        completed = originalDepth;
        return result(original, "尽量延缓攻势");
    }

    private int iterative(int color, int best) {
        completed = 0;
        for (int depth = 1; depth <= maxDepth; depth++) {
            try {
                int score = negamax(color, depth, 0, -INF, INF);
                best = rootMove;
                completed = depth;
                if (Math.abs(score) >= WIN - CELLS) break;
            } catch (Expired stop) {
                break; // 只采用完整搜完的一轮
            }
        }
        return best;
    }

    // 查证对手下一手能否发起连续进攻。没有搜完时不排除候选。
    private boolean refuted(int color, int p) {
        if (board.count < 5 || Thread.currentThread().isInterrupted()) return false;
        int depth = Math.min(5, Math.max(3, level.forcing + 1));
        ThreatSearch reply = new ThreatSearch(board, start + budget, 6000);
        board.play(p, color);
        try {
            return reply.find(3 - color, depth, true) >= 0;
        } finally {
            nodes += reply.nodes;
            board.undo(p);
        }
    }

    private String explain(int color, int p) {
        int own = board.scores(color)[p], other = board.scores(3 - color)[p];
        if (own >= 40_000) return "四三进攻";
        if (own >= FOUR) return "冲四抢先";
        if (other >= OPEN_FOUR) return "封堵活四点";
        if (own >= 7000) return "制造双三";
        if (other >= 7000 && other < FOUR) return "防守双三";
        if (other >= FOUR) return "封堵冲四点";
        if (own >= THREE && other >= THREE) return "攻防兼顾";
        if (own >= THREE) return "形成活三";
        if (other >= THREE) return "限制活三";
        return "布局争先";
    }

    private int negamax(int color, int depth, int ply, int alpha, int beta) {
        nodes++;
        if (Thread.currentThread().isInterrupted() || System.nanoTime() - start >= searchBudget) {
            throw new Expired();
        }
        if (board.count == CELLS) return 0;
        if (depth == 0) return settle(color, ply, EXTRA_BLOCKS);
        long key = color == 1 ? board.hash : ~board.hash;
        int slot = ((int) (key ^ (key >>> 32))) & (TABLE_SIZE - 1);
        Entry entry = table[slot];
        int preferred = -1;
        if (entry != null && entry.key == key) {
            if (!unsafe[entry.move] || ply > 0) preferred = entry.move;
            if (ply > 0 && entry.depth >= depth) {
                hits++;
                if (entry.bound == Entry.EXACT) return entry.score;
                if (entry.bound == Entry.LOWER) alpha = Math.max(alpha, entry.score);
                if (entry.bound == Entry.UPPER) beta = Math.min(beta, entry.score);
                if (alpha >= beta) return entry.score;
            }
        }
        int size = generate(color, ply, preferred);
        int[] own = board.scores(color), other = board.scores(3 - color);
        int first = moves[ply][0];
        if (own[first] >= FIVE) return WIN - ply;
        if (other[first] < FIVE && own[first] >= OPEN_FOUR) return WIN - ply - 2;

        int lo = alpha, hi = beta, best = -INF, bestMove = first;
        for (int i = 0; i < size; i++) {
            int p = moves[ply][i];
            board.play(p, color);
            int score;
            try {
                // 主变搜索：后续着法先用窄窗口判断能否超过当前最佳。
                if (i == 0 || depth == 1) {
                    score = -negamax(3 - color, depth - 1, ply + 1, -beta, -alpha);
                } else {
                    score = -negamax(3 - color, depth - 1, ply + 1, -alpha - 1, -alpha);
                    if (score > alpha && score < beta) {
                        score = -negamax(3 - color, depth - 1, ply + 1, -beta, -alpha);
                    }
                }
            } finally {
                board.undo(p);
            }
            if (score > best) {
                best = score;
                bestMove = p;
            }
            alpha = Math.max(alpha, best);
            if (alpha >= beta) break;
        }
        if (ply == 0) rootMove = bestMove;
        int bound = best <= lo ? Entry.UPPER : best >= hi ? Entry.LOWER : Entry.EXACT;
        table[slot] = new Entry(key, depth, best, bestMove, bound);
        return best;
    }

    // 在搜索边界走完强制堵四，避免把必须立刻应对的威胁当成静态优势。
    private int settle(int color, int ply, int extra) {
        int[] own = board.scores(color), other = board.scores(3 - color);
        int block = -1, threats = 0;
        boolean fork = false;
        for (int p = 0; p < CELLS; p++) {
            if (board.stones[p] != 0) continue;
            if (own[p] >= FIVE) return WIN - ply;
            if (own[p] >= OPEN_FOUR) fork = true;
            if (other[p] >= FIVE) {
                block = p;
                threats++;
            }
        }
        if (threats >= 2) return -WIN + ply + 1;
        if (block < 0 && fork) return WIN - ply - 2;
        if (block >= 0 && extra > 0) {
            nodes++;
            board.play(block, color);
            try {
                return -settle(3 - color, ply + 1, extra - 1);
            } finally {
                board.undo(block);
            }
        }
        int score = color == 1 ? board.balance : -board.balance;
        if (block >= 0) score += other[block] - own[block];
        return Math.max(-WIN / 2, Math.min(WIN / 2, score));
    }

    // 先处理必胜、必防，再按攻防价值排序。每层复用定长数组。
    private int generate(int color, int ply, int preferred) {
        int[] own = board.scores(color), other = board.scores(3 - color);
        int[] list = moves[ply], rank = priorities[ply];
        int block = -1, fork = -1, size = 0;
        for (int p = 0; p < CELLS; p++) {
            if (board.stones[p] != 0 || board.nearby[p] == 0) continue;
            if (ply == 0 && unsafe[p]) continue;
            if (own[p] >= FIVE) {
                list[0] = p;
                return 1;
            }
            if (other[p] >= FIVE) block = p;
            if (own[p] >= OPEN_FOUR) fork = p;
            int value = own[p] * 11 + other[p] * 10;
            if (p == preferred) value += 30_000_000;
            if (size == list.length && value <= rank[size - 1]) continue;
            int j = Math.min(size, list.length - 1);
            while (j > 0 && value > rank[j - 1]) {
                rank[j] = rank[j - 1];
                list[j] = list[j - 1];
                j--;
            }
            rank[j] = value;
            list[j] = p;
            if (size < list.length) size++;
        }
        if (block >= 0 || fork >= 0) {
            list[0] = block >= 0 ? block : fork;
            return 1;
        }
        return size;
    }

    private static final class Entry {
        static final int EXACT = 0, LOWER = 1, UPPER = 2;
        final long key;
        final int depth, score, move, bound;

        Entry(long key, int depth, int score, int move, int bound) {
            this.key = key;
            this.depth = depth;
            this.score = score;
            this.move = move;
            this.bound = bound;
        }
    }

    private static final class Expired extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
