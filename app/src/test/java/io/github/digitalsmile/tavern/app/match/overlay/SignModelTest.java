package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.match.view.PileView;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.app.match.view.SideBoard;
import io.github.digitalsmile.tavern.app.match.view.Tally;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.sign.Side;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The scene's signs say what the table shows: the cards' totals, the scoreboard's crowns, coin and
/// piles, and the announcements' clips, the viewer near.
class SignModelTest {

    private static final Tally TALLY = new Tally(
            Map.of(Lane.OPPONENT_RANGED, 4, Lane.OPPONENT_MELEE, 9, Lane.PLAYER_MELEE, 14, Lane.PLAYER_RANGED, 6),
            Map.of(Lane.PLAYER_HAND, 7, Lane.OPPONENT_HAND, 8));
    private static final Scoreboard BOARD = new Scoreboard(2, Optional.of(TableSide.OPPONENT),
            new SideBoard(1, false, new PileView(12, PileView.EMPTY.top()), new PileView(5, PileView.EMPTY.top())),
            new SideBoard(0, true, new PileView(10, PileView.EMPTY.top()), new PileView(0, PileView.EMPTY.top())));

    @Test
    void theViewerIsNearAndEveryNumberComesFromTheTable() {
        var moment = new Moment(Optional.empty(), Map.of(), 0.25, Map.of(TableSide.PLAYER, 0.5));
        var signs = SignModel.of(BOARD, TALLY, moment);
        assertEquals(20, signs.near().total());
        assertEquals(13, signs.far().total());
        assertTrue(signs.leading(Side.NEAR));
        assertEquals(1, signs.near().crowns());
        assertEquals(0, signs.far().crowns());
        assertEquals(0.5, signs.near().ignite(), 1e-9, "the player's crown lighting up");
        assertEquals(1, signs.far().ignite(), 1e-9);
        assertEquals(Optional.of(Side.FAR), signs.turn());
        assertEquals(0.25, signs.turning(), 1e-9);
        assertEquals(14, signs.row(Lane.PLAYER_MELEE));
        assertEquals(4, signs.row(Lane.OPPONENT_RANGED));
        assertEquals(12, signs.pile(Pile.PLAYER_DECK));
        assertEquals(5, signs.pile(Pile.PLAYER_GRAVEYARD));
        assertEquals(10, signs.pile(Pile.OPPONENT_DECK));
        assertEquals(0, signs.pile(Pile.OPPONENT_GRAVEYARD));
    }

    @Test
    void beforeTheTossTheCoinShowsNoSide() {
        var signs = SignModel.of(Scoreboard.EMPTY, TALLY, Moment.QUIET);
        assertTrue(signs.turn().isEmpty());
        assertEquals(1, signs.turning(), 1e-9);
    }
}
