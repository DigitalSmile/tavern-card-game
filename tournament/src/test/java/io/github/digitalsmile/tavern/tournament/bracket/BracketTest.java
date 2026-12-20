package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Knockouts and leagues (game-flow 7.3, ADR 0167).
class BracketTest {

    /// Eight entrants in seed order: seven Characters and the player.
    private static final List<Entrant> EIGHT = List.of(seat("velerad"), seat("josta"), seat("cedric"), seat("salma"),
            seat("zyvik"), seat("vaska"), seat("dodger"), Entrant.PLAYER);

    private static Entrant seat(String id) {
        return new Entrant.Seated(Roster.standard().find(id).orElseThrow());
    }

    /// The higher seed wins.
    private static SeriesOutcome higher() {
        return new SeriesOutcome(Side.A, 1, 0, 150, 0);
    }

    private static Bracket playAll(Bracket bracket, Side winner) {
        while (!bracket.over()) {
            for (var fixture : bracket.pending()) {
                bracket = bracket.record(fixture, new SeriesOutcome(winner, winner == Side.A ? 1 : 0,
                        winner == Side.B ? 1 : 0, 100, 50));
            }
        }
        return bracket;
    }

    @Test
    void aStandardBracketKeepsTheTopSeedsApartUntilTheFinal() {
        assertEquals(List.of(1, 2), Knockout.order(2));
        assertEquals(List.of(1, 4, 2, 3), Knockout.order(4));
        assertEquals(List.of(1, 8, 4, 5, 2, 7, 3, 6), Knockout.order(8));
        assertEquals(16, new HashSet<>(Knockout.order(16)).size());
    }

    @Test
    void aKnockoutSchedulesARoundOnceTheOneBeforeIsPlayed() {
        // given: eight entrants
        var knockout = Bracket.of(BracketKind.KNOCKOUT, EIGHT);
        // then: four Series, the top seed against the player, each with the higher seed as A
        var first = knockout.pending();
        assertEquals(4, first.size());
        assertEquals(new Fixture(0, 0, EIGHT.get(0), Entrant.PLAYER), first.getFirst());
        assertEquals(Optional.of(first.getFirst()), knockout.pendingFor(Entrant.PLAYER));
        // when: three are played, the round waits on the fourth
        for (var fixture : first.subList(1, 4)) {
            knockout = knockout.record(fixture, higher());
        }
        assertEquals(List.of(first.getFirst()), knockout.pending());
        var waiting = knockout;
        assertThrows(IllegalArgumentException.class, () -> waiting.record(first.get(1), higher()), "played already");
        // and the player beats the top seed: the semi-finals pair the winners of neighbouring Series
        knockout = knockout.record(first.getFirst(), new SeriesOutcome(Side.B, 0, 1, 0, 120));
        var semis = knockout.pending();
        assertEquals(2, semis.size());
        assertEquals(new Fixture(1, 0, EIGHT.get(3), Entrant.PLAYER), semis.getFirst(), "salma (4) against the player");
    }

    @Test
    void aKnockoutsStandingsAndPlacingsFollowWhereEachLost() {
        var knockout = playAll(Bracket.of(BracketKind.KNOCKOUT, EIGHT), Side.A);
        assertTrue(knockout.over());
        assertEquals(EIGHT.get(0), knockout.standings().getFirst());
        assertEquals(Placing.WINNER, knockout.placing(EIGHT.get(0)));
        assertEquals(Placing.FINALIST, knockout.placing(EIGHT.get(1)));
        assertEquals(Placing.SEMIFINALIST, knockout.placing(EIGHT.get(2)));
        assertEquals(Placing.SEMIFINALIST, knockout.placing(EIGHT.get(3)));
        assertEquals(Placing.NONE, knockout.placing(Entrant.PLAYER));
        assertEquals(EIGHT, knockout.standings(), "the higher seed winning every Series: the seeds in order");
        assertEquals(7, knockout.played().size());
    }

    @Test
    void aLeaguePlaysEveryPairOnceRoundByRound() {
        var four = EIGHT.subList(4, 8);
        var league = Bracket.of(BracketKind.LEAGUE, four);
        assertEquals(6, league.fixtures().size());
        var pairs = new HashSet<Set<Entrant>>();
        for (var fixture : league.fixtures()) {
            assertTrue(pairs.add(Set.of(fixture.a(), fixture.b())), "each pair once");
            assertTrue(league.seed(fixture.a()) < league.seed(fixture.b()), "A the higher seed");
        }
        assertEquals(2, league.pending().size(), "a round at a time");
        assertEquals(0, league.pending().getFirst().round());
        league = playAll(league, Side.B);
        assertTrue(league.over());
        assertEquals(Placing.WINNER, league.placing(Entrant.PLAYER), "the lowest seed wins every Series");
        assertEquals(Placing.SEMIFINALIST, league.placing(four.get(1)));
    }

    @Test
    void aLeaguesTableOrdersBySeriesThenMatchesThenScoreThenSeed() {
        var four = EIGHT.subList(0, 4);
        var league = (League) Bracket.of(BracketKind.LEAGUE, four);
        // round 0: velerad beats salma 1–0; josta beats cedric 1–0 with more points
        for (var fixture : league.pending()) {
            league = league.record(fixture, fixture.a().equals(four.get(0)) ? new SeriesOutcome(Side.A, 1, 0, 100, 0)
                    : new SeriesOutcome(Side.A, 1, 0, 300, 0));
        }
        var table = league.table();
        assertEquals(List.of(four.get(1), four.get(0), four.get(2), four.get(3)),
                table.stream().map(League.Row::entrant).toList(), "equal Series and Matches: the Score decides");
        assertEquals(new League.Row(four.get(1), 1, 1, 300), table.getFirst());
        assertFalse(league.over());
    }
}
