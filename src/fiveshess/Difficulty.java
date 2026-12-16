package fiveshess;

/** 常规搜索深度、每层最多候选数、思考毫秒数、连续威胁最多进攻手数。 */
public enum Difficulty {
    EASY("简单", 2, 8, 180, 0),
    NORMAL("普通", 5, 12, 700, 3),
    HARD("困难", 7, 16, 1600, 5),
    MASTER("大师", 9, 20, 3200, 7);

    final int depth, width, millis, forcing;
    private final String label;

    Difficulty(String label, int depth, int width, int millis, int forcing) {
        this.label = label;
        this.depth = depth;
        this.width = width;
        this.millis = millis;
        this.forcing = forcing;
    }

    @Override public String toString() { return label; }
}
