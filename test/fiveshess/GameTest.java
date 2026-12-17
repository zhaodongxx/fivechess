package fiveshess;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import static fiveshess.Regression.check;
import static fiveshess.ChessmanEnum.*;

/** 棋局、棋谱及回放的边界条件。 */
final class GameTest {
    static void run() throws IOException {
        for (String opening : Training.OPENINGS) {
            check(Training.setup(opening, Difficulty.NORMAL).humanTurn(), "play after opening");
        }
        for (int i = 0; i < Training.TASKS.length; i++) {
            Game task = Training.setup(Training.TASKS[i], Difficulty.NORMAL);
            Point solution = Point.parse(Training.EXAMPLES[i]);
            check(task.legal(solution) && Training.solves(i, task, solution), "puzzle " + i);
        }
        Game game = new Game(BLACK_CHESS, Difficulty.HARD);
        check(!game.play(new Point(-1, 3)), "outside");
        check(game.play(Point.parse("H8")), "first");
        check(!game.play(Point.parse("H8")), "occupied");
        game.undo();
        check(game.humanTurn() && game.total() == 0, "undo before reply");
        for (String move : "A1 A2 B1 B2 C1 C2 D1 D2 E1".split(" ")) {
            check(game.play(Point.parse(move)), "play " + move);
        }
        check(game.finished() && game.line() != null, "winning move");
        check(!game.play(Point.parse("E2")), "cannot play after win");
        Path folder = Files.createTempDirectory("gomoku-library");
        Library library = new Library(folder);
        check(library.recent().isEmpty(), "empty library");
        Path first = library.save(game, false);
        Path second = library.save(game, false);
        check(!first.equals(second) && library.recent().size() == 2, "preserve both saves");
        Files.setLastModifiedTime(first, java.nio.file.attribute.FileTime.fromMillis(1000));
        check(library.recent().get(0).equals(second), "newest first");
        check(GameRecord.load(second).finished(), "restore from library");
        Files.delete(first);
        Files.delete(second);
        Files.delete(folder);
        game.seek(3);
        check(!game.finished() && game.reviewing() && !game.canUndo(), "reviewing");
        check(!game.play(Point.parse("O15")), "history protected");
        Game alternate = game.trial();
        check(alternate.human == WHITE_CHESS && alternate.humanTurn(), "try as player to move");
        check(!alternate.canUndo() && alternate.total() == 3, "locked trial prefix");
        check(alternate.play(Point.parse("O15")), "play another line");
        alternate.undo();
        check(alternate.total() == 3 && game.total() == 9 && game.step() == 3, "independent histories");
        check(game.move(3).toString().equals("B2"), "next actual move preserved");
        Path temp = Files.createTempFile("fivechess-test-", ".gomoku");
        try {
            GameRecord.save(game, temp);
            Game loaded = GameRecord.load(temp);
            check(loaded.total() == 9 && loaded.finished() && loaded.human == BLACK_CHESS
                    && loaded.difficulty == Difficulty.HARD, "full game roundtrip");
            check(loaded.last().toString().equals("E1"), "coordinate roundtrip");
            loaded.undo();
            check(loaded.step() == 8 && loaded.humanTurn() && !loaded.finished(), "undo after win");
            String header = "FIVECHESS 1\nWHITE_CHESS MASTER\n";
            for (String bad : new String[]{"invalid", header + "P1", header + "H0", header + "A1\nA1",
                    header + "A1\nA2\nB1\nB2\nC1\nC2\nD1\nD2\nE1\nE2"}) {
                Files.write(temp, bad.getBytes(StandardCharsets.UTF_8));
                try {
                    GameRecord.load(temp);
                    throw new AssertionError("bad record accepted");
                } catch (IOException expected) {
                    check(expected.getMessage() != null, "record validation");
                }
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        Game white = new Game(WHITE_CHESS, Difficulty.NORMAL);
        white.play(Point.parse("H8"));
        check(!white.canUndo() && white.humanTurn(), "computer opening");
        white.play(Point.parse("H9"));
        white.play(Point.parse("I9"));
        white.undo();
        check(white.total() == 1 && white.humanTurn(), "undo pair as white");

        List<Point> blackMoves = new ArrayList<>(), whiteMoves = new ArrayList<>();
        for (int x = 0; x < 15; x++) {
            for (int y = 0; y < 15; y++) {
                ((x + 2 * y) % 4 < 2 ? blackMoves : whiteMoves).add(new Point(x, y));
            }
        }
        Game draw = new Game(BLACK_CHESS, Difficulty.EASY);
        for (int turn = 0; turn < 225; turn++) {
            check(draw.play((turn % 2 == 0 ? blackMoves : whiteMoves).get(turn / 2)), "draw " + turn);
        }
        check(draw.finished() && draw.line() == null, "full board draw");
    }
}
