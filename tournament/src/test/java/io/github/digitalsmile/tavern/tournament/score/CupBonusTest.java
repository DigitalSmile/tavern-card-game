package io.github.digitalsmile.tavern.tournament.score;

import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Game-flow 4.1's Cup bonus (ADR 0167).
class CupBonusTest {

    @Test
    void theBonusIsThePlacingsPointsTimesTheFieldsMeanTier() {
        var roster = Roster.standard();
        var field = List.of(roster.find("dodger").orElseThrow(), roster.find("zyvik").orElseThrow());
        assertEquals(1.25, CupBonus.meanTier(field), 1e-9, "T1 1.0 and T2 1.5");
        assertEquals(625, CupBonus.points(Placing.WINNER, 1.25));
        assertEquals(250, CupBonus.points(Placing.FINALIST, 1.25));
        assertEquals(125, CupBonus.points(Placing.SEMIFINALIST, 1.25));
        assertEquals(0, CupBonus.points(Placing.NONE, 1.25));
        assertThrows(IllegalArgumentException.class, () -> CupBonus.meanTier(List.of()));
    }
}
