package io.github.digitalsmile.tavern.rules.random;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SplitMixTest {

    @Test
    void matchesTheReferenceStream() {
        // splitmix64.c seeded 1234567: its first five next() outputs
        String[] expected = {"6457827717110365317", "3203168211198807973", "9817491932198370423",
                "4593380528125082431", "16408922859458223821"};
        for (int index = 0; index < expected.length; index++) {
            assertEquals(Long.parseUnsignedLong(expected[index]), SplitMix.at(1234567, index), "value " + index);
        }
    }

    @Test
    void isTheStreamOfSplittableRandom() {
        for (long seed : new long[]{0, 1, -1, 42, Long.MIN_VALUE}) {
            var random = new SplittableRandom(seed);
            for (int index = 0; index < 20; index++) {
                assertEquals(random.nextLong(), SplitMix.at(seed, index), seed + " at " + index);
            }
        }
    }

    @Test
    void theFinaliserIsPinned() {
        assertEquals(0, SplitMix.mix(0), "zero is its fixed point");
        assertEquals(0x5692161d100b05e5L, SplitMix.mix(1));
        assertEquals(0xe220a8397b1dcdafL, SplitMix.mix(SplitMix.GAMMA));
        assertEquals(SplitMix.mix(SplitMix.GAMMA), SplitMix.at(0, 0));
    }

    @Test
    void theSeedsItGaveBeforeItHadAHome() {
        // what the copies it replaced returned: a Series' Match seed (7, Match 3), a deck search's mix (-1, 41)
        // and a target pick's scramble (123)
        assertEquals(-7693578145408079413L, SplitMix.at(7, 3));
        assertEquals(-5565624276005328774L, SplitMix.at(-1, 41));
        assertEquals(1658732843, (int) SplitMix.mix(123 + SplitMix.GAMMA));
    }
}
