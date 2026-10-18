package io.github.digitalsmile.gwent.roster.calibration;

import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalibrationTest {

    private static final String FILE = """
            {"characters": {"zyvik": {"elo": 1180, "score": 0.512, "rung": 7}},
             "decks": {"nr-siege": 1620},
             "cards": {"nr-siege": {"122301": 12.5, "122302": -3.0}},
             "matches": 40, "deck-matches": 60, "seed": 1, "shift": 1350}
            """;

    @Test
    void aCalibrationReadsAsWritten() {
        var calibration = Calibration.read(JsonReader.parse(FILE));
        assertEquals(OptionalInt.of(1180), calibration.elo("zyvik"));
        assertEquals(OptionalInt.empty(), calibration.elo("nobody"));
        assertEquals(OptionalInt.of(1620), calibration.deck("nr-siege"));
        assertEquals(Map.of(122301, 12.5, 122302, -3.0), calibration.cards("nr-siege"));
        assertEquals(Map.of(), calibration.cards("ng-starter"));
        assertEquals(40, calibration.matches());
        assertEquals(60, calibration.deckMatches());
    }

    @Test
    void aMatchCountsAgainstTheCalibratedEloElseTheTiersMiddle() {
        var calibration = Calibration.read(JsonReader.parse(FILE));
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(1180, calibration.eloOf(zyvik), "measured");
        var velerad = Roster.standard().find("velerad").orElseThrow();
        assertEquals(StrengthTier.T4.placeholderElo(), calibration.eloOf(velerad), "not measured: T4's middle");
        assertEquals(1314, Calibration.standard().eloOf(zyvik), "the game's calibration (2026-10-12)");
    }

    @Test
    void aBrokenCalibrationIsRefused() {
        for (var broken : List.of(FILE.replace("\"elo\": 1180", "\"elo\": \"high\""),
                FILE.replace("\"matches\": 40, ", ""), FILE.replace("\"122301\"", "\"ballista\""))) {
            assertThrows(JsonException.class, () -> Calibration.read(JsonReader.parse(broken)), broken);
        }
    }
}
