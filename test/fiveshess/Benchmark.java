package fiveshess;

/** 与旧版使用同一组 11 手中盘，先预热，再重复三次。 */
public final class Benchmark {
    public static void main(String[] args) {
        for (int i = 0; i < 4; i++) {
            report("depth-3/" + i, AI.search(Regression.middle(), ChessmanEnum.WHITE_CHESS,
                    Difficulty.NORMAL, 3, 3000));
        }
        for (Difficulty d : Difficulty.values()) {
            report(d.name(), AI.think(Regression.middle(), ChessmanEnum.WHITE_CHESS, d));
        }
    }

    private static void report(String label, AI.Result result) {
        System.out.printf("%-10s %c%d  depth=%d  nodes=%d  cache=%d  time=%dms%n",
                label, 'A' + result.move.getX(), 15 - result.move.getY(),
                result.depth, result.nodes, result.hits, result.millis);
    }
}
