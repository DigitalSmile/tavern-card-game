package io.github.digitalsmile.gwent.app.match;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The game reads a match only through its Seat's Views (ADR 0094, M8's exit): no class of the app
/// names the rules' state, so nothing on the screen can read what the human may not see.
class ViewsOnlyTest {

    private static final Path SOURCES = Path.of("src/main/java");

    @Test
    void noClassOfTheAppNamesTheRulesState() throws IOException {
        assertTrue(Files.isDirectory(SOURCES), "run from the app module: " + SOURCES.toAbsolutePath());
        List<String> offenders;
        try (Stream<Path> files = Files.walk(SOURCES)) {
            offenders = files.filter(file -> file.toString().endsWith(".java"))
                    .filter(ViewsOnlyTest::namesTheState)
                    .map(SOURCES::relativize).map(Path::toString).sorted().toList();
        }
        assertEquals(List.of(), offenders);
    }

    private static boolean namesTheState(Path file) {
        try {
            var text = Files.readString(file);
            return text.contains("rules.state.GameState") || text.contains("Snapshot.of(");
        } catch (IOException e) {
            throw new IllegalStateException(file.toString(), e);
        }
    }
}
