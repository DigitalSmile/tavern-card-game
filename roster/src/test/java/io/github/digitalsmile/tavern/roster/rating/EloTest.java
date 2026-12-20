package io.github.digitalsmile.tavern.roster.rating;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EloTest {

    @Test
    void fourHundredPointsAreTenTimesTheOdds() {
        assertEquals(0.5, Elo.expected(1500, 1500));
        assertEquals(0.9090909090909091, Elo.expected(1900, 1500));
        assertEquals(0.09090909090909091, Elo.expected(1500, 1900));
        assertEquals(0.2061236650745783, Elo.expected(1000.25, 1234.5));
    }

    @Test
    void aDifferenceIsTheInverseOfTheExpectedScore() {
        assertEquals(0, Elo.difference(0.5));
        assertEquals(190.84850188786498, Elo.difference(0.75));
        assertEquals(381.69700377572997, Elo.difference(0.9));
        assertEquals(0.9, Elo.expected(Elo.difference(0.9), 0), 1e-12);
    }

    @Test
    void pointsGetAWinAndALossAddedSoTheyStayFinite() {
        assertEquals(0.5, Elo.smoothed(0, 0));
        assertEquals(1 / 12.0, Elo.smoothed(0, 10));
        assertEquals(154.14035254560685, Elo.ofPoints(7.5, 10));
        assertEquals(0, Elo.ofPoints(5, 10));
        assertEquals(-Elo.ofPoints(10, 10), Elo.ofPoints(0, 10), 1e-12);
    }
}
