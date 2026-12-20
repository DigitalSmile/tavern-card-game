package io.github.digitalsmile.tavern.tournament.series;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Bo1, Bo3 and Bo5 Conquest with Lineups and Bans to match (game-flow 7.3, ADR 0166).
class SeriesFormatTest {

    @Test
    void thePresetsWinOnceWithEveryDeckTheBansLeave() {
        assertEquals(1, SeriesFormat.BO1.wins());
        assertEquals(2, SeriesFormat.BO3.wins());
        assertEquals(3, SeriesFormat.BO5.wins());
        assertEquals(SeriesFormat.BO5.lineup() - SeriesFormat.BO5.bans(), SeriesFormat.BO5.wins());
        assertEquals(10, SeriesFormat.BO5.maxMatches());
    }

    @Test
    void aCustomSeriesMayTradeDecksForBans() {
        assertEquals(2, new SeriesFormat(3, 3, 1).wins(), "three decks, one banned");
        assertEquals(3, new SeriesFormat(5, 5, 2).wins(), "a deck of every faction, two banned");
    }

    @Test
    void aFormatWhoseDecksDoNotMatchItsWinsIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new SeriesFormat(2, 1, 0), "no best of two");
        assertThrows(IllegalArgumentException.class, () -> new SeriesFormat(3, 3, 0), "a deck too many");
        assertThrows(IllegalArgumentException.class, () -> new SeriesFormat(5, 6, 3), "more decks than factions");
        assertThrows(IllegalArgumentException.class, () -> new SeriesFormat(1, 0, -1), "a negative Ban");
    }
}
