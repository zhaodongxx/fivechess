package fiveshess;

import javax.swing.filechooser.FileSystemView;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

/** 固定在系统文档目录。每次保存创建新记录，避免覆盖其他对局。 */
final class Library {
    private final Path directory;

    Library(Path directory) {
        this.directory = directory;
    }

    static Library documents() {
        Path documents = FileSystemView.getFileSystemView().getDefaultDirectory().toPath();
        return new Library(documents.resolve("松间五子棋").resolve("棋谱"));
    }

    Path save(Game game, boolean trial) throws IOException {
        Files.createDirectories(directory);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd  HH-mm-ss-SSS"));
        String title = stamp + "  " + (trial ? "试下" : "对局") + "  " + game.human.getName()
                + "  " + game.difficulty + "  " + game.total() + "手";
        Path temp = Files.createTempFile(directory, "save-", ".tmp");
        try {
            GameRecord.save(game, temp);
            for (int n = 0; ; n++) {
                Path target = directory.resolve(title + (n == 0 ? "" : "-" + n) + ".gomoku");
                try {
                    return Files.move(temp, target);
                } catch (FileAlreadyExistsException duplicate) {
                    // 极短时间内重复保存，追加序号。
                }
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    List<Path> recent() throws IOException {
        List<Path> games = new ArrayList<>();
        if (Files.notExists(directory)) return games;
        try (Stream<Path> files = Files.list(directory)) {
            files.filter(p -> p.toString().endsWith(".gomoku") && Files.isRegularFile(p))
                    .forEach(games::add);
        }
        games.sort(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed()
                .thenComparing(Comparator.reverseOrder()));
        return games;
    }
}
