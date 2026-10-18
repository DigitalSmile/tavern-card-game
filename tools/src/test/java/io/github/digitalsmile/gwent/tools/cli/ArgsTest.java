package io.github.digitalsmile.gwent.tools.cli;

import io.github.digitalsmile.gwent.cards.data.DataFile;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArgsTest {

    private static final Set<String> OPTIONS = Set.of("out", "limit", "kinds", "delay-ms");
    private static final Set<String> FLAGS = Set.of("force");

    @Test
    void parsesSeparateAndInlineValuesAndFlags() {
        var args = Args.parse(List.of("--out", "dir", "--limit=5", "--force", "--kinds", " art, ,ui "), OPTIONS, FLAGS);

        assertEquals("dir", args.string("out", "x"));
        assertEquals(5, args.integer("limit", 0));
        assertTrue(args.flag("force"));
        assertEquals(List.of("art", "ui"), args.list("kinds", List.of()));
    }

    @Test
    void fallbacksApplyWhenAbsent() {
        var args = Args.parse(List.of(), OPTIONS, FLAGS);

        assertEquals(7, args.integer("limit", 7));
        assertEquals(Duration.ofMillis(9), args.millis("delay-ms", Duration.ofMillis(9)));
        assertFalse(args.flag("force"));
        assertTrue(args.path("out").isEmpty());
    }

    @Test
    void theDataFileIsTheOptionElseWhatTheSettingsName() {
        var data = Set.of("data");

        assertEquals(Optional.of(Path.of("x.json")), Args.parse(List.of("--data", "x.json"), data, Set.of()).dataFile());
        assertEquals(DataFile.named(), Args.parse(List.of(), data, Set.of()).dataFile());
    }

    @Test
    void rejectsUnknownMissingAndMalformed() {
        assertThrows(UsageException.class, () -> Args.parse(List.of("--nope"), OPTIONS, FLAGS));
        assertThrows(UsageException.class, () -> Args.parse(List.of("--out"), OPTIONS, FLAGS));
        assertThrows(UsageException.class, () -> Args.parse(List.of("positional"), OPTIONS, FLAGS));
        assertThrows(UsageException.class, () -> Args.parse(List.of("--force=yes"), OPTIONS, FLAGS));
        var args = Args.parse(List.of("--limit", "many"), OPTIONS, FLAGS);
        assertThrows(UsageException.class, () -> args.integer("limit", 0));
    }

    @Test
    void choicesRejectValuesOutsideTheAllowedSet() {
        var args = Args.parse(List.of("--kinds", "art,video"), OPTIONS, FLAGS);

        var error = assertThrows(UsageException.class, () -> args.choices("kinds", List.of(), Set.of("art", "ui")));
        assertTrue(error.getMessage().contains("video"));
    }
}
