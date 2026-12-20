package io.github.digitalsmile.tavern.tools.common;

import io.github.digitalsmile.tavern.cards.data.DataFile;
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
        var given = Args.parse(List.of("--data=x.json"), data, Set.of());
        assertEquals(Path.of("x.json"), given.dataFileOrDefault());
        assertEquals(Path.of("x.json"), given.requireDataFile());
        assertEquals(DataFile.named().orElse(DataFile.DEFAULT),
                Args.parse(List.of(), data, Set.of()).dataFileOrDefault());
    }

    @Test
    void theDumpIsTheOptionElseTheGrabbersDefault() {
        var dump = Set.of("dump");

        assertEquals(Path.of("dump"), Args.parse(List.of(), dump, Set.of()).dump());
        assertEquals(Path.of("elsewhere"), Args.parse(List.of("--dump", "elsewhere"), dump, Set.of()).dump());
    }

    private enum Pool {
        STARTER, ALL_SCRIPTED
    }

    @Test
    void aChoiceIsOneWordOfTheEnum() {
        var pool = Set.of("pool");

        assertEquals(Pool.STARTER, Args.parse(List.of(), pool, Set.of()).choice("pool", Pool.class, Pool.STARTER));
        var scripted = Args.parse(List.of("--pool", " all-scripted "), pool, Set.of());
        assertEquals(Pool.ALL_SCRIPTED, scripted.choice("pool", Pool.class, Pool.STARTER));
        for (var wrong : List.of("all_scripted", "STARTER", "starter,all-scripted", "", "elves")) {
            var args = Args.parse(List.of("--pool", wrong), pool, Set.of());
            var error = assertThrows(UsageException.class, () -> args.choice("pool", Pool.class, Pool.STARTER), wrong);
            assertEquals("--pool takes one of starter, all-scripted, got '" + wrong + "'", error.getMessage());
        }
    }

    @Test
    void cardIdsKeepTheirOrderWithoutRepeats() {
        var cards = Set.of("cards");

        var given = Args.parse(List.of("--cards", "3, 1,2,3"), cards, Set.of());
        assertEquals(List.of(3, 1, 2), List.copyOf(given.cardIds("cards")));
        assertTrue(Args.parse(List.of(), cards, Set.of()).cardIds("cards").isEmpty());
        var args = Args.parse(List.of("--cards", "1,two"), cards, Set.of());
        var error = assertThrows(UsageException.class, () -> args.cardIds("cards"));
        assertEquals("--cards takes numeric card ids, got 'two'", error.getMessage());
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
