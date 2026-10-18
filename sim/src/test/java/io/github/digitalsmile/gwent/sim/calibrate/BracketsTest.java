package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BracketsTest {

    private static final int TOP = Ladder.RUNGS.size() - 1;

    /// One T2 Character (band 1100–1300) measured at `level` with `elo`.
    private static void measure(Brackets brackets, int level, double elo) {
        brackets.record(new int[]{level}, new double[]{elo});
    }

    @Test
    void ottoBambersSwingIsNarrowedToTheRungsBetween() {
        // given: otto-bamber's first calibration, rounds 1 to 5 (ADR 0107, ADR 0148)
        var brackets = new Brackets(List.of(StrengthTier.T2));
        measure(brackets, 2, 517);
        measure(brackets, 10, 1491);
        measure(brackets, 6, 1079);
        measure(brackets, 8, 1460);
        // then: rung 5 was the tuner's next proposal; 7 is the only rung left between 6 and 8
        assertEquals(6, brackets.weak(0));
        assertEquals(8, brackets.strong(0));
        assertEquals(7, brackets.narrow(0, 5));
        assertEquals(7, brackets.narrow(0, 12));
        assertEquals(7, brackets.narrow(0, 7));
    }

    @Test
    void aProposalBetweenTheBracketsStands() {
        var brackets = new Brackets(List.of(StrengthTier.T2));
        measure(brackets, 3, 900);
        measure(brackets, 12, 1500);
        assertEquals(5, brackets.narrow(0, 5));
        assertEquals(4, brackets.narrow(0, 1), "the nearest rung above the one too weak");
        assertEquals(11, brackets.narrow(0, 20), "the nearest rung below the one too strong");
        measure(brackets, 7, 1200);
        assertEquals(3, brackets.weak(0), "a rung in the band brackets nothing");
        assertEquals(12, brackets.strong(0));
    }

    @Test
    void withNoRungBetweenItKeepsTheOneNearerTheBand() {
        var brackets = new Brackets(List.of(StrengthTier.T2));
        measure(brackets, 7, 1090);
        measure(brackets, 8, 1416);
        assertEquals(7, brackets.narrow(0, 8), "10 below beats 116 above");

        var other = new Brackets(List.of(StrengthTier.T2));
        measure(other, 7, 1000);
        measure(other, 8, 1310);
        assertEquals(8, other.narrow(0, 7), "10 above beats 100 below");
    }

    @Test
    void aRungInTheBandNearItsEdgeBracketsToo() {
        // given: a T2 measured at 1120 and at 1290, both in the band 1100-1300 but off the aim 1140-1260 (ADR 0206)
        var brackets = new Brackets(List.of(StrengthTier.T2));
        measure(brackets, 6, 1120);
        measure(brackets, 9, 1290);
        // then: 6 counts as too weak and 9 as too strong, so the tuning tries 7 and 8
        assertEquals(6, brackets.weak(0));
        assertEquals(9, brackets.strong(0));
        assertEquals(7, brackets.narrow(0, 2));
        assertEquals(8, brackets.narrow(0, 15));
        // and a rung on the aim brackets nothing
        measure(brackets, 8, 1250);
        assertEquals(9, brackets.strong(0));
    }

    @Test
    void theLadderEndsHoldTheirCharacters() {
        var strong = new Brackets(List.of(StrengthTier.T1));
        measure(strong, 0, 1100);
        assertEquals(0, strong.narrow(0, 0), "too strong even at the bottom: stays there");

        var weak = new Brackets(List.of(StrengthTier.T4));
        measure(weak, TOP, 1600);
        assertEquals(TOP, weak.narrow(0, TOP), "too weak even at the top: stays there");

        var none = new Brackets(List.of(StrengthTier.T3));
        assertEquals(TOP, none.narrow(0, TOP + 5), "nothing learned: the proposal, on the ladder");
        assertEquals(-1, none.weak(0));
        assertEquals(Integer.MAX_VALUE, none.strong(0));
    }

    @Test
    void theSameRungKeepsItsNearerMeasure() {
        var brackets = new Brackets(List.of(StrengthTier.T2, StrengthTier.T3));
        brackets.record(new int[]{7, 4}, new double[]{1050, 1300});
        brackets.record(new int[]{7, 4}, new double[]{1095, 1350});
        brackets.record(new int[]{8, 9}, new double[]{1305, 1650});
        assertEquals(7, brackets.narrow(0, 8), "rung 7 keeps its nearer measure, 5 below; a tie with 5 above keeps the weaker");
        assertEquals(5, brackets.narrow(1, 2), "the second Character keeps its own brackets");
    }
}
