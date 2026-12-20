package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Byes in a multiplayer Cup's Bracket (game-flow 7.5, ADR 0202): a knockout's empty slots and the rest of a
/// league of an odd field.
class ByesTest {

    /// `count` people, then `byes` byes.
    private static List<Entrant> field(int count, int byes) {
        var seeded = new ArrayList<Entrant>();
        for (int place = 0; place < count; place++) {
            seeded.add(new Entrant.Person(place));
        }
        for (int i = 0; i < byes; i++) {
            seeded.add(Entrant.BYE);
        }
        return seeded;
    }

    private static Bracket playAll(Bracket bracket) {
        int series = 0;
        while (!bracket.over()) {
            for (var fixture : bracket.pending()) {
                assertFalse(fixture.bye(), "a bye is never a Series");
                bracket = bracket.record(fixture, new SeriesOutcome(Side.A, 1, 0, 100, 0));
                series++;
            }
            assertTrue(series < 100);
        }
        return bracket;
    }

    @Test
    void theTopSeedsOfAKnockoutGoThroughTheirByes() {
        // given: five people in a knockout of eight
        var seeded = field(5, 3);
        var knockout = Bracket.of(BracketKind.KNOCKOUT, seeded);
        // then: one Series in the first round, the fourth and fifth seeds; the others met the byes
        assertEquals(List.of(new Fixture(0, 1, seeded.get(3), seeded.get(4))), knockout.pending());
        assertEquals(3, knockout.fixtures().stream().filter(Fixture::bye).count());
        // when: it is played, the quarter-finals are done
        knockout = knockout.record(knockout.pending().getFirst(), new SeriesOutcome(Side.B, 0, 1, 0, 100));
        var semis = knockout.pending();
        assertEquals(2, semis.size());
        assertEquals(new Fixture(1, 0, seeded.get(0), seeded.get(4)), semis.getFirst(),
                "the top seed meets the winner");
        // and the rest played: four Series for five people, the bye in no standing
        knockout = playAll(knockout);
        assertEquals(4, knockout.played().size());
        assertEquals(5, knockout.standings().size());
        assertEquals(Placing.WINNER, knockout.placing(seeded.get(0)));
    }

    @Test
    void aKnockoutTakesAtMostHalfItsSlotsAsByesAndThemLast() {
        assertThrows(IllegalArgumentException.class, () -> Bracket.of(BracketKind.KNOCKOUT, field(3, 5)));
        var early = new ArrayList<>(field(3, 1));
        early.add(0, early.removeLast());
        assertThrows(IllegalArgumentException.class, () -> Bracket.of(BracketKind.KNOCKOUT, early));
        assertTrue(playAll(Bracket.of(BracketKind.KNOCKOUT, field(2, 2))).over(), "two people and two byes: a final");
    }

    @Test
    void aLeagueOfAnOddFieldRestsWhoeverMeetsTheBye() {
        // given: five people and the bye
        var seeded = field(5, 1);
        var league = (League) Bracket.of(BracketKind.LEAGUE, seeded);
        // then: five rounds of two Series, each person resting once
        var resting = new HashSet<Entrant>();
        for (var fixture : league.fixtures()) {
            if (fixture.bye()) {
                assertTrue(resting.add(fixture.a()), "each rests once");
            }
        }
        assertEquals(Set.copyOf(seeded.subList(0, 5)), resting);
        assertEquals(2, league.pending().size());
        // when: every Series is played, ten of them
        var done = (League) playAll(league);
        assertEquals(10, done.played().size());
        assertEquals(5, done.table().size(), "the bye has no row");
        assertEquals(seeded.getFirst(), done.standings().getFirst());
        assertThrows(IllegalArgumentException.class, () -> Bracket.of(BracketKind.LEAGUE,
                List.of(Entrant.BYE, new Entrant.Person(0), new Entrant.Person(1), new Entrant.Person(2))));
    }

    @Test
    void aLeagueOfThreePlaysThreeSeriesInThreeRounds() {
        var league = playAll(Bracket.of(BracketKind.LEAGUE, field(3, 1)));
        assertEquals(List.of(0, 1, 2), league.played().stream().map(played -> played.fixture().round()).toList());
    }
}
