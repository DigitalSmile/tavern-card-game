package io.github.digitalsmile.gwent.roster.dossier;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.state.Row;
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

    private static Observation seen(int burst, Map<Integer, Integer> passes, Map<Row, Integer> rows) {
        return new Observation(DECK, passes, OptionalInt.of(2), burst, rows, Map.of(3, 12, 4, 8), List.of(4, 4));
    }

    @Test
    void everyKeyGrowsWithAMatch() {
        var all = List.of(MemoryKey.values());
        var once = Dossier.EMPTY.record(seen(9, Map.of(1, 7), Map.of(Row.MELEE, 3)), all);
        var twice = once.record(seen(14, Map.of(1, 5, 2, 2), Map.of(Row.RANGED, 4)), all);
        assertEquals(2, twice.matches());
        assertEquals(Optional.of(DECK), twice.decklist());
        assertEquals(OptionalDouble.of(6), twice.passPoint(1));
        assertEquals(OptionalDouble.of(2), twice.passPoint(2));
        assertEquals(OptionalDouble.empty(), twice.passPoint(3));
        assertEquals(new Tally(2, 4), twice.bleedRate());
        assertEquals(OptionalInt.of(14), twice.maxBurst());
        assertEquals(Optional.of(Row.RANGED), twice.preferredRow());
        assertEquals(List.of(3, 4), twice.engines(5));
        assertEquals(Map.of(4, 4), twice.mulliganPattern());
    }

    @Test
    void onlyTheRememberedKeysAreRecorded() {
        var dossier = Dossier.EMPTY.record(seen(9, Map.of(1, 7), Map.of(Row.MELEE, 3)), List.of(MemoryKey.MAX_BURST));
        assertEquals(1, dossier.matches());
        assertEquals(OptionalInt.of(9), dossier.maxBurst());
        assertEquals(Optional.empty(), dossier.decklist());
        assertEquals(Map.of(), dossier.passPoint());
        assertEquals(Optional.empty(), dossier.preferredRow());
        assertEquals(Map.of(), dossier.engineList());
    }

    @Test
    void theEngineListKeepsTheMostFrequent() {
        var engines = new HashMap<Integer, Integer>();
        for (int card = 100; card < 100 + 2 * Dossier.KEPT; card++) {
            engines.put(card, card);
        }
        var seen = new Observation(DECK, Map.of(), OptionalInt.empty(), 0, Map.of(), engines, List.of());
        var dossier = Dossier.EMPTY.record(seen, List.of(MemoryKey.ENGINE_LIST))
                .record(new Observation(DECK, Map.of(), OptionalInt.empty(), 0, Map.of(), Map.of(105, 1), List.of()),
                        List.of(MemoryKey.ENGINE_LIST));
        assertEquals(Dossier.KEPT, dossier.engineList().size());
        assertEquals(105, dossier.engines(1).getFirst(), "seen twice");
        assertEquals(List.of(105, 100, 101), dossier.engines(3), "then by id");
    }

    @Test
    void aTieOfRowsGoesToTheMeleeRow() {
        var dossier = Dossier.EMPTY.record(seen(0, Map.of(), Map.of(Row.MELEE, 2, Row.RANGED, 2)),
                List.of(MemoryKey.ROW_PREFERENCE));
        assertEquals(Optional.of(Row.MELEE), dossier.preferredRow());
    }

    @Test
    void aDossierComesBackAsItWasWritten() {
        var all = List.of(MemoryKey.values());
        var dossier = Dossier.EMPTY.record(seen(9, Map.of(1, 7, 3, 1), Map.of(Row.MELEE, 3)), all);
        assertEquals(dossier, DossierCodec.read(JsonReader.parse(JsonWriter.pretty(DossierCodec.write(dossier)))));
        assertEquals(Dossier.EMPTY, DossierCodec.read(DossierCodec.write(Dossier.EMPTY)));
        assertEquals("{\"matches\":0}", JsonWriter.compact(DossierCodec.write(Dossier.EMPTY)).replace(" ", ""));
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
