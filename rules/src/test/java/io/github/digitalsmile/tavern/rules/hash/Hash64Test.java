package io.github.digitalsmile.tavern.rules.hash;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/// Contract shared by both sinks: bulk puts equal single puts, and order and values matter.
class Hash64Test {

    private static final int[] INTS = {7, -1, 0, 1 << 20, 42};
    private static final byte[] BYTES = {3, (byte) 0xff, 0};
    private static final boolean[] BOOLEANS = {true, false, true};

    @Test
    void bulkPutsEqualSinglePuts() {
        for (Supplier<Hash64> sink : sinks()) {
            var single = sink.get();
            for (int value : INTS) {
                single.putInt(value);
            }
            for (int i = 0; i < 2; i++) {
                single.putByte(BYTES[i]);
            }
            for (boolean value : BOOLEANS) {
                single.putBoolean(value);
            }
            var bulk = sink.get().putInts(INTS, INTS.length).putBytes(BYTES, 2).putBooleans(BOOLEANS, BOOLEANS.length);
            assertEquals(single.value(), bulk.value());
        }
    }

    @Test
    void bulkPutsReadOnlyTheGivenCount() {
        for (Supplier<Hash64> sink : sinks()) {
            assertEquals(sink.get().putInt(7).value(), sink.get().putInts(INTS, 1).value());
            assertEquals(sink.get().value(), sink.get().putInts(INTS, 0).value());
        }
    }

    @Test
    void orderAndValuesMatter() {
        for (Supplier<Hash64> sink : sinks()) {
            assertNotEquals(sink.get().putInt(1).putInt(2).value(), sink.get().putInt(2).putInt(1).value());
            assertNotEquals(sink.get().putInt(0).value(), sink.get().value(), "a zero still counts");
            assertNotEquals(sink.get().putInt(0).putInt(0).value(), sink.get().putInt(0).value());
        }
    }

    @Test
    void wordHashSpreadsSmallStates() {
        // every pair of small values in two slots, as in a state: no collisions
        var seen = new HashSet<Long>();
        for (int a = -50; a < 50; a++) {
            for (int b = -50; b < 50; b++) {
                seen.add(new WordHash64().putInt(a).putInt(b).value());
            }
        }
        assertEquals(100 * 100, seen.size());
    }

    private static List<Supplier<Hash64>> sinks() {
        return List.of(Fnv1a64::new, WordHash64::new);
    }
}
