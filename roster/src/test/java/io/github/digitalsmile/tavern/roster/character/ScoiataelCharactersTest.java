package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.belief.BeliefFlaw;
import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.character.Mask;
import io.github.digitalsmile.tavern.ai.character.Values;
import io.github.digitalsmile.tavern.ai.character.rule.AnswerDamage;
import io.github.digitalsmile.tavern.ai.character.rule.BalanceRows;
import io.github.digitalsmile.tavern.ai.character.rule.BleedToPassPoint;
import io.github.digitalsmile.tavern.ai.character.rule.BuildOne;
import io.github.digitalsmile.tavern.ai.character.rule.HoldBestGoldUntil;
import io.github.digitalsmile.tavern.ai.character.rule.MoveFromFullestRow;
import io.github.digitalsmile.tavern.ai.character.rule.NewCategoryFirst;
import io.github.digitalsmile.tavern.ai.character.rule.NoBleed;
import io.github.digitalsmile.tavern.ai.character.rule.NoCardDown;
import io.github.digitalsmile.tavern.ai.character.rule.NoPassHolding;
import io.github.digitalsmile.tavern.ai.character.rule.OpenWithEngine;
import io.github.digitalsmile.tavern.ai.character.rule.ProtectFirst;
import io.github.digitalsmile.tavern.ai.character.rule.ReactiveRemoval;
import io.github.digitalsmile.tavern.ai.character.rule.RemoveLowest;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael Characters as game-flow 6.5 has them (ADR 0116).
@Tag("data")
class ScoiataelCharactersTest {

    private static final CardData DATA = CardData.standard();
    private static final CardClasses CLASSES = CardClassifier.standard();

    private final Roster roster = Roster.standard();

    private CharacterProfile character(String id) {
        return roster.find(id).orElseThrow();
    }

    private List<ActionFilter> filters(String id) {
        return character(id).persona(Dossier.EMPTY, CLASSES).filters();
    }

    @Test
    void elevenCharactersFromTheLowestTierUp() {
        var characters = roster.of(Faction.SCOIATAEL);
        assertEquals(List.of("elihal", "willis", "fergus-graem", "finneas", "otto-bamber", "patrick-hazelnutt",
                "vimme-vivaldi", "cedric", "seherim", "chireadan", "cecil-burdon"),
                characters.stream().map(CharacterProfile::id).toList());
        assertEquals(Map.of(StrengthTier.T1, 2L, StrengthTier.T2, 4L, StrengthTier.T3, 3L, StrengthTier.T4, 2L),
                characters.stream().collect(Collectors.groupingBy(CharacterProfile::tier,
                        () -> new EnumMap<>(StrengthTier.class), Collectors.counting())));
        for (int i = 1; i < characters.size(); i++) {
            assertTrue(characters.get(i - 1).tier().compareTo(characters.get(i).tier()) <= 0, characters.get(i).id());
        }
        for (var character : characters) {
            assertEquals(character.tier() == StrengthTier.T1, character.deck().starter(), character.id());
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "elihal            | W3 | st-starter   | 1   | 1   | 1   | 1   | 1   | 0    | ",
            "willis            | W3 | st-starter   | 1   | 1   | 1.8 | 1   | 1   | 0    | ",
            "fergus-graem      | W3 | st-dwarves   | 1   | 1   | 1.4 | 1   | 1.4 | 0    | answer-kept",
            "finneas           | W3 | st-elves     | 1.4 | 1   | 1   | 1   | 1   | 0.5  | ",
            "otto-bamber       | W3 | st-harmony   | 1   | 1   | 1.4 | 1   | 1   | -0.5 | max-burst",
            "patrick-hazelnutt | W3 | st-movement  | 1.4 | 1   | 1   | 1   | 1   | 0    | row-preference",
            "vimme-vivaldi     | W3 | st-handbuff  | 0.6 | 1.4 | 1   | 1   | 1.4 | 0    | pass-point",
            "cedric            | W2 | st-traps     | 1   | 1   | 1   | 1.4 | 1   | 0    | trap-triggers",
            "seherim           | W2 | st-elves     | 1.4 | 1   | 1   | 1   | 1   | 0    | row-preference",
            "chireadan         | W1 | st-symbiosis | 1   | 1.4 | 1.4 | 1   | 1   | 0    | engine-list row-preference",
            "cecil-burdon      | W2 | st-dwarves   | 1   | 1.4 | 1.4 | 1   | 1   | 0    | pass-point bleed-rate answer-kept",
    })
    void whoTheyAre(String id, String origin, String deck, double tempo, double cards, double engine, double answers,
                    double finisher, double risk, String memory) {
        var character = character(id);
        assertEquals(Origin.parse(origin), character.origin());
        assertEquals(deck, character.deck().id());
        assertEquals(new Values(tempo, cards, engine, answers, finisher, risk), character.values());
        var keys = memory == null ? List.<MemoryKey>of()
                : List.of(memory.split(" ")).stream().map(MemoryKey::parse).toList();
        assertEquals(keys, character.memory());
        assertEquals(Faction.SCOIATAEL, character.faction());
    }

    @Test
    void theirRulesAreFilters() {
        assertEquals(List.of(new BalanceRows()), filters("elihal"));
        assertEquals(List.of(new OpenWithEngine(CLASSES)), filters("willis"));
        assertEquals(List.of(new HoldBestGoldUntil(3), new NoBleed()), filters("fergus-graem"));
        assertEquals(List.of(new AnswerDamage(CLASSES), new RemoveLowest(CLASSES)), filters("finneas"));
        assertEquals(List.of(new ProtectFirst(CLASSES), new ReactiveRemoval(CLASSES)), filters("otto-bamber"));
        assertEquals(List.of(new MoveFromFullestRow(CLASSES)), filters("patrick-hazelnutt"));
        assertEquals(List.of(new NoCardDown()), filters("vimme-vivaldi"));
        assertEquals(List.of(new NoPassHolding("Trap")), filters("cedric"));
        assertEquals(List.of(), filters("seherim"));
        assertEquals(List.of(new NewCategoryFirst()), filters("chireadan"));
        assertEquals(List.of(new BleedToPassPoint(6), new BuildOne(CLASSES)), filters("cecil-burdon"));
        for (var character : roster.of(Faction.SCOIATAEL)) {
            assertTrue(character.signature().stream().allMatch(Signature::played), character.id());
        }
    }

    @Test
    void masksConductsAndBeliefs() {
        var masked = roster.of(Faction.SCOIATAEL).stream().filter(character -> !character.persona().masked().isEmpty())
                .collect(Collectors.toMap(CharacterProfile::id, character -> character.persona().masked()));
        assertEquals(Map.of("elihal", Set.of(Mask.HAZARD), "seherim", Set.of(Mask.CARDS)), masked);
        var conducts = roster.of(Faction.SCOIATAEL).stream()
                .filter(character -> !character.persona().conduct().equals(Conduct.PLAIN))
                .collect(Collectors.toMap(CharacterProfile::id, character -> character.persona().conduct()));
        assertEquals(Map.of("seherim", Conduct.PLAIN.withUnitsFirst(2), "patrick-hazelnutt",
                Conduct.PLAIN.withGamble(0.25)), conducts);
        var flawed = roster.of(Faction.SCOIATAEL).stream()
                .filter(character -> !character.belief(DATA.pool(), Dossier.EMPTY).flaws().isEmpty())
                .collect(Collectors.toMap(CharacterProfile::id,
                        character -> character.belief(DATA.pool(), Dossier.EMPTY).flaws()));
        assertEquals(Map.of("cedric", Set.of(BeliefFlaw.FROZEN)), flawed);
        var words = roster.of(Faction.SCOIATAEL).stream()
                .filter(character -> character.flaws().stream().noneMatch(Flaw::played)).map(CharacterProfile::id)
                .toList();
        assertEquals(List.of("willis", "fergus-graem", "vimme-vivaldi", "chireadan"), words,
                "the Flaws that follow from the rules, Values and decks");
        for (var character : roster.of(Faction.SCOIATAEL)) {
            assertEquals(character.budget(), character.thinking(), character.id() + ": no noise Flaw");
        }
    }

    @Test
    void cecilBleedsToTheRecordedPassPoint() {
        var cecil = character("cecil-burdon");
        var seen = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(1, 9, 2, 4),
                OptionalInt.empty(), 0, Map.of(), List.of()), cecil.memory());
        var twice = seen.record(new Observation(new DeckList(1, 2, List.of()), Map.of(2, 5), OptionalInt.empty(), 0,
                Map.of(), List.of()), cecil.memory());
        assertEquals(new BleedToPassPoint(4), cecil.persona(seen).filters().getFirst());
        assertEquals(new BleedToPassPoint(5), cecil.persona(twice).filters().getFirst(), "4.5 rounds to 5");
        var roundOne = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(1, 9),
                OptionalInt.empty(), 0, Map.of(), List.of()), cecil.memory());
        assertEquals(new BleedToPassPoint(6), cecil.persona(roundOne).filters().getFirst(), "no round 2 pass seen");
        var vimme = character("vimme-vivaldi");
        assertEquals(vimme.persona().filters(), vimme.persona(seen).filters(), "the others read nothing");
    }

    @Test
    void everyTextSpeaksRussian() {
        for (var character : roster.of(Faction.SCOIATAEL)) {
            var texts = new ArrayList<Localized>(List.of(character.name(), character.title()));
            character.signature().forEach(rule -> texts.add(rule.text()));
            character.flaws().forEach(flaw -> texts.add(flaw.text()));
            for (var text : texts) {
                assertTrue(text.has("ru") && !text.in("ru").isBlank(), character.id() + ": " + text.in("en"));
            }
        }
        assertEquals("Сесиль Бурдон", character("cecil-burdon").name().in("ru"));
        assertEquals(2, character("fergus-graem").signature().size(), "game-flow's line is two rules");
    }

    @ParameterizedTest
    @CsvSource({
            "201704, true",   // Scout: Deploy: move a unit to the other row
            "201647, true",   // Rock Barrage: damage an enemy unit and move it to the other row
            "142210, true",   // Malena: Order: move a unit to the other row
            "200089, true",   // Nivellen: move all units on an enemy row to the other row
            "201696, true",   // Paulie Dahlberg
            "142206, true",   // Ciaran aep Easnillen: lock a unit and move it to the other row
            "142104, false",  // Milva: whenever an allied unit moves
            "142302, false",  // Vrihedd Brigade: whenever moved
            "202268, false",  // Treant Boar: move self to the Ranged row
    })
    void theMoversAreRead(int card, boolean moves) {
        assertEquals(moves, CLASSES.is(DATA.pool().require(card), CardClass.MOVE), DATA.name(card));
    }

    @ParameterizedTest
    @CsvSource({"st-starter, engine", "st-elves, removal", "st-harmony, removal", "st-harmony, protect",
            "st-movement, move", "st-dwarves, boost"})
    void theDecksHoldTheClassesTheRulesRead(String deck, String type) {
        assertTrue(count(deck, card -> CLASSES.is(card, CardClass.parse(type))) >= 3, deck + " " + type);
    }

    @Test
    void theDecksHoldTheCategoriesAndKeywordsTheRulesRead() {
        assertTrue(count("st-traps", card -> card.categories().contains("Trap")) >= 3, "Cedric's traps");
        assertTrue(count("st-dwarves", card -> card.keywords().contains("armor")) >= 3, "Cecil's armor");
        assertTrue(count("st-symbiosis", card -> !card.categories().isEmpty()) >= 3, "Chireadan's categories");
        assertTrue(count("st-dwarves", card -> card.color() == CardColor.GOLD) >= 3, "Fergus's finishers");
    }

    private static long count(String deck, Predicate<CardDef> test) {
        return DeckPool.standard().find(deck).orElseThrow().deck(DATA.pool()).cards().stream().filter(test).count();
    }
}
