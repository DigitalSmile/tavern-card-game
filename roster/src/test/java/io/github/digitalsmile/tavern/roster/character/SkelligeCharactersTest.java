package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.character.Values;
import io.github.digitalsmile.tavern.ai.character.rule.BiggestPlay;
import io.github.digitalsmile.tavern.ai.character.rule.FinishWounded;
import io.github.digitalsmile.tavern.ai.character.rule.FinisherLast;
import io.github.digitalsmile.tavern.ai.character.rule.NeverPassBehind;
import io.github.digitalsmile.tavern.ai.character.rule.PassWhenAhead;
import io.github.digitalsmile.tavern.ai.character.rule.RowEffectOn;
import io.github.digitalsmile.tavern.ai.character.rule.RowEffectOn.Aim;
import io.github.digitalsmile.tavern.ai.character.rule.SpareGolds;
import io.github.digitalsmile.tavern.ai.character.rule.WoundBeforePayoff;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.ai.tree.Conduct;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.card.CardClassifier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.card.CardColor;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Skellige's ten Characters as game-flow 6.4 has them (ADR 0116).
@Tag("data")
class SkelligeCharactersTest {

    private static final CardData DATA = CardData.standard();
    private static final CardClasses CLASSES = CardClassifier.standard();

    private final Roster roster = Roster.standard();

    private CharacterProfile character(String id) {
        return roster.find(id).orElseThrow();
    }

    private static List<CardDef> cards(String deck) {
        return DeckPool.standard().find(deck).orElseThrow().deck(DATA.pool()).cards();
    }

    @Test
    void tenCharactersFromTheLowestTierUp() {
        var skellige = roster.of(Faction.SKELLIGE);
        assertEquals(List.of("jonas", "simun-brambling", "folan", "valgard", "uve-jabberjaw", "sjusta", "grim",
                "jorulf", "josta", "hjort"), skellige.stream().map(CharacterProfile::id).toList());
        assertEquals(List.of(StrengthTier.T1, StrengthTier.T1, StrengthTier.T2, StrengthTier.T2, StrengthTier.T2,
                StrengthTier.T3, StrengthTier.T3, StrengthTier.T3, StrengthTier.T4, StrengthTier.T4),
                skellige.stream().map(CharacterProfile::tier).toList());
        assertEquals(List.of("sk-starter", "sk-starter", "sk-warriors", "sk-selfwound", "sk-rain", "sk-pirates",
                "sk-fury", "sk-warriors", "sk-selfwound", "sk-selfwound"),
                skellige.stream().map(character -> character.deck().id()).toList());
        assertTrue(skellige.stream().allMatch(character -> character.origin() == Origin.W3));
        assertTrue(skellige.stream().allMatch(character -> character.budget().timeCap()
                        .equals(character.tier().budget().timeCap())),
                "every Budget calibrated (ADR 0107), with its Tier's time cap");
    }

    @Test
    void theValuesAreTheLeans() {
        var expected = Map.of(
                "jonas", new Values(1.4, 1, 1, 1, 1, 0),
                "simun-brambling", new Values(1, 1, 1, 1, 1, -1),
                "folan", new Values(1.4, 0.6, 1, 1, 1, 1),
                "valgard", new Values(1, 1, 1.4, 1, 1, 0),
                "uve-jabberjaw", new Values(1, 1, 1, 1.4, 1, 0),
                "sjusta", new Values(1.4, 1, 1, 1, 1, 0),
                "grim", new Values(1, 1.4, 1, 1, 1.4, 0),
                "jorulf", new Values(1.4, 1, 1, 1, 0.6, 0.5),
                "josta", new Values(1, 1.4, 1.4, 1, 1, -0.5),
                "hjort", new Values(1, 1, 1, 1.4, 1, 0));
        expected.forEach((id, values) -> assertEquals(values, character(id).values(), id));
    }

    @Test
    void theyRememberWhatGameFlowSays() {
        var expected = Map.of(
                "jonas", List.<MemoryKey>of(),
                "simun-brambling", List.<MemoryKey>of(),
                "folan", List.<MemoryKey>of(),
                "valgard", List.<MemoryKey>of(),
                "uve-jabberjaw", List.of(MemoryKey.ROW_PREFERENCE),
                "sjusta", List.of(MemoryKey.ENGINE_LIST),
                "grim", List.of(MemoryKey.PASS_POINT, MemoryKey.BLEED_RATE),
                "jorulf", List.of(MemoryKey.ANSWER_KEPT),
                "josta", List.of(MemoryKey.MULLIGAN_PATTERN, MemoryKey.PASS_POINT, MemoryKey.ROW_PREFERENCE),
                "hjort", List.of(MemoryKey.ANSWER_KEPT));
        expected.forEach((id, memory) -> assertEquals(memory, character(id).memory(), id));
    }

    @Test
    void theirRulesAndFlawsArePlayed() {
        var expected = Map.<String, List<ActionFilter>>of(
                "jonas", List.of(new NeverPassBehind(0)),
                "simun-brambling", List.of(new PassWhenAhead()),
                "folan", List.of(new NeverPassBehind(0)),
                "valgard", List.of(new WoundBeforePayoff(CLASSES), new BiggestPlay()),
                "uve-jabberjaw", List.of(new RowEffectOn(Aim.LATEST)),
                "sjusta", List.of(new FinishWounded(CLASSES)),
                "grim", List.of(new FinisherLast(true)),
                "jorulf", List.of(new NeverPassBehind(1)),
                "josta", List.of(new SpareGolds(CLASSES)),
                "hjort", List.of(new FinisherLast(false)));
        expected.forEach((id, filters) -> {
            var persona = character(id).persona(Dossier.EMPTY, CLASSES);
            assertEquals(filters, persona.filters(), id);
            assertEquals(Set.of(), persona.masked(), id);
            assertEquals(Conduct.PLAIN, persona.conduct(), id);
            assertEquals(character(id).budget(), character(id).thinking(), id + ": no noise of a Flaw");
            assertEquals(Set.of(), character(id).belief(DATA.pool(), Dossier.EMPTY).flaws(), id);
        });
        assertEquals(List.of(new WoundBeforePayoff(CardClasses.NONE), new BiggestPlay()),
                character("valgard").persona().filters(), "read without classes");
    }

    @Test
    void jonasHasNoSignatureAndHisFlawIsTheFilter() {
        var jonas = character("jonas");
        assertTrue(jonas.signature().isEmpty());
        assertEquals(List.of(new NeverPassBehind(0)),
                jonas.flaws().stream().flatMap(flaw -> flaw.rule().stream()).toList());
        var played = roster.of(Faction.SKELLIGE).stream().flatMap(character -> character.flaws().stream())
                .filter(Flaw::played).count();
        assertEquals(2, played, "Jonas's chase and Valgard's show; the rest follow from rules and Values");
        assertTrue(roster.of(Faction.SKELLIGE).stream().flatMap(character -> character.signature().stream())
                .allMatch(Signature::played));
    }

    @Test
    void noDossierMovesTheirRules() {
        var met = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(), OptionalInt.of(3), 17,
                Map.of(122301, 9), List.of()), List.of(MemoryKey.values()));
        for (var character : roster.of(Faction.SKELLIGE)) {
            assertEquals(character.persona(Dossier.EMPTY, CLASSES).filters(), character.persona(met, CLASSES).filters(),
                    character.id());
        }
    }

    @Test
    void everyTextSpeaksRussian() {
        for (var character : roster.of(Faction.SKELLIGE)) {
            var texts = new ArrayList<Localized>(List.of(character.name(), character.title()));
            character.signature().forEach(rule -> texts.add(rule.text()));
            character.flaws().forEach(flaw -> texts.add(flaw.text()));
            for (var text : texts) {
                assertTrue(text.has("ru") && !text.in("ru").isBlank(), character.id() + ": " + text.in("en"));
            }
        }
        assertEquals("Росомаха", character("jorulf").title().in("ru"));
        assertEquals("Трус", character("simun-brambling").title().in("ru"));
    }

    @ParameterizedTest
    @CsvSource({
            "152406, true",   // Raging Bear: damage an allied unit
            "152302, true",   // Svalblod Butcher: damage an allied unit, then bleed an enemy
            "200046, true",   // Tuirseach Veteran: damage self
            "202284, true",   // Svalblod Priest: damage the unit to the right
            "202277, true",   // Knut the Callous: damage an allied unit by half its power
            "202278, true",   // Svalblod Totem: Order: damage an allied unit
            "203096, true",   // Cerys: Fearless: damage another allied unit
            "202206, false",  // Dancing Star: a special's "unit to the right" is the enemy's
            "200530, false",  // Tainted Ale: "damage self" only in the Infusion it gives an enemy
            "202202, false",  // Sangreal: the same
            "152202, false",  // Champion's Charge: damages a unit, not his own
    })
    void woundIsReadFromTheText(int card, boolean wound) {
        assertEquals(wound, CLASSES.is(DATA.pool().require(card), CardClass.WOUND), DATA.name(card));
    }

    @Test
    void theDecksHoldWhatTheRulesRead() {
        assertAtLeastThree("sk-selfwound", card -> CLASSES.is(card, CardClass.WOUND));
        assertAtLeastThree("sk-pirates", card -> CLASSES.is(card, CardClass.REMOVAL));
        assertAtLeastThree("sk-fury", card -> card.color() == CardColor.GOLD);
        assertAtLeastThree("sk-selfwound", card -> card.color() == CardColor.GOLD);
        // josta's golds and what could discard or sacrifice them, on Skellige's strongest deck (ADR 0206)
        assertAtLeastThree("sk-selfwound", card -> card.keywords().contains("discard")
                || card.keywords().contains("consume") || CLASSES.is(card, CardClass.REMOVAL));
    }

    private static void assertAtLeastThree(String deck, Predicate<CardDef> test) {
        long count = cards(deck).stream().filter(test).count();
        assertTrue(count >= 3, deck + " holds " + count);
    }
}
