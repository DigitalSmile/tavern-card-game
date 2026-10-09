package io.github.digitalsmile.gwent.tools.vfx;

import io.github.digitalsmile.gwent.cards.data.DataFile;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.render.vfx.card.CardEffects;
import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import io.github.digitalsmile.gwent.render.vfx.card.Coverage;
import io.github.digitalsmile.gwent.render.vfx.card.MomentEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The report on the real dump (ADR 0017: the card tests need `data.json`).
class VfxRunTest {

    @Test
    void theStarterPoolHasNoTodoAndKeepsToItsBudgets() throws IOException {
        var out = new ByteArrayOutputStream();
        int exit = new VfxRun(new VfxConfig(Optional.empty(), DataFile.locate(), VfxConfig.Pool.STARTER, true),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(0, exit, log);
        assertTrue(log.contains("Pool starter: 100 cards, 125 moments"), log);
        assertTrue(log.contains("todo 0\n"), log);
        for (var deck : StarterDecks.all()) {
            assertTrue(log.contains("%-16s own".formatted(deck.faction())), deck.faction() + ": " + log);
        }
        assertFalse(log.contains("Todo ("), log);
        assertTrue(log.contains("No errors."), log);
    }

    @Test
    void everyStartersLeaderPlaysAnEffectOfItsOwn() {
        var effects = CardEffects.bundled();
        for (var deck : StarterDecks.all()) {
            int leader = deck.list().leaderId();
            var coverage = effects.entry(leader).flatMap(entry -> entry.moment(CardMoment.LEADER)).map(MomentEntry::coverage);
            assertEquals(Optional.of(Coverage.OWN), coverage, deck.name());
        }
    }

    @Test
    void aTodoFailsAStrictRunAndAnEntrysUnknownMomentAnyRun(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("201622.json"), """
                {"card": 201622, "name": "Kaedweni Knight", "moments": {"deploy": {"coverage": "class"},
                 "order": {"coverage": "class"}}}""");
        var out = new ByteArrayOutputStream();
        int exit = new VfxRun(new VfxConfig(Optional.of(dir), DataFile.locate(), VfxConfig.Pool.STARTER, false),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(VfxRun.ERRORS_EXIT, exit, log);
        assertTrue(log.contains("201622 Kaedweni Knight: order"), "the knight has no Order: " + log);
        assertTrue(log.contains("Todo (124)"), log);
    }

    @Test
    void theOptionsParse() {
        var config = VfxConfig.fromArgs(List.of("--pool", "scripted", "--strict", "--data", "d.json", "--entries", "e"));
        assertEquals(VfxConfig.Pool.SCRIPTED, config.pool());
        assertTrue(config.strict());
        assertEquals(Path.of("d.json"), config.data());
        assertEquals(Optional.of(Path.of("e")), config.entries());
        assertEquals(VfxConfig.Pool.STARTER, VfxConfig.fromArgs(List.of()).pool());
    }
}
