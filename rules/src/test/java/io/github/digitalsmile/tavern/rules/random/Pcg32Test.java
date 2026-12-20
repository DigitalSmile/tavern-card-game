package io.github.digitalsmile.tavern.rules.random;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Pcg32Test {

    @Test
    void matchesReferenceImplementation() {
        // pcg32-demo of the reference C library: pcg32_srandom_r(&rng, 42u, 54u)
        var rng = Pcg32.seeded(42, 54);
        int[] expected = {0xa15c02b7, 0x7b47f409, 0xba1d3330, 0x83d2f293, 0xbfa4784b, 0xcbed606e};
        for (int value : expected) {
            assertEquals(value, rng.nextInt());
        }
    }

    @Test
    void sameSeedSameSequence() {
        var a = Pcg32.seeded(7);
        var b = Pcg32.seeded(7);
        for (int i = 0; i < 100; i++) {
            assertEquals(a.nextInt(), b.nextInt());
        }
        assertNotEquals(Pcg32.seeded(7).nextInt(), Pcg32.seeded(8).nextInt());
    }

    @Test
    void copyIsIndependent() {
        var rng = Pcg32.seeded(3);
        rng.nextInt();
        var copy = rng.copy();
        int next = rng.nextInt();
        assertEquals(next, copy.nextInt());
        rng.nextInt();
        assertNotEquals(rng.state(), copy.state());
    }

    @Test
    void restoreContinuesTheSequence() {
        var rng = Pcg32.seeded(11);
        rng.nextLong();
        var restored = Pcg32.restore(rng.state(), rng.increment());
        assertEquals(rng.nextLong(), restored.nextLong());
        assertThrows(IllegalArgumentException.class, () -> Pcg32.restore(1, 2));
    }

    @Test
    void boundedValuesStayInRangeAndCoverIt() {
        var rng = Pcg32.seeded(5);
        int[] counts = new int[7];
        for (int i = 0; i < 7000; i++) {
            counts[rng.nextInt(7)]++;
        }
        for (int count : counts) {
            assertTrue(count > 800 && count < 1200, Arrays.toString(counts));
        }
        assertThrows(IllegalArgumentException.class, () -> rng.nextInt(0));
    }

    @Test
    void doublesAreInUnitInterval() {
        var rng = Pcg32.seeded(9);
        for (int i = 0; i < 1000; i++) {
            double d = rng.nextDouble();
            assertTrue(d >= 0 && d < 1);
        }
    }

    @Test
    void shuffleIsADeterministicPermutation() {
        int[] a = IntStream.range(0, 20).toArray();
        int[] b = a.clone();
        Pcg32.seeded(1).shuffle(a, 0, a.length);
        Pcg32.seeded(1).shuffle(b, 0, b.length);
        assertArrayEquals(a, b);
        assertArrayEquals(IntStream.range(0, 20).toArray(), IntStream.of(a).sorted().toArray());
        assertTrue(!Arrays.equals(a, IntStream.range(0, 20).toArray()));
    }
}
