package fiveshess;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 纯文本棋谱。先在临时棋局中逐手校验，全部合法才交给界面。 */
final class GameRecord {
    private static final String VERSION = "FIVECHESS 1";

    static void save(Game game, Path file) throws IOException {
        StringBuilder text = new StringBuilder(VERSION).append('\n');
        text.append(game.human.name()).append(' ').append(game.difficulty.name()).append('\n');
        for (int i = 0; i < game.total(); i++) text.append(game.move(i)).append('\n');
        Files.write(file, text.toString().getBytes(StandardCharsets.UTF_8));
    }

    static Game load(Path file) throws IOException {
        if (Files.size(file) > 8192) throw new IOException("棋谱过大，请选择本程序保存的棋谱。");
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.size() < 2 || !VERSION.equals(lines.get(0))) {
            throw new IOException("无法识别棋谱格式或版本。");
        }
        String[] options = lines.get(1).split(" ");
        if (options.length != 2) throw new IOException("棋谱缺少执子或难度信息。");
        Game game;
        try {
            game = new Game(ChessmanEnum.valueOf(options[0]), Difficulty.valueOf(options[1]));
        } catch (IllegalArgumentException e) {
            throw new IOException("棋谱的执子或难度信息无效。");
        }
        for (int i = 2; i < lines.size(); i++) {
            try {
                if (!game.play(Point.parse(lines.get(i)))) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                throw new IOException("第 " + (i - 1) + " 手无效，请检查坐标、重复落子或终局。");
            }
        }
        return game;
    }
}
