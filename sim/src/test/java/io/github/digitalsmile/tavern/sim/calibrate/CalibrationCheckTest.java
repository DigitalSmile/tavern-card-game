package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `calibrate check` (ADR 0208) on calibrations made up for it.
class CalibrationCheckTest {

    private static final List<CharacterProfile> CHARACTERS =
            Roster.standard().all().stream().limit(3).toList();

    /// Each of `CHARACTERS` in the middle of its band, one deck rated.
    private static Map<String, Integer> centred() {
        var elo = new HashMap<String, Integer>();
        CHARACTERS.forEach(character -> elo.put(character.id(), middle(character.tier())));
        return elo;
    }

    private static int middle(StrengthTier tier) {
        return (tier.low() + tier.high()) / 2;
    }

    private static Calibration calibration(Map<String, Integer> elo, int matches) {
        return new Calibration(elo, Map.of("deck", 1500), Map.of("deck", Map.of(1, 2.0)), matches, 20);
    }

    @Test
    void everyCharacterInItsBandAndEveryDeckRatedPasses() {
        var check = CalibrationCheck.of(calibration(centred(), 40), CHARACTERS, List.of("deck"));

        assertTrue(check.passed(), String.join("\n", check.lines()));
        assertEquals("the calibration meets the exit criterion", check.lines().getLast());
    }

    @Test
    void aCharacterOutsideItsBandIsNamedWithItsDistance() {
        var elo = centred();
        var first = CHARACTERS.getFirst();
        elo.put(first.id(), first.tier().low() - 25);

        var check = CalibrationCheck.of(calibration(elo, 40), CHARACTERS, List.of("deck"));

        assertFalse(check.passed());
        assertEquals(List.of(first.id() + " " + first.tier() + " at " + (first.tier().low() - 25) + ", 25 outside"),
                check.outside());
    }

    @Test
    void anUnmeasuredCharacterAnUnratedDeckAndTooFewGamesFail() {
        var elo = centred();
        elo.remove(CHARACTERS.getLast().id());

        var check = CalibrationCheck.of(calibration(elo, 20), CHARACTERS, List.of("deck", "other"));

        assertFalse(check.passed());
        assertEquals(List.of(CHARACTERS.getLast().id()), check.unmeasured());
        assertEquals(List.of("other"), check.decks());
        assertTrue(check.lines().contains("games per pair: 20, fewer than 40"), String.join("\n", check.lines()));
    }
}
