package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.app.match.view.SideBoard;
import io.github.digitalsmile.tavern.app.match.view.Tally;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.sign.Side;
import io.github.digitalsmile.tavern.render.sign.SideSigns;
import io.github.digitalsmile.tavern.render.sign.TableSigns;

import java.util.EnumMap;

/// What the scene's signs show (ADR 0056), from what the table shows now: the totals and row totals
/// summed from the cards' views ([Tally]), the crowns, the coin and the piles from the [Scoreboard],
/// and the coin turning and the crowns lighting up from the [Moment]. The viewer's seat is the near
/// side.
public final class SignModel {

    private SignModel() {
    }

    public static TableSigns of(Scoreboard board, Tally tally, Moment moment) {
        var piles = new EnumMap<Pile, Integer>(Pile.class);
        for (var pile : Pile.values()) {
            var side = board.side(pile.isPlayers() ? TableSide.PLAYER : TableSide.OPPONENT);
            piles.put(pile, pile.isDeck() ? side.deck().count() : side.graveyard().count());
        }
        return new TableSigns(side(board.player(), tally.total(TableSide.PLAYER), moment, TableSide.PLAYER),
                side(board.opponent(), tally.total(TableSide.OPPONENT), moment, TableSide.OPPONENT),
                board.turn().map(SignModel::side), moment.coin(), tally.rows(), piles);
    }

    /// The scene's side of `seat`: the viewer's is the near one.
    public static Side side(TableSide seat) {
        return seat == TableSide.PLAYER ? Side.NEAR : Side.FAR;
    }

    private static SideSigns side(SideBoard side, int total, Moment moment, TableSide seat) {
        return new SideSigns(total, side.roundWins(), moment.ignite(seat), moment.compare(seat));
    }
}
