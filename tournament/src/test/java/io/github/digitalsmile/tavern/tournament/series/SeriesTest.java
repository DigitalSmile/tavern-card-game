package io.github.digitalsmile.tavern.tournament.series;

import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Series in Conquest (game-flow glossary and 7.3, ADR 0166).
class SeriesTest {

    private static PredefinedDeck deck(String id) {
        return DeckPool.standard().find(id).orElseThrow();
    }

    private static final Lineup A2 = new Lineup(List.of(deck("nr-siege"), deck("ng-knights")));
    private static final Lineup B2 = new Lineup(List.of(deck("mo-swarm"), deck("sk-pirates")));

    private static SeriesMatch won(String a, String b, Side by) {
        return new SeriesMatch(a, b, Optional.of(by));
    }

    @Test
    void aBestOfOneEndsWithItsMatch() {
        var series = Series.of(SeriesFormat.BO1, Lineup.of(deck("nr-siege")), Lineup.of(deck("mo-swarm")));
        assertTrue(series.bansDone());
        var played = series.play(won("nr-siege", "mo-swarm", Side.B));
        assertEquals(Optional.of(Side.B), played.winner());
        assertThrows(IllegalStateException.class, () -> played.play(won("nr-siege", "mo-swarm", Side.A)));
    }

    @Test
    void aDeckThatWinsIsRetiredAndTheSeriesGoesToWhoWinsWithEveryDeck() {
        // given: a best of three, two decks each
        var series = Series.of(SeriesFormat.BO3, A2, B2);
        // when: A wins with Siege
        series = series.play(won("nr-siege", "mo-swarm", Side.A));
        // then: Siege is retired, B keeps both
        assertEquals(List.of(deck("ng-knights")), series.remaining(Side.A).decks());
        assertEquals(B2, series.remaining(Side.B));
        var retired = series;
        assertThrows(IllegalArgumentException.class, () -> retired.play(won("nr-siege", "sk-pirates", Side.B)),
                "a retired deck plays no more");
        // and B wins twice, with each of its decks
        series = series.play(won("ng-knights", "mo-swarm", Side.B));
        assertFalse(series.over());
        series = series.play(won("ng-knights", "sk-pirates", Side.B));
        assertEquals(Optional.of(Side.B), series.winner());
        assertEquals(2, series.wins(Side.B));
    }

    @Test
    void aDrawRetiresNothingAndIsPlayedAgain() {
        var series = Series.of(SeriesFormat.BO3, A2, B2).play(new SeriesMatch("nr-siege", "mo-swarm", Optional.empty()));
        assertEquals(A2, series.remaining(Side.A));
        assertEquals(B2, series.remaining(Side.B));
        assertFalse(series.over());
    }

    @Test
    void aSeriesWithoutAWinnerAtItsLimitGoesToMoreWinsElseToTheHigherSeed() {
        var draw = new SeriesMatch("nr-siege", "mo-swarm", Optional.empty());
        var series = Series.of(SeriesFormat.BO1, Lineup.of(deck("nr-siege")), Lineup.of(deck("mo-swarm")));
        series = series.play(draw);
        assertFalse(series.over());
        series = series.play(draw);
        assertEquals(Optional.of(Side.A), series.winner(), "two draws: the higher seed");
        var bo3 = Series.of(SeriesFormat.BO3, A2, B2).play(won("nr-siege", "mo-swarm", Side.B));
        for (int i = 0; i < 5; i++) {
            bo3 = bo3.play(new SeriesMatch("nr-siege", "sk-pirates", Optional.empty()));
        }
        assertEquals(Optional.of(Side.B), bo3.winner(), "six Matches, B the only one to win");
    }

    @Test
    void theBansComeFirstEachEntrantTakingADeckOfTheOthers() {
        var a = new Lineup(List.of(deck("nr-siege"), deck("ng-knights"), deck("st-elves"), deck("sk-fury")));
        var b = new Lineup(List.of(deck("mo-swarm"), deck("sk-pirates"), deck("ng-control"), deck("nr-orders")));
        var series = Series.of(SeriesFormat.BO5, a, b);
        assertTrue(series.bansLeft(Side.A));
        var waiting = series;
        assertThrows(IllegalStateException.class, () -> waiting.play(won("nr-siege", "mo-swarm", Side.A)));
        series = series.ban(Side.A, "ng-control").ban(Side.B, "st-elves");
        assertTrue(series.bansDone());
        assertEquals(3, series.remaining(Side.A).size());
        assertTrue(series.remaining(Side.B).find("ng-control").isEmpty());
        var banned = series;
        assertThrows(IllegalStateException.class, () -> banned.ban(Side.A, "mo-swarm"), "one Ban each");
        assertThrows(IllegalArgumentException.class, () -> banned.play(won("st-elves", "mo-swarm", Side.A)),
                "a banned deck does not play");
    }

    @Test
    void aLineupHoldsADeckPerFaction() {
        assertThrows(IllegalArgumentException.class,
                () -> new Lineup(List.of(deck("nr-siege"), deck("nr-orders"))));
        assertThrows(IllegalArgumentException.class, () -> new Lineup(List.of()));
        assertEquals(Faction.NILFGAARD, A2.without("nr-siege").decks().getFirst().faction());
        assertThrows(IllegalArgumentException.class, () -> Series.of(SeriesFormat.BO3, Lineup.of(deck("nr-siege")), B2),
                "a Lineup of the format's size");
    }
}
