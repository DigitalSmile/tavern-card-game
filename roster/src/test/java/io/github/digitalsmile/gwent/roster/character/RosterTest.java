package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.belief.Archetype;
import io.github.digitalsmile.gwent.ai.belief.BeliefFlaw;
import io.github.digitalsmile.gwent.ai.belief.Source;
import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.character.rule.Grudge;
import io.github.digitalsmile.gwent.ai.character.rule.NeverPassFirst;
import io.github.digitalsmile.gwent.ai.character.rule.NoLeaderBefore;
import io.github.digitalsmile.gwent.ai.character.rule.NoLeaderBeforeTheirGold;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtLead;
import io.github.digitalsmile.gwent.ai.character.rule.ProtectFirst;
import io.github.digitalsmile.gwent.ai.character.rule.ProtectLowest;
import io.github.digitalsmile.gwent.ai.character.rule.WaitForTarget;
import io.github.digitalsmile.gwent.ai.eval.RoundPlan;
import io.github.digitalsmile.gwent.ai.tree.Conduct;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.roster.card.CardClassifier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.Plan;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.roster.dossier.Observation;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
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

/// The roster as game-flow section 6 has it: the first release's 24 (ADR 0099) and the expansion's 32
/// (ADR 0116).
@Tag("data")
class RosterTest {

    private final Roster roster = Roster.standard();
    private final CardData data = CardData.standard();

    @Test
    void everyFactionsCharactersFromTheLowestTierUp() {
        assertEquals(56, roster.all().size());
        assertEquals(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD, Faction.MONSTERS, Faction.SKELLIGE,
                Faction.SCOIATAEL), roster.factions());
        var counts = Map.of(Faction.NORTHERN_REALMS, 12, Faction.NILFGAARD, 12, Faction.MONSTERS, 11,
                Faction.SKELLIGE, 10, Faction.SCOIATAEL, 11);
        for (var faction : roster.factions()) {
            var characters = roster.of(faction);
            assertEquals(counts.get(faction), characters.size(), faction.name());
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
                        StrengthTier.T4, 2L),
                Faction.MONSTERS, Map.of(StrengthTier.T1, 2L, StrengthTier.T2, 4L, StrengthTier.T3, 3L,
                        StrengthTier.T4, 2L),
                Faction.SKELLIGE, Map.of(StrengthTier.T1, 2L, StrengthTier.T2, 3L, StrengthTier.T3, 3L,
                        StrengthTier.T4, 2L),
                Faction.SCOIATAEL, Map.of(StrengthTier.T1, 2L, StrengthTier.T2, 4L, StrengthTier.T3, 3L,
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
            if (character.deck().starter()) {
                assertEquals(StrengthTier.T1, character.tier(), character.id());
            }
        }
        for (var faction : roster.factions()) {
            assertTrue(roster.of(faction).stream().anyMatch(character -> character.deck().starter()), faction.name());
        }
        var offStarter = roster.all().stream().filter(character -> character.tier() == StrengthTier.T1)
                .filter(character -> !character.deck().starter()).map(CharacterProfile::id).toList();
        assertEquals(List.of("bernard-tulle"), offStarter, "ADR 0203 moves Bernard Tulle to ng-tactics and Dodger to"
                + " mo-starter");
    }

    @Test
    void theTiersAddUpToGameFlows() {
        var tiers = roster.all().stream().collect(Collectors.groupingBy(CharacterProfile::tier,
                () -> new EnumMap<>(StrengthTier.class), Collectors.counting()));
        assertEquals(Map.of(StrengthTier.T1, 10L, StrengthTier.T2, 18L, StrengthTier.T3, 18L, StrengthTier.T4, 10L),
                tiers, "T5, the grand master, waits for M11");
    }

    @Test
    void everySignatureRuleIsPlayedAndSevenFlawsMask() {
        var filters = roster.all().stream().flatMap(character -> character.signature().stream())
                .filter(rule -> rule.rule().isPresent()).count();
        var conducts = roster.all().stream().flatMap(character -> character.signature().stream())
                .filter(rule -> rule.conduct().isPresent()).count();
        assertEquals(54, filters);
        assertEquals(3, conducts);
        assertTrue(roster.all().stream().flatMap(character -> character.signature().stream()).allMatch(Signature::played));
        var masked = roster.all().stream().filter(character -> character.flaws().stream().anyMatch(flaw -> !flaw.masked().isEmpty()))
                .collect(Collectors.toMap(CharacterProfile::id, character -> character.persona().masked()));
        assertEquals(Map.of("aldert-geert", Set.of(Mask.CARDS), "thirteen", Set.of(Mask.ENGINE),
                "tobias-hoffman", Set.of(Mask.HAZARD), "haddy-of-midcopse", Set.of(Mask.HAZARD),
                "vaska", Set.of(Mask.HAZARD_HALVED), "elihal", Set.of(Mask.HAZARD), "seherim", Set.of(Mask.CARDS)),
                masked);
    }

    @Test
    void theSearchsConductsAndTheFlawRules() {
        var classes = CardClassifier.standard();
        assertEquals(new Conduct(2, 0, 0), roster.find("barnabas-basil-foulty").orElseThrow().persona().conduct());
        assertEquals(new Conduct(0, 0.8, 0), roster.find("raymond-maarloeve").orElseThrow().persona().conduct());
        assertEquals(new Conduct(0, 0, 0.25), roster.find("zyvik").orElseThrow().persona().conduct());
        var joachim = roster.find("joachim-von-gratz").orElseThrow().persona(Dossier.EMPTY, classes);
        assertEquals(List.of(new ProtectFirst(classes), new ProtectLowest(classes)), joachim.filters());
        assertEquals(List.of(new NoLeaderBeforeTheirGold(), new WaitForTarget("seize", 7)),
                roster.find("irina-renarde").orElseThrow().persona().filters());
        var albert = roster.find("albert-vegelbud").orElseThrow();
        var met = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of()), Map.of(), OptionalInt.empty(), 0,
                Map.of(), Map.of(122301, 9), List.of()), albert.memory());
        assertEquals(new Grudge(Set.of(122301)), albert.persona(met).filters().getLast(), "the card that beat him");
        assertEquals(new Grudge(Set.of()), albert.persona().filters().getLast());
    }

    @Test
    void theDecksPlansWeighTheRounds() {
        var aryan = roster.find("aryan-la-valette").orElseThrow();
        assertEquals(Plan.R1_ALL_IN.roundPlan(), aryan.persona().plan(), "nr-siege goes all in");
        assertEquals(RoundPlan.EVEN, roster.find("stjepan").orElseThrow().persona().plan(), "a starter has no Plan");
    }

    @Test
    void fourFlawsAreBeliefs() {
        var flawed = roster.all().stream().filter(character -> character.flaws().stream().anyMatch(flaw -> !flaw.belief().isEmpty()))
                .collect(Collectors.toMap(CharacterProfile::id, character -> character.belief(data.pool(), Dossier.EMPTY).flaws()));
        assertEquals(Map.of("stjepan", Set.of(BeliefFlaw.NO_COUNTING), "shakeslock", Set.of(BeliefFlaw.PARANOID),
                "raymond-maarloeve", Set.of(BeliefFlaw.CONSISTENT), "cedric", Set.of(BeliefFlaw.FROZEN)), flawed);
    }

    @Test
    void eachTierBelievesAsGameFlowSays() {
        for (var character : roster.all()) {
            var belief = character.belief(data.pool(), Dossier.EMPTY);
            assertEquals(character.tier().source(), belief.source(), character.id());
            assertEquals(character.tier() != StrengthTier.T2, belief.counting(), character.id());
            for (var faction : roster.factions()) {
                assertEquals(8, belief.knowledge().decks(faction).size(), faction.name());
            }
        }
        assertEquals(List.of(Source.FACTION, Source.ARCHETYPE, Source.ARCHETYPE, Source.REMEMBERED, Source.EXACT),
                Arrays.stream(StrengthTier.values()).map(StrengthTier::source).toList());
    }

    @Test
    void aMasterReadsTheListTheDossierRemembers() {
        var velerad = roster.find("velerad").orElseThrow();
        var list = DeckPool.standard().find("ng-knights").orElseThrow().list();
        var known = Dossier.EMPTY.record(new Observation(list, Map.of(), OptionalInt.empty(), 0, Map.of(), Map.of(),
                List.of()), velerad.memory());
        var belief = velerad.belief(data.pool(), known);
        assertEquals(Optional.of(list.leaderId()), belief.remembered().map(Archetype::leader));
        assertEquals(Optional.empty(), velerad.belief(data.pool(), Dossier.EMPTY).remembered());
        var stjepan = roster.find("stjepan").orElseThrow();
        assertEquals(Optional.empty(), stjepan.belief(data.pool(), Dossier.EMPTY.record(new Observation(list, Map.of(),
                OptionalInt.empty(), 0, Map.of(), Map.of(), List.of()), velerad.memory())).remembered(),
                "one who does not remember lists reads none");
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
    void raymondKeepsHisFirstRuleAndConductsTheSecond() {
        var raymond = roster.find("raymond-maarloeve").orElseThrow();
        assertEquals(Optional.of(new NoLeaderBefore(3, true)), raymond.signature().getFirst().rule());
        assertFalse(raymond.signature().getLast().rule().isPresent());
        assertEquals(Optional.of(new Conduct(0, 0.8, 0)), raymond.signature().getLast().conduct());
        assertEquals(List.of(MemoryKey.DECKLIST, MemoryKey.PASS_POINT, MemoryKey.MULLIGAN_PATTERN,
                MemoryKey.BLEED_RATE), raymond.memory());
    }

    @Test
    void aCharacterPlaysAnotherDeckOfItsLineupAsItself() {
        // given: Velerad and Nilfgaard's Toussaint Tourney (ADR 0166)
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var knights = DeckPool.standard().find("ng-knights").orElseThrow();
        // when
        var lined = velerad.withDeck(knights);
        // then: the deck and its faction change, nothing else
        assertEquals(knights, lined.deck());
        assertEquals(Faction.NILFGAARD, lined.faction());
        assertEquals(velerad.values(), lined.values());
        assertEquals(velerad.signature(), lined.signature());
        assertEquals(velerad.flaws(), lined.flaws());
        assertEquals(velerad.budget(), lined.budget());
        assertEquals(velerad.tier(), lined.tier());
    }
}
