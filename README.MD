# 松间五子棋

这是我在大学时自学编程时的一个练手项目。现在可以选择黑白棋、与四档难度的电脑对战，并保存和复盘整局。

保留原来的 Java + Swing 技术栈与 `fiveshess.ChessBoard` 入口。15 × 15 自由规则，黑先白后，无禁手，横、竖或斜线达到五子即胜。

## 快速开始

使用 JDK 8 或更新版本，不需要联网或下载依赖。

- Windows 双击 `run.bat`。只打包可运行 `run.bat build`，生成 `target/fivechess.jar`。
- 在 IDEA 中打开仓库，设置 JDK 后运行 `src/fiveshess/ChessBoard.java` 的 main 方法。
- macOS / Linux 或命令行运行方式如下。

```sh
mkdir -p target/app
javac -encoding UTF-8 -d target/app src/fiveshess/*.java
java -cp target/app fiveshess.ChessBoard
```

## 对局与复盘

点击交叉点落子。橙圈标记最后一手，绿色「荐」为提示。切换执色会开始新局，切换难度会保留当前棋局。悔棋退回最近一次轮到你下的位置，电脑思考中也能撤回。

| 操作 | 快捷键 |
| --- | --- |
| 新局 / 悔棋 | Ctrl+N / Ctrl+Z |
| 推荐一手 | H |
| 保存 / 载入 | Ctrl+S / Ctrl+O |
| 上一步 / 下一步 / 最新 | ← / → / End |

拖动进度条或点击「播放」可复盘，回放期间不能落子。点「最新」回到实战。保存会写入整局棋谱，包含执色、难度和双方按顺序落下的坐标。载入时校验每一步，拒绝重复、越界或终局后的落子。

可将下列内容保存为 UTF-8 的 `example.gomoku`。玩家执黑，当前轮到黑棋，可试试提示。

```text
FIVECHESS 1
BLACK_CHESS HARD
H8
H9
I8
I9
K8
F7
L8
G9
```

## 读代码的顺序

| 文件 | 负责的事 |
| --- | --- |
| Game、Point、Judge | 落子、悔棋、回放游标、坐标与胜负 |
| GameRecord | UTF-8 棋谱读写 |
| ChessBoard、BoardView、Theme | 窗口和后台任务、棋盘绘制、样式 |
| Difficulty、AI | 难度参数、迭代加深、Negamax 与 Alpha-Beta 剪枝 |
| Position、Pattern | 增量更新四条线、Zobrist 哈希、棋型查表 |
| ThreatSearch | 有限步数的连续冲四（VCF）和连续威胁（VCT）搜索 |

界面线程持有棋局，电脑只计算快照。换局、回放或悔棋会取消旧任务，并在结果返回时再次核对任务身份。

| 难度 | 常规深度上限 | 每层候选上限 | 思考预算 | 战术预搜索 |
| --- | ---: | ---: | ---: | --- |
| 简单 | 2 | 8 | 180 ms | 一步胜负 |
| 普通 | 5 | 12 | 700 ms | VCF |
| 困难 | 7 | 16 | 1600 ms | VCF + VCT |
| 大师 | 9 | 20 | 3200 ms | VCF + VCT |

深度按单方落子次数计算。优先处理成五、堵四，再从棋子周围两格内选点。每次只保留搜完的一轮，边界处可额外延伸最多 6 次强制防守。开局和直接判断的着法没有常规搜索深度。战术预搜索限制为最多 12,000 个进攻节点，且只占总时间预算的五分之一。以上均为选择性搜索，不保证找到所有必胜路线。

## 测试和性能

Windows 在终端执行 `test.bat`，或执行 `test.bat bench` 追加固定中盘基准。其他系统可运行以下命令。

```sh
mkdir -p target/tests
javac -encoding UTF-8 -d target/tests src/fiveshess/*.java test/fiveshess/*.java
java -Djava.awt.headless=true -cp target/tests fiveshess.Regression
java -cp target/tests fiveshess.Benchmark
```

测试包含边缘长连、断四、先赢后防、连续威胁、随机增量还原、满盘和棋、超时回退、损坏棋谱和 Swing 交互。基准使用相同的 11 手中盘，首轮预热，之后打印三次固定深度及四档难度的落点、完成深度、节点、缓存命中和时间。运行时间受机器和 JVM 预热影响。

## 更新记录

#### 2026-12-16

- 支持黑白任选、四档难度、异步思考、提示、手数开关、棋谱保存与回放。
- 修复终局与黑棋搜索，加入增量评分、置换表、迭代加深与连续威胁搜索。
- 增加跨平台测试与 Windows 启动、打包脚本。

#### 2021-03-29

    - 增加悔棋功能
    - 增加了极大极小值算法
    - 增加α-β剪枝算法，提高性能

#### 2021-03-28

    - 在棋子上增加了序号
    - 调整算法，提高了棋力

#### 2017-02-15

    - 增加人机对战功能

[查看早期版本演示图](https://github.com/zhaodongxx/static/blob/master/demo.jpg)
