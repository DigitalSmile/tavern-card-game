package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.character.Mask;
import io.github.digitalsmile.tavern.ai.character.Values;
import io.github.digitalsmile.tavern.ai.character.rule.BleedAfterWinning;
import io.github.digitalsmile.tavern.ai.character.rule.ConsumeLargest;
import io.github.digitalsmile.tavern.ai.character.rule.EngineOrder;
import io.github.digitalsmile.tavern.ai.character.rule.HoldAnswerToTheirLast;
import io.github.digitalsmile.tavern.ai.character.rule.KeepForLastSay;
import io.github.digitalsmile.tavern.ai.character.rule.NeverPassFirst;
import io.github.digitalsmile.tavern.ai.character.rule.NoPassBeforePlays;
import io.github.digitalsmile.tavern.ai.character.rule.NoPassWhileEngines;
import io.github.digitalsmile.tavern.ai.character.rule.PassAtMargin;
import io.github.digitalsmile.tavern.ai.character.rule.PlayStrongest;
import io.github.digitalsmile.tavern.ai.character.rule.RandomTargets;
import io.github.digitalsmile.tavern.ai.character.rule.Riposte;
import io.github.digitalsmile.tavern.ai.character.rule.RowEffectOn;
import io.github.digitalsmile.tavern.ai.character.rule.StackOneRow;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.ai.tree.Conduct;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.card.CardClassifier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters Characters as game-flow 6.3 has them (ADR 0116).
@Tag("data")
class MonstersCharactersTest {

    private static final List<String> IDS = List.of("haddy-of-midcopse", "dodger", "niellen", "vaska", "wham-a-wham",
            "eustace", "vetala", "salma", "corinne-tilly", "abigail", "longlocks");

    private final Roster roster = Roster.standard();
    private final CardData data = CardData.standard();
    private final CardClasses classes = CardClassifier.standard();

    private CharacterProfile character(String id) {
        return roster.find(id).orElseThrow();
    }

    private List<ActionFilter> filters(String id) {
        return character(id).persona(Dossier.EMPTY, classes).filters();
    }

    @Test
    void elevenCharactersFromTheLowestTierUp() {
        assertEquals(IDS, roster.of(Faction.MONSTERS).stream().map(CharacterProfile::id).toList());
        assertEquals(IDS, roster.all().subList(24, 24 + IDS.size()).stream().map(CharacterProfile::id).toList(),
                "after the first release's");
        assertEquals(List.of(StrengthTier.T1, StrengthTier.T1, StrengthTier.T2, StrengthTier.T2, StrengthTier.T2,
                StrengthTier.T2, StrengthTier.T3, StrengthTier.T3, StrengthTier.T3, StrengthTier.T4, StrengthTier.T4),
                IDS.stream().map(id -> character(id).tier()).toList());
    }

    @ParameterizedTest
    @CsvSource({
            "haddy-of-midcopse, W3,  mo-starter",
            "dodger,            W3,  mo-starter",
            "niellen,           W3,  mo-thrive",
            "vaska,             W1,  mo-swarm",
            "wham-a-wham,       W3,  mo-wildhunt",
            "eustace,           W3,  mo-deathwish",
            "vetala,            W1,  mo-deathwish",
            "salma,             W3,  mo-vampires",
            "corinne-tilly,     W3,  mo-carapace",
            "abigail,           W1,  mo-relicts",
            "longlocks,         B&W, mo-vampires"
    })
    void originsAndDecks(String id, String origin, String deck) {
        var character = character(id);
        assertEquals(Origin.parse(origin), character.origin(), id);
        assertEquals(deck, character.deck().id(), id);
        assertEquals(Faction.MONSTERS, character.faction(), id);
    }

    @Test
    void theirValuesAreTheirLeans() {
        var expected = Map.ofEntries(
                Map.entry("haddy-of-midcopse", new Values(1.4, 1, 1, 1, 1, 0)),
                Map.entry("dodger", new Values(1.8, 1, 1, 1, 1, 0)),
                Map.entry("niellen", new Values(1.4, 1, 1, 1, 1, 0.5)),
                Map.entry("vaska", new Values(1, 1, 1.4, 1, 1, 0)),
                Map.entry("wham-a-wham", new Values(1.4, 1, 1, 1, 1, 0)),
                Map.entry("eustace", new Values(0.6, 1, 1.4, 1, 1, 0)),
                Map.entry("vetala", new Values(1.4, 1, 1, 1, 1, 0.5)),
                Map.entry("salma", new Values(1, 1, 1.4, 1, 1, -1)),
                Map.entry("corinne-tilly", new Values(1, 1, 1.8, 1, 1, 0)),
                Map.entry("abigail", new Values(1, 1, 1.4, 1.4, 1, 0)),
                Map.entry("longlocks", new Values(1.4, 1, 1, 1, 1, 0)));
        for (var id : IDS) {
            assertEquals(expected.get(id), character(id).values(), id);
        }
    }

    @Test
    void theyRememberWhatGameFlowSays() {
        var expected = Map.ofEntries(
                Map.entry("haddy-of-midcopse", List.<MemoryKey>of()),
                Map.entry("dodger", List.<MemoryKey>of()),
                Map.entry("niellen", List.of(MemoryKey.ANSWER_KEPT)),
                Map.entry("vaska", List.<MemoryKey>of()),
                Map.entry("wham-a-wham", List.<MemoryKey>of()),
                Map.entry("eustace", List.of(MemoryKey.ANSWER_KEPT)),
                Map.entry("vetala", List.of(MemoryKey.ANSWER_KEPT)),
                Map.entry("salma", List.of(MemoryKey.MAX_BURST)),
                Map.entry("corinne-tilly", List.of(MemoryKey.PASS_POINT)),
                Map.entry("abigail", List.of(MemoryKey.ENGINE_LIST, MemoryKey.ROW_PREFERENCE)),
                Map.entry("longlocks", List.of(MemoryKey.PASS_POINT, MemoryKey.ANSWER_KEPT)));
        for (var id : IDS) {
            assertEquals(expected.get(id), character(id).memory(), id);
        }
    }

    @Test
    void everyRuleIsPlayedAsWritten() {
        assertEquals(List.of(new NeverPassFirst(1), new StackOneRow()), filters("haddy-of-midcopse"));
        assertEquals(List.of(new PlayStrongest(), new RandomTargets()), filters("dodger"));
        assertEquals(List.of(new Riposte()), filters("niellen"));
        assertEquals(List.of(new NoPassBeforePlays(3)), filters("vaska"));
        assertEquals(List.of(new RowEffectOn(RowEffectOn.Aim.FULLEST)), filters("wham-a-wham"));
        assertEquals(List.of(new KeepForLastSay(classes)), filters("eustace"));
        assertEquals(List.of(new ConsumeLargest()), filters("vetala"));
        assertEquals(List.of(new PassAtMargin(8)), filters("salma"));
        assertEquals(List.of(new NoPassWhileEngines(classes)), filters("corinne-tilly"));
        assertEquals(List.of(new HoldAnswerToTheirLast(classes), new EngineOrder(classes)), filters("abigail"));
        assertEquals(List.of(new BleedAfterWinning()), filters("longlocks"));
        for (var id : IDS) {
            assertTrue(character(id).signature().stream().allMatch(Signature::played), id);
        }
    }

    @Test
    void theFlawsMaskConductAndAddNoise() {
        assertEquals(Set.of(Mask.HAZARD), character("haddy-of-midcopse").persona().masked());
        assertEquals(Set.of(Mask.HAZARD_HALVED), character("vaska").persona().masked());
        assertEquals(Conduct.PLAIN.withHunger(0.3), character("vetala").persona().conduct());
        var wham = character("wham-a-wham");
        assertEquals(wham.budget().noise() * 2, wham.thinking().noise(), 1e-9, "σ doubled");
        assertEquals(wham.budget().noise() * 2, wham.persona().budget().noise(), 1e-9);
        var played = new ArrayList<String>();
        for (var id : IDS) {
            if (character(id).flaws().stream().allMatch(Flaw::played)) {
                played.add(id);
            }
            if (!id.equals("wham-a-wham")) {
                assertEquals(character(id).budget(), character(id).thinking(), id);
            }
            if (!id.equals("vetala")) {
                assertEquals(Conduct.PLAIN, character(id).persona().conduct(), id);
            }
        }
        assertEquals(List.of("haddy-of-midcopse", "dodger", "vaska", "wham-a-wham", "vetala", "abigail"), played,
                "the others follow from the rules and Values");
    }

    @Test
    void salmasMarginFollowsThePlayersLargestBurst() {
        var salma = character("salma");
        assertEquals(List.of(new PassAtMargin(12)), salma.persona(burst(10, salma)).filters());
        assertEquals(List.of(new PassAtMargin(8)), salma.persona(burst(3, salma)).filters(), "never below her own");
        var longlocks = character("longlocks");
        assertEquals(longlocks.persona().filters(), longlocks.persona(burst(10, longlocks)).filters());
    }

    private static Dossier burst(int points, CharacterProfile character) {
        return Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(), OptionalInt.empty(),
                points, Map.of(), List.of()), character.memory());
    }

    @Test
    void everyTextIsInRussian() {
        for (var id : IDS) {
            var character = character(id);
            var texts = new ArrayList<Localized>(List.of(character.name(), character.title()));
            character.signature().forEach(rule -> texts.add(rule.text()));
            character.flaws().forEach(flaw -> texts.add(flaw.text()));
            for (var text : texts) {
                assertTrue(text.has("ru"), id + ": " + text.in("en"));
                assertFalse(text.in("ru").isBlank(), id + ": " + text.in("en"));
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            "200112, engine boost trigger", // Siren: Order: Consume an allied unit; Deathwish: boost
            "132406, trigger",          // Maerolorn: trigger a bronze allied unit's Deathwish
            "200037, removal trigger",  // Cyclops: destroy an adjacent allied unit, then damage an enemy
            "132307, trigger",          // Griffin: destroy an allied unit on this row
            "132203, trigger",          // Abaya: trigger an allied unit's Deathwish
            "200222, engine trigger",   // Weavess: Incantation: Order: Consume; trigger its Deathwish
            "132301, ''",               // Foglet: a Deathwish, no trigger
            "201660, ''",               // Ruehin: consumes its own lowest unit by itself
    })
    void theTriggersAreRead(int card, String expected) {
        var set = new ArrayList<CardClass>();
        for (var word : expected.split(" ")) {
            if (!word.isBlank()) {
                set.add(CardClass.parse(word));
            }
        }
        assertEquals(Set.copyOf(set), classes.of(data.pool().require(card)), data.name(card));
    }

    @Test
    void theDecksHoldWhatTheRulesRead() {
        assertAtLeastThree("mo-deathwish", card -> classes.is(card, CardClass.TRIGGER), "Eustace's triggers");
        assertAtLeastThree("mo-deathwish", card -> card.keywords().contains("consume"), "Vetala's consumes");
        assertAtLeastThree("mo-carapace", card -> classes.is(card, CardClass.ENGINE), "Corinne Tilly's engines");
        assertAtLeastThree("mo-relicts", card -> classes.is(card, CardClass.REMOVAL), "Abigail's answers");
        assertAtLeastThree("mo-relicts", card -> classes.is(card, CardClass.ENGINE), "Abigail's ritual");
    }

    private void assertAtLeastThree(String deck, Predicate<CardDef> test, String what) {
        List<CardDef> cards = DeckPool.standard().find(deck).orElseThrow().deck(data.pool()).cards();
        assertTrue(cards.stream().filter(test).count() >= 3, what + " in " + deck);
    }
}
