package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.cards.data.DataFile;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.tools.common.UsageException;
import io.github.digitalsmile.tavern.tools.pool.ToolPool;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The report on the real dump (ADR 0017: the card tests need `data.json`) against a made-up grab
/// and bake of the starter pool.
@Tag("data")
class CoverageRunTest {

    private static final int UNBAKED = StarterDecks.MONSTERS.list().cardIds().getFirst();

    @Test
    void theStarterPoolBakedButOneCard(@TempDir Path dump) throws IOException {
        var leaders = StarterDecks.all().stream().map(deck -> deck.list().leaderId()).collect(Collectors.toSet());
        var ids = new TreeSet<Integer>();
        StarterDecks.all().forEach(deck -> {
            ids.add(deck.list().leaderId());
            ids.add(deck.list().stratagemId());
            ids.addAll(deck.list().cardIds());
        });
        var index = ids.stream().map(id -> "\"%d\": {\"artId\": %d, \"premium\": {\"available\": %b, \"files\": {%s}}}"
                .formatted(id, id, !leaders.contains(id), leaders.contains(id) ? "" : "\"mp4\": \"premium/" + id + ".mp4\""))
                .collect(Collectors.joining(",\n"));
        Files.writeString(dump.resolve("index.json"), "{\"schema\": 1, \"cards\": {" + index + "}}");
        var bake = Files.createDirectories(dump.resolve("premium-baked").resolve("posters"));
        var entries = ids.stream().filter(id -> !leaders.contains(id) && id != UNBAKED).map(id -> {
            for (var file : List.of(id + "-board.webm", id + "-inspect.webm", "posters/" + id + "-board.jpg",
                    "posters/" + id + "-inspect.jpg")) {
                write(bake.getParent().resolve(file));
            }
            return """
                    "%d": {"artId": %d, "streams": {
                      "board": {"file": "%d-board.webm", "width": 270, "height": 388, "poster": "posters/%d-board.jpg"},
                      "inspect": {"file": "%d-inspect.webm", "width": 558, "height": 800, "audio": true,
                                  "poster": "posters/%d-inspect.jpg"}}}""".formatted(id, id, id, id, id, id);
        }).collect(Collectors.joining(",\n"));
        Files.writeString(bake.getParent().resolve("manifest.json"),
                "{\"schema\": 2, \"profiles\": [], \"cards\": {" + entries + "}}");

        var config = new CoverageConfig(dump, bake.getParent(), DataFile.locate(), ToolPool.STARTER, false);
        var out = new ByteArrayOutputStream();
        int exit = new CoverageRun(config, new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);

        assertEquals(0, exit, log);
        int cards = ids.size();
        assertTrue(log.contains("Pool starter: %d cards: baked %d (still from the video 0), no video 5, todo 1"
                .formatted(cards, cards - 6)), log);
        assertTrue(log.contains("%-16s".formatted("MONSTERS") + " "), log);
        assertTrue(log.contains("No video (5):"), log);
        assertTrue(log.contains("Todo (1):\n  " + UNBAKED + " "), log);
        assertTrue(log.contains(": not baked\n"), log);
        assertTrue(log.contains("No errors."), log);

        var strict = new CoverageConfig(dump, bake.getParent(), DataFile.locate(), ToolPool.STARTER, true);
        assertEquals(CoverageRun.TODO_EXIT, new CoverageRun(strict, new PrintStream(new ByteArrayOutputStream(), true,
                StandardCharsets.UTF_8)).run());
    }

    @Test
    void theOptionsParse() {
        var config = CoverageConfig.fromArgs(List.of("--dump", "d", "--pool", "starter", "--strict", "--data", "x.json"));
        assertEquals(Path.of("d"), config.dump());
        assertEquals(Path.of("d", "premium-baked"), config.bake());
        assertEquals(Path.of("x.json"), config.data());
        assertEquals(ToolPool.STARTER, config.pool());
        assertTrue(config.strict());
        assertEquals(ToolPool.SCRIPTED, CoverageConfig.fromArgs(List.of()).pool());
        assertEquals(Path.of("b"), CoverageConfig.fromArgs(List.of("--bake", "b")).bake());
        assertThrows(UsageException.class, () -> CoverageConfig.fromArgs(List.of("--pool", "starter,scripted")));
        assertThrows(UsageException.class, () -> CoverageConfig.fromArgs(List.of("--pool", "elves")));
    }

    private static void write(Path file) {
        try {
            Files.writeString(file, "x");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
