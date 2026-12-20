package io.github.digitalsmile.tavern.tournament.series;

import io.github.digitalsmile.tavern.profile.record.Result;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The Series rules every player of a Series keeps to: a Character's Bans and the Match's winner.
class SeriesRulesTest {

    private static PredefinedDeck deck(String id) {
        return DeckPool.standard().find(id).orElseThrow();
    }

    private static final Lineup A = new Lineup(List.of(deck("nr-siege"), deck("ng-knights"), deck("sk-alchemy"),
            deck("st-elves")));
    private static final Lineup B = new Lineup(List.of(deck("mo-carapace"), deck("st-dwarves"), deck("ng-control"),
            deck("nr-shields")));

    @Test
    void aSideMakesEveryBanItHasLeftFromWhatTheOtherHasLeft() {
        // given: a best of five, one Ban each; A bans B's last deck still standing
        var series = Series.of(SeriesFormat.BO5, A, B);
        var shown = new ArrayList<Lineup>();
        // when
        var banned = SeriesRules.bans(series, Side.A, left -> {
            shown.add(left);
            return left.decks().getLast();
        });
        // then: A's Ban is made, from B's Lineup, and B's is still to make
        assertEquals(List.of(B), shown);
        assertEquals(List.of("nr-shields"), banned.banned(Side.B));
        assertFalse(banned.bansLeft(Side.A));
        assertEquals(1, SeriesFormat.BO5.bans());
        assertEquals(List.of(), banned.banned(Side.A));
        // and a side with no Ban left bans nothing
        assertEquals(banned, SeriesRules.bans(banned, Side.A, _ -> deck("nr-siege")));
    }

    @Test
    void theOrderTheSidesBanInChangesNothing() {
        var series = Series.of(SeriesFormat.BO5, A, B);
        var aFirst = SeriesRules.bans(SeriesRules.bans(series, Side.A, left -> left.decks().getFirst()), Side.B,
                left -> left.decks().get(1));
        var bFirst = SeriesRules.bans(SeriesRules.bans(series, Side.B, left -> left.decks().get(1)), Side.A,
                left -> left.decks().getFirst());
        assertEquals(aFirst.banned(Side.A), bFirst.banned(Side.A));
        assertEquals(aFirst.banned(Side.B), bFirst.banned(Side.B));
        assertEquals(List.of("ng-knights"), aFirst.banned(Side.A));
        assertEquals(List.of("mo-carapace"), aFirst.banned(Side.B));
    }

    @Test
    void theWinnerFollowsFromOneSidesResult() {
        assertEquals(Optional.of(Side.B), SeriesRules.winner(Result.WIN_2_1, Side.B));
        assertEquals(Optional.of(Side.A), SeriesRules.winner(Result.WIN_2_0, Side.A));
        assertEquals(Optional.of(Side.A), SeriesRules.winner(Result.LOSS_0_2, Side.B));
        assertEquals(Optional.of(Side.B), SeriesRules.winner(Result.LOSS_1_2, Side.A));
        assertEquals(Optional.empty(), SeriesRules.winner(Result.DRAW, Side.A));
    }

    @Test
    void theWinnerFollowsFromTheEnginesWinnerAndWhoSatFirst() {
        assertEquals(Optional.of(Side.A), SeriesRules.winner(0, Side.A));
        assertEquals(Optional.of(Side.B), SeriesRules.winner(1, Side.A));
        assertEquals(Optional.of(Side.B), SeriesRules.winner(0, Side.B));
        assertEquals(Optional.of(Side.A), SeriesRules.winner(1, Side.B));
        assertEquals(Optional.empty(), SeriesRules.winner(-1, Side.B), "a draw");
        assertThrows(IllegalArgumentException.class, () -> SeriesRules.winner(2, Side.A));
    }
}
