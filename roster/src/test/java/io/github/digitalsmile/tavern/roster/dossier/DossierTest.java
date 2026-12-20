package io.github.digitalsmile.tavern.roster.dossier;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DossierTest {

    private static final DeckList DECK = new DeckList(1, 2, List.of(3, 4));

    private static Observation seen(int burst, Map<Integer, Integer> passes) {
        return new Observation(DECK, passes, OptionalInt.of(2), burst, Map.of(3, 12, 4, 8), List.of(4, 4));
    }

    @Test
    void everyKeyGrowsWithAMatch() {
        var all = List.of(MemoryKey.values());
        var once = Dossier.EMPTY.record(seen(9, Map.of(1, 7)), all);
        var twice = once.record(seen(14, Map.of(1, 5, 2, 2)), all);
        assertEquals(2, twice.matches());
        assertEquals(Optional.of(DECK), twice.decklist());
        assertEquals(OptionalDouble.of(6), twice.passPoint(1));
        assertEquals(OptionalDouble.of(2), twice.passPoint(2));
        assertEquals(OptionalDouble.empty(), twice.passPoint(3));
        assertEquals(new Tally(2, 4), twice.bleedRate());
        assertEquals(OptionalInt.of(14), twice.maxBurst());
        assertEquals(List.of(3, 4), twice.engines(5));
        assertEquals(Map.of(4, 4), twice.mulliganPattern());
    }

    @Test
    void onlyTheRememberedKeysAreRecorded() {
        var dossier = Dossier.EMPTY.record(seen(9, Map.of(1, 7)), List.of(MemoryKey.MAX_BURST));
        assertEquals(1, dossier.matches());
        assertEquals(OptionalInt.of(9), dossier.maxBurst());
        assertEquals(Optional.empty(), dossier.decklist());
        assertEquals(Map.of(), dossier.passPoint());
        assertEquals(Map.of(), dossier.engineList());
    }

    @Test
    void theEngineListKeepsTheMostFrequent() {
        var engines = new HashMap<Integer, Integer>();
        for (int card = 100; card < 100 + 2 * Dossier.KEPT; card++) {
            engines.put(card, card);
        }
        var seen = new Observation(DECK, Map.of(), OptionalInt.empty(), 0, engines, List.of());
        var dossier = Dossier.EMPTY.record(seen, List.of(MemoryKey.ENGINE_LIST))
                .record(new Observation(DECK, Map.of(), OptionalInt.empty(), 0, Map.of(105, 1), List.of()),
                        List.of(MemoryKey.ENGINE_LIST));
        assertEquals(Dossier.KEPT, dossier.engineList().size());
        assertEquals(105, dossier.engines(1).getFirst(), "seen twice");
        assertEquals(List.of(105, 100, 101), dossier.engines(3), "then by id");
    }

    @Test
    void theRowPreferenceRecordsNothing() {
        var dossier = Dossier.EMPTY.record(seen(9, Map.of(1, 7)), List.of(MemoryKey.ROW_PREFERENCE));
        assertEquals(new Dossier(1, Optional.empty(), Map.of(), Tally.EMPTY, OptionalInt.empty(), Map.of(), Map.of(),
                Map.of()), dossier);
    }

    @Test
    void anOlderFilesRowPreferenceIsIgnored() {
        var dossier = DossierCodec.read(JsonReader.parse(
                "{\"matches\": 2, \"maxBurst\": 9, \"rowPreference\": {\"melee\": 5, \"ranged\": 3}}"));
        assertEquals(new Dossier(2, Optional.empty(), Map.of(), Tally.EMPTY, OptionalInt.of(9), Map.of(), Map.of(),
                Map.of()), dossier);
    }

    @Test
    void aDossierComesBackAsItWasWritten() {
        var all = List.of(MemoryKey.values());
        var dossier = Dossier.EMPTY.record(seen(9, Map.of(1, 7, 3, 1)), all);
        assertEquals(dossier, DossierCodec.read(JsonReader.parse(JsonWriter.pretty(DossierCodec.write(dossier)))));
        assertEquals(Dossier.EMPTY, DossierCodec.read(DossierCodec.write(Dossier.EMPTY)));
        assertEquals("{\"matches\":0}", JsonWriter.compact(DossierCodec.write(Dossier.EMPTY)).replace(" ", ""));
    }

    private static MatchRead read(DeckList deck, Outcome outcome) {
        return new MatchRead(0, outcome, 2, 1, 10, new Observation(deck, Map.of(), OptionalInt.empty(), 0, Map.of(),
                List.of()));
    }

    @Test
    void eachDecksResultsAreKeptUnderTheDecklist() {
        // given: two wins and a draw with one deck, its cards dealt in two orders, a loss with another
        var shuffled = new DeckList(1, 2, List.of(4, 3));
        var other = new DeckList(1, 2, List.of(3, 5));
        var keys = List.of(MemoryKey.DECKLIST);
        // when
        var dossier = Dossier.EMPTY.record(read(DECK, Outcome.PLAYER_0_WINS), keys)
                .record(read(shuffled, Outcome.PLAYER_0_WINS), keys)
                .record(read(DECK, Outcome.DRAW), keys)
                .record(read(other, Outcome.PLAYER_1_WINS), keys);
        // then
        assertEquals(new DeckRecord(3, 2), dossier.record(DECK));
        assertEquals(new DeckRecord(3, 2), dossier.record(shuffled), "one deck, whatever its order");
        assertEquals(new DeckRecord(1, 0), dossier.record(other));
        assertEquals(DeckRecord.EMPTY, dossier.record(new DeckList(9, 2, List.of(3))));
        assertEquals(4, dossier.matches());
        assertEquals(Optional.of(other), dossier.decklist(), "the last deck as it was played");
        assertEquals(2.0 / 3, dossier.record(DECK).rate(), 1e-9);
        // and the codec keeps them
        assertEquals(dossier, DossierCodec.read(JsonReader.parse(JsonWriter.pretty(DossierCodec.write(dossier)))));
    }

    @Test
    void aCharacterWhoForgetsDecksKeepsNoResults() {
        var dossier = Dossier.EMPTY.record(read(DECK, Outcome.PLAYER_0_WINS), List.of(MemoryKey.PASS_POINT));
        assertEquals(1, dossier.matches());
        assertEquals(Map.of(), dossier.decks());
    }

    @Test
    void aDeckRecordIsAShareOfItsMatches() {
        assertEquals(new DeckRecord(2, 1), DeckRecord.EMPTY.add(true).add(false));
        assertEquals(0, DeckRecord.EMPTY.rate());
        assertThrows(IllegalArgumentException.class, () -> new DeckRecord(1, 2));
        assertThrows(IllegalArgumentException.class, () -> new Dossier(0, Optional.empty(), Map.of(), Tally.EMPTY,
                OptionalInt.empty(), Map.of(), Map.of(), Map.of(new DeckList(1, 2, List.of(4, 3)),
                new DeckRecord(1, 1))), "a deck by its key only");
    }

    @Test
    void aDeckListedTwiceIsRefused() {
        var json = "{\"matches\": 2, \"decks\": [{\"leader\": 1, \"stratagem\": 2, \"cards\": [3, 4], \"matches\": 1, "
                + "\"wins\": 1}, {\"leader\": 1, \"stratagem\": 2, \"cards\": [4, 3], \"matches\": 1, \"wins\": 0}]}";
        assertThrows(JsonException.class, () -> DossierCodec.read(JsonReader.parse(json)));
    }

    @Test
    void aTallyHasAMeanOnceItSawSomething() {
        assertEquals(OptionalDouble.empty(), Tally.EMPTY.mean());
        assertEquals(OptionalDouble.of(2.5), Tally.EMPTY.add(2).add(3).mean());
        assertThrows(IllegalArgumentException.class, () -> new Tally(-1, 0));
    }

    @ParameterizedTest
    @EnumSource(MemoryKey.class)
    void aMemoryKeyReadsBackFromItsWord(MemoryKey key) {
        assertEquals(key, MemoryKey.parse(key.word()));
    }
}
