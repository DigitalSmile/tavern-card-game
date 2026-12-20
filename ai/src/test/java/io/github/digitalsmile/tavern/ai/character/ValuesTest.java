package io.github.digitalsmile.tavern.ai.character;

import io.github.digitalsmile.tavern.ai.eval.Weights;
import io.github.digitalsmile.tavern.ai.policy.PassPolicy;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValuesTest {

    @Test
    void neutralValuesAreTierOne() {
        assertEquals(Weights.DEFAULT, Values.NEUTRAL.weights(Weights.DEFAULT, Set.of()));
        assertEquals(PassPolicy.DEFAULT, Values.NEUTRAL.pass(PassPolicy.DEFAULT));
    }

    @Test
    void valuesScaleTheirTerms() {
        var values = new Values(1.4, 0.5, 2, 1, 1.8, 0);
        var weights = values.weights(Weights.DEFAULT, Set.of());
        assertEquals(1.4, weights.tempo(), 1e-9);
        assertEquals(4, weights.card(), 1e-9);
        assertEquals(1, weights.armor(), 1e-9);
        assertEquals(6, weights.shield(), 1e-9);
        assertEquals(2, weights.vitality(), 1e-9);
        assertEquals(1, weights.charge(), 1e-9);
        assertEquals(0.8, weights.hold(), 1e-9, "finisher above neutral holds provisions");
        assertEquals(Weights.DEFAULT.roundWin(), weights.roundWin());
        assertEquals(Weights.DEFAULT.hazard(), weights.hazard());
        assertEquals(0, new Values(1, 1, 1, 1, 0.5, 0).weights(Weights.DEFAULT, Set.of()).hold(),
                "a low finisher holds nothing back");
    }

    @Test
    void answersWeighTheRemovalKeptInHand() {
        assertEquals(0, Values.NEUTRAL.weights(Weights.DEFAULT, Set.of()).answer(), "neutral: no term");
        assertEquals(1.6, new Values(1, 1, 1, 1.4, 1, 0).weights(Weights.DEFAULT, Set.of()).answer(), 1e-9);
        assertEquals(-1.6, new Values(1, 1, 1, 0.6, 1, 0).weights(Weights.DEFAULT, Set.of()).answer(), 1e-9);
        assertEquals(0, new Values(1, 1, 1, 0.2, 1, 0).weights(Weights.DEFAULT, Set.of(Mask.CARDS)).answer(), 1e-9,
                "never below what a card is worth");
    }

    @Test
    void masksSetTermsToZero() {
        var weights = Values.NEUTRAL.weights(Weights.DEFAULT, Set.of(Mask.CARDS, Mask.ENGINE, Mask.HAZARD));
        assertEquals(new Weights(0, 60, 0, 0, 0, 0, 1, 0, 0), weights);
        var noTempo = new Values(1, 1, 1, 1, 2, 0).weights(Weights.DEFAULT, Set.of(Mask.TEMPO, Mask.FINISHER));
        assertEquals(0, noTempo.tempo());
        assertEquals(0, noTempo.hold());
        assertEquals(Weights.DEFAULT.hazard() / 2,
                Values.NEUTRAL.weights(Weights.DEFAULT, Set.of(Mask.HAZARD_HALVED)).hazard(), 1e-9, "Vaska");
    }

    @Test
    void riskMovesThePassRules() {
        var bold = new Values(1, 1, 1, 1, 1, 1).pass(PassPolicy.DEFAULT);
        assertEquals(new PassPolicy(11, 30, 12), bold);
        var careful = new Values(1, 1, 1, 1, 1, -1).pass(PassPolicy.DEFAULT);
        assertEquals(new PassPolicy(20, 10, 4), careful);
    }

    @Test
    void valuesStayInRange() {
        assertThrows(IllegalArgumentException.class, () -> new Values(-0.1, 1, 1, 1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Values(1, 3.5, 1, 1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Values(1, 1, 1, 1, 1, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new Values(Double.NaN, 1, 1, 1, 1, 0));
    }

    @Test
    void masksHaveWords() {
        for (var mask : Mask.values()) {
            assertEquals(mask, Mask.parse(mask.word()));
        }
        assertEquals(Mask.HAZARD_HALVED, Mask.parse("hazard-halved"));
        assertThrows(IllegalArgumentException.class, () -> Mask.parse("answers"));
    }
}
