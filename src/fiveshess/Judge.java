package fiveshess;

/** 自由五子棋。坐标从 0 起，棋盘按 board[x][y] 存储。 */
public final class Judge {
    private static final int GRIDS_NUM = Judge.SIZE;
    public static final int SIZE = 15;
    static final int[][] DIRECTIONS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};

    private Judge() {}

    public static boolean inside(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    public static boolean win(int[][] board, int color, Point move) {
        return winningLine(board, color, move) != null;
    }

    /** 返回经过最后一手的连线两个端点，长连也算赢。 */
    static Point[] winningLine(int[][] board, int color, Point move) {
        if (move == null || color == 0) return null;
        int x = move.getX(), y = move.getY();
        if (!inside(x, y) || board[x][y] != color) return null;
        for (int[] d : DIRECTIONS) {
            int dx = d[0], dy = d[1];
            int a = count(board, color, x, y, dx, dy);
            int b = count(board, color, x, y, -dx, -dy);
            if (a + b >= 4) {
                return new Point[] {new Point(x - b * dx, y - b * dy),
                                    new Point(x + a * dx, y + a * dy)};
            }
        }
        return null;
    }

    private static int count(int[][] board, int color, int x, int y, int dx, int dy) {
        int n = 0;
        while (inside(x += dx, y += dy) && board[x][y] == color) n++;
        return n;
    }

    static boolean full(int[][] board) {
        for (int[] column : board) {
            for (int cell : column) if (cell == 0) return false;
        }
        return true;
    }

    public static int evaluate(int[][] chessBoard, ChessmanEnum chessmanEnum) {
        int blackScore = 0;
        int whiteScore = 0;
        for (int i = 0; i < ChessBoard.GRIDS_NUM; i++) {
            for (int j = 0; j < ChessBoard.GRIDS_NUM; j++) {
                if (chessBoard[i][j] == ChessmanEnum.BLACK_CHESS.getCode()) {
                    blackScore += evaluatePoint(chessBoard, i, j, ChessmanEnum.BLACK_CHESS);
                }
                if (chessBoard[i][j] == ChessmanEnum.WHITE_CHESS.getCode()) {
                    whiteScore += evaluatePoint(chessBoard, i, j, ChessmanEnum.WHITE_CHESS);
                }
            }
        }

        return whiteScore - blackScore;
    }

    /**
     * 评估指定位置棋子的分数，分数越高说明该位置越好
     *
     * @param board        棋盘数组
     * @param xi           指定棋子的X轴坐标，从0开始
     * @param yi           指定棋子的Y轴坐标，从0开始
     * @param chessmanEnum 指定棋子的颜色
     * @return 指定位置的棋子的分数
     */
    public static int evaluatePoint(int[][] board, int xi, int yi, ChessmanEnum chessmanEnum) {
        int length = board.length;
        int score = 0;
        if (xi < 0 || xi > length - 1 || yi < 0 || yi > length - 1) {
            return score;
        }

        int limit = 6;
        int code = chessmanEnum.getCode();
        int anotherColorCode = chessmanEnum.next().getCode();

        int count = 1;
        int block = 0;
        int empty = 0;

        // 【-】 右边的点位
        for (int i = 1; i < limit; i++) {
            if (xi + i > length - 1) {
                block++;
                break;
            }
            int point = board[xi + i][yi];
            if (point == 0) {
                if (xi + i + 1 <= length - 1 && board[xi + i + 1][yi] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        // 【-】 左边的点位
        for (int i = 1; i < limit; i++) {
            if (xi - i < 0) {
                block++;
                break;
            }
            int point = board[xi - i][yi];
            if (point == 0) {
                if (xi - i - 1 > 0 && board[xi - i - 1][yi] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        score = evaluateLineScore(count, empty, block);

        // 【|】 上边的点位
        count = 1;
        block = 0;
        empty = 0;
        for (int i = 1; i < limit; i++) {
            if (yi + i > length - 1) {
                block++;
                break;
            }
            int point = board[xi][yi + i];
            if (point == 0) {
                if (yi + i + 1 <= length - 1 && board[xi][yi + i + 1] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        // 【-】 下边的点位
        for (int i = 1; i < limit; i++) {
            if (yi - i < 0) {
                block++;
                break;
            }
            int point = board[xi][yi - i];
            if (point == 0) {
                if (yi - i - 1 > 0 && board[xi][yi - i - 1] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        score = Math.max(evaluateLineScore(count, empty, block), score);

        // 【/】 东北方位的点位
        count = 1;
        block = 0;
        empty = 0;
        for (int i = 1; i < limit; i++) {
            if (yi - i < 0 || xi + i > length - 1) {
                block++;
                break;
            }
            int point = board[xi + i][yi - i];
            if (point == 0) {
                if (xi + i + 1 <= length - 1 && yi - i - 1 > 0 && board[xi + i + 1][yi - i - 1] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        // 【/】 西南方位的点位
        for (int i = 1; i < limit; i++) {
            if (yi + i > length - 1 || xi - i < 0) {
                block++;
                break;
            }
            int point = board[xi - i][yi + i];
            if (point == 0) {
                if (xi - i - 1 > 0 && yi + i + 1 <= length - 1 && board[xi - i - 1][yi + i + 1] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        score = Math.max(evaluateLineScore(count, empty, block), score);

        // 【\】 东南方位的点位
        count = 1;
        block = 0;
        empty = 0;
        for (int i = 1; i < limit; i++) {
            if (yi + i > length - 1 || xi + i > length - 1) {
                block++;
                break;
            }
            int point = board[xi + i][yi + i];
            if (point == 0) {
                if (xi + i + 1 <= length - 1 && yi + i + 1 <= length - 1 && board[xi + i + 1][yi + i + 1] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        // 【/】 西北方位的点位
        for (int i = 1; i < limit; i++) {
            if (yi - i < 0 || xi - i < 0) {
                block++;
                break;
            }
            int point = board[xi - i][yi - i];
            if (point == 0) {
                if (xi - i - 1 > 0 && yi - i - 1 > 0 && board[xi - i - 1][yi - i - 1] == code && empty < 1) {
                    empty++;
                } else {
                    break;
                }
            }
            if (point == anotherColorCode) {
                block++;
                break;
            }
            if (point == code) {
                count++;
            }
        }
        return Math.max(evaluateLineScore(count, empty, block), score);
    }

    /**
     * 评估某一条线的分数
     *
     * @param count 己方颜色棋子的数量 1~9
     * @param empty 己方颜色棋子中空位的数量：0、1
     * @param block 被挡住的边数：0、1、2
     * @return 分数
     */
    public static int evaluateLineScore(int count, int empty, int block) {
        if (empty == 0) {
            if (count >= 5) {
                return ScoreEnum.FIVE.getScore();
            }
            if (block == 0) {
                switch (count) {
                    case 1:
                        return ScoreEnum.ONE.getScore();
                    case 2:
                        return ScoreEnum.TWO.getScore();
                    case 3:
                        return ScoreEnum.THREE.getScore();
                    case 4:
                        return ScoreEnum.FOUR.getScore();
                }
            }
            if (block == 1) {
                switch (count) {
                    case 1:
                        return ScoreEnum.BLOCKED_ONE.getScore();
                    case 2:
                        return ScoreEnum.BLOCKED_TWO.getScore();
                    case 3:
                        return ScoreEnum.BLOCKED_THREE.getScore();
                    case 4:
                        return ScoreEnum.BLOCKED_FOUR.getScore();
                }
            }
            if (block == 2) {
                return 0;
            }
        }

        if (empty == 1) {
            if (count > 4) {
                return ScoreEnum.FOUR.getScore();
            }
            if (block == 0) {
                switch (count) {
                    case 1:
                        return ScoreEnum.ONE.getScore();
                    case 2:
                        return ScoreEnum.EMPTY_TWO.getScore();
                    case 3:
                        return ScoreEnum.EMPTY_THREE.getScore();
                    case 4:
                        return ScoreEnum.EMPTY_FOUR.getScore();
                }
            }
            if (block == 1) {
                switch (count) {
                    case 1:
                        return ScoreEnum.ONE.getScore();
                    case 2:
                        return ScoreEnum.ONE.getScore();
                    case 3:
                        return ScoreEnum.EMPTY_TWO.getScore();
                    case 4:
                        return ScoreEnum.EMPTY_THREE.getScore();
                }
            }
            if (block == 2) {
                return 0;
            }
        }

        return 0;
    }
}
