package io.github.digitalsmile.tavern.app.character.banter;

import io.github.digitalsmile.tavern.app.i18n.Language;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// When a Character speaks and what it says (ADR 0158).
class BanterTest {

    private static final BanterBook BOOK = BanterBook.standard();

    /// A generator whose doubles are all `value`; its ints come from a seeded one.
    private static RandomGenerator always(double value) {
        var ints = new SplittableRandom(3);
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return ints.nextLong();
            }

            @Override
            public double nextDouble() {
                return value;
            }

            @Override
            public int nextInt(int bound) {
                return ints.nextInt(bound);
            }
        };
    }

    @Test
    void itGreetsWithItsOwnLineFirstAndTheVoicesAfterwards() {
        var banter = new Banter(BOOK, "zyvik", always(0));
        assertEquals("soldier", banter.voice());
        var first = banter.say(Situation.GREETING, Language.ENGLISH, 0).orElseThrow();
        assertEquals(BOOK.greeting("zyvik", Language.ENGLISH).orElseThrow(), first.text());
        assertEquals(Banter.SHOWN, first.until(), 1e-9);
        assertTrue(banter.greeted());
        var again = banter.say(Situation.GREETING, Language.RUSSIAN, 100).orElseThrow();
        assertTrue(BOOK.lines("soldier", Situation.GREETING, Language.RUSSIAN).contains(again.text()),
                "then the voice's, in the language asked");
    }

    @Test
    void theEndsAreAlwaysSpokenAboutAndTheRestOnlyAfterAQuiet() {
        var banter = new Banter(BOOK, "zyvik", always(0));
        assertTrue(banter.say(Situation.ROUND_WON, Language.ENGLISH, 0).isPresent());
        assertTrue(banter.say(Situation.STRONG_PLAY, Language.ENGLISH, 1).isEmpty(), "over the line just said");
        assertTrue(banter.say(Situation.ROUND_LOST, Language.ENGLISH, 2).isPresent(), "an end is always spoken");
        double quiet = 2 + Banter.GAP;
        assertTrue(Banter.GAP < Banter.SHOWN, "it talks through the match: a new line before the last one goes");
        assertTrue(banter.say(Situation.STRONG_PLAY, Language.ENGLISH, quiet - 0.1).isEmpty());
        assertTrue(banter.say(Situation.STRONG_PLAY, Language.ENGLISH, quiet).isPresent(), "after the quiet");
        var unlucky = new Banter(BOOK, "zyvik", always(0.99));
        assertTrue(unlucky.say(Situation.PLAYED, Language.ENGLISH, 0).isEmpty(), "an ordinary move only mostly");
        assertTrue(unlucky.say(Situation.STRONG_PLAY, Language.ENGLISH, 0).isPresent(), "a swing always (ADR 0162)");
        assertTrue(unlucky.say(Situation.MATCH_LOST, Language.ENGLISH, 0).isPresent());
    }

    @Test
    void itNeverSaysTheSameLineTwiceInARowAboutOneSituation() {
        var banter = new Banter(BOOK, "dodger", new SplittableRandom(11));
        var said = new ArrayList<String>();
        for (int i = 0; i < 40; i++) {
            said.add(banter.say(Situation.ROUND_WON, Language.ENGLISH, i).orElseThrow().text());
        }
        for (int i = 1; i < said.size(); i++) {
            assertNotEquals(said.get(i - 1), said.get(i));
        }
        assertEquals(3, said.stream().distinct().count(), "all three lines in turn");
    }
}
