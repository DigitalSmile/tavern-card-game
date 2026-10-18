package io.github.digitalsmile.gwent.tools.vfx;

import io.github.digitalsmile.gwent.cards.data.DataFile;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.render.vfx.card.CardEffects;
import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import io.github.digitalsmile.gwent.render.vfx.card.Coverage;
import io.github.digitalsmile.gwent.render.vfx.card.MomentEntry;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tools.cli.UsageException;
import io.github.digitalsmile.gwent.tools.pool.ToolPool;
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
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The report on the real dump (ADR 0017: the card tests need `data.json`).
@Tag("data")
class VfxRunTest {

    /// The report's pool line: its moments, then own, class and todo.
    private static final Pattern POOL = Pattern.compile("(\\d+) moments: own (\\d+), class (\\d+), todo (\\d+)");

    @Test
    void theStarterPoolHasNoTodoAndKeepsToItsBudgets() throws IOException {
        var out = new ByteArrayOutputStream();
        int exit = new VfxRun(new VfxConfig(Optional.empty(), DataFile.locate(), ToolPool.STARTER, true),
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
    void everyScriptedCardHasItsEntryWithinItsBudgets() throws IOException {
        var out = new ByteArrayOutputStream();
        int exit = new VfxRun(new VfxConfig(Optional.empty(), DataFile.locate(), ToolPool.SCRIPTED, true),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(0, exit, log);
        var pool = POOL.matcher(log);
        assertTrue(pool.find(), log);
        assertEquals(0, Integer.parseInt(pool.group(4)), "no todo: " + log);
        assertEquals(Integer.parseInt(pool.group(1)), Integer.parseInt(pool.group(2)) + Integer.parseInt(pool.group(3)),
                "every moment own or class: " + log);
        assertFalse(log.contains("over budget"), log);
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
        int exit = new VfxRun(new VfxConfig(Optional.of(dir), DataFile.locate(), ToolPool.STARTER, false),
                new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(VfxRun.ERRORS_EXIT, exit, log);
        assertTrue(log.contains("201622 Kaedweni Knight: order"), "the knight has no Order: " + log);
        var pool = POOL.matcher(log);
        assertTrue(pool.find(), log);
        assertTrue(log.contains("Todo (" + (Integer.parseInt(pool.group(1)) - 1) + ")"),
                "every moment of the pool but the knight's Deploy: " + log);
    }

    @Test
    void aDraftWritesTheMissingEntriesOfItsFactionsAndTheReportCountsThem(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(CardEffects.INDEX), "# drafts\n");
        var out = new ByteArrayOutputStream();
        var config = new VfxConfig(Optional.of(dir), DataFile.locate(), ToolPool.STARTER, false, true,
                Set.of(Faction.MONSTERS));
        int exit = new VfxRun(config, new PrintStream(out, true, StandardCharsets.UTF_8)).run();
        var log = out.toString(StandardCharsets.UTF_8);
        assertEquals(0, exit, log);
        assertTrue(log.contains("Drafted 20 entries"), "Hungry Hollow's leader and 19 cards: " + log);
        assertTrue(log.contains("131101 Carapace: leader BOOST"), log);
        assertTrue(log.contains("132305 Nekker: class"), log);
        assertTrue(log.contains("132312 Predatory Dive: deploy DESTROY"), "destroys is a verb: " + log);
        assertTrue(log.contains("%-16s own".formatted(Faction.MONSTERS) + " 11, class 16, todo 0"), log);
        assertEquals(21, Files.readAllLines(dir.resolve(CardEffects.INDEX)).size());
        var again = new ByteArrayOutputStream();
        new VfxRun(config, new PrintStream(again, true, StandardCharsets.UTF_8)).run();
        assertTrue(again.toString(StandardCharsets.UTF_8).contains("Drafted 0 entries"), "never over an entry");
    }

    @Test
    void theOptionsParse() {
        var config = VfxConfig.fromArgs(List.of("--pool", "scripted", "--strict", "--data", "d.json", "--entries", "e"));
        assertEquals(ToolPool.SCRIPTED, config.pool());
        assertTrue(config.strict());
        assertEquals(Path.of("d.json"), config.data());
        assertEquals(Optional.of(Path.of("e")), config.entries());
        assertEquals(ToolPool.STARTER, VfxConfig.fromArgs(List.of()).pool());
        var draft = VfxConfig.fromArgs(List.of("--draft", "--entries", "e", "--faction", "monsters,northern-realms"));
        assertTrue(draft.draft());
        assertEquals(Set.of(Faction.MONSTERS, Faction.NORTHERN_REALMS), draft.factions());
        assertThrows(UsageException.class, () -> VfxConfig.fromArgs(List.of("--draft")), "a draft needs a directory");
        assertThrows(UsageException.class, () -> VfxConfig.fromArgs(List.of("--faction", "elves")));
    }
}
