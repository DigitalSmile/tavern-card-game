package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.character.rule.NeverPassFirst;
import io.github.digitalsmile.gwent.ai.character.rule.NoLeaderBefore;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtLead;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.roster.dossier.Observation;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The first release's roster as game-flow section 6 has it (ADR 0099).
class RosterTest {

    private final Roster roster = Roster.standard();

    @Test
    void twelveCharactersPerFactionFromTheLowestTierUp() {
        assertEquals(24, roster.all().size());
        assertEquals(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD), roster.factions());
        for (var faction : roster.factions()) {
            var characters = roster.of(faction);
            assertEquals(12, characters.size(), faction.name());
            for (int i = 1; i < characters.size(); i++) {
                assertTrue(characters.get(i - 1).tier().compareTo(characters.get(i).tier()) <= 0,
                        characters.get(i).id() + " comes before a lower Tier");
            }
        }
    }

    @Test
    void theTiersAreGameFlows() {
        var expected = Map.of(
                Faction.NORTHERN_REALMS, Map.of(StrengthTier.T1, 2L, StrengthTier.T2, 4L, StrengthTier.T3, 4L,
                        StrengthTier.T4, 2L),
                Faction.NILFGAARD, Map.of(StrengthTier.T1, 2L, StrengthTier.T2, 3L, StrengthTier.T3, 5L,
                        StrengthTier.T4, 2L));
        for (var faction : roster.factions()) {
            assertEquals(expected.get(faction), roster.of(faction).stream()
                    .collect(Collectors.groupingBy(CharacterProfile::tier, () -> new EnumMap<>(StrengthTier.class),
                            Collectors.counting())), faction.name());
        }
    }

    @Test
    void everyCharacterPlaysADeckOfThePoolAndSpeaksBothLanguages() {
        var pool = DeckPool.standard();
        for (var character : roster.all()) {
            assertEquals(Optional.of(character.deck()), pool.find(character.deck().id()), character.id());
            var texts = new ArrayList<Localized>(List.of(character.name(), character.title()));
            character.signature().forEach(rule -> texts.add(rule.text()));
            character.flaws().forEach(flaw -> texts.add(flaw.text()));
            for (var text : texts) {
                assertTrue(text.has("ru"), character.id() + ": " + text.in("en"));
            }
        }
    }

    @Test
    void theStartersAreTheTavernsDecks() {
        for (var character : roster.all()) {
            assertEquals(character.tier() == StrengthTier.T1, character.deck().starter(), character.id());
        }
    }

    @Test
    void sixteenSignatureRulesAndThreeFlawsPlayOnTierOne() {
        var kept = roster.all().stream().flatMap(character -> character.signature().stream())
                .filter(rule -> rule.rule().isPresent()).count();
        var waiting = roster.all().stream().flatMap(character -> character.signature().stream())
                .filter(rule -> rule.rule().isEmpty()).count();
        assertEquals(16, kept);
        assertEquals(9, waiting);
        var masked = roster.all().stream().filter(character -> character.flaws().stream().anyMatch(Flaw::onTierOne))
                .collect(Collectors.toMap(CharacterProfile::id, character -> character.persona().masked()));
        assertEquals(Map.of("aldert-geert", Set.of(Mask.CARDS), "thirteen", Set.of(Mask.ENGINE),
                "tobias-hoffman", Set.of(Mask.HAZARD)), masked);
    }

    @Test
    void zyvikIsGameFlowsExample() {
        var zyvik = roster.find("zyvik").orElseThrow();
        assertEquals("Зивик", zyvik.name().in("ru"));
        assertEquals(StrengthTier.T2, zyvik.tier());
        assertEquals(Origin.W2, zyvik.origin());
        assertEquals("nr-siege", zyvik.deck().id());
        assertEquals(new Values(1.4, 0.6, 1, 1, 1, 0.5), zyvik.values());
        assertEquals(List.of(new NeverPassFirst(1)), zyvik.persona().filters());
        assertEquals(List.of(MemoryKey.PASS_POINT), zyvik.memory());
    }

    @Test
    void renualdsThresholdFollowsThePlayersLargestBurst() {
        var renuald = roster.find("renuald-aep-matsen").orElseThrow();
        assertEquals(List.of(new PassAtLead(1, 10)), renuald.persona().filters());
        var burst = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(), OptionalInt.empty(),
                17, Map.of(), Map.of(), List.of()), renuald.memory());
        assertEquals(List.of(new PassAtLead(1, 17)), renuald.persona(burst).filters());
        var small = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(), OptionalInt.empty(),
                6, Map.of(), Map.of(), List.of()), renuald.memory());
        assertEquals(List.of(new PassAtLead(1, 10)), renuald.persona(small).filters(), "never below his own");
        var zyvik = roster.find("zyvik").orElseThrow();
        assertEquals(zyvik.persona().filters(), zyvik.persona(burst).filters(), "the others read nothing yet");
    }

    @Test
    void raymondKeepsHisFirstRuleAndWaitsForTheSecond() {
        var raymond = roster.find("raymond-maarloeve").orElseThrow();
        assertEquals(Optional.of(new NoLeaderBefore(3, true)), raymond.signature().getFirst().rule());
        assertFalse(raymond.signature().getLast().rule().isPresent());
        assertEquals(List.of(MemoryKey.DECKLIST, MemoryKey.PASS_POINT, MemoryKey.MULLIGAN_PATTERN,
                MemoryKey.BLEED_RATE), raymond.memory());
    }
}
