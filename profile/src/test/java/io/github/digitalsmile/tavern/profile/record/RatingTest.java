package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RatingTest {

    @Test
    void anEvenMatchMovesHalfOfK() {
        assertEquals(new Rating(916), Rating.START.after(900, Result.WIN_2_1));
        assertEquals(new Rating(884), Rating.START.after(900, Result.LOSS_0_2));
        assertEquals(Rating.START, Rating.START.after(900, Result.DRAW));
    }

    @Test
    void beatingAStrongerCharacterGainsMore() {
        int gain = Rating.START.after(StrengthTier.T4.placeholderElo(), Result.WIN_2_0).elo() - 900;
        assertEquals(32, gain, "a 900 beating 1800 takes nearly all of K");
        assertEquals(900, Rating.START.after(StrengthTier.T4.placeholderElo(), Result.LOSS_1_2).elo(),
                "and loses nearly nothing to it");
    }

    @Test
    void theBandIsTheTierContainingTheRatingOrTheOneBelow() {
        assertEquals(StrengthTier.T1, Rating.START.band());
        assertEquals(StrengthTier.T1, new Rating(1050).band(), "between T1 and T2");
        assertEquals(StrengthTier.T2, new Rating(1100).band());
        assertEquals(StrengthTier.T3, new Rating(1650).band());
        assertEquals(StrengthTier.T5, new Rating(2400).band());
        assertEquals(StrengthTier.T1, new Rating(600).band());
        assertEquals(1500, StrengthTier.T3.placeholderElo());
    }
}
