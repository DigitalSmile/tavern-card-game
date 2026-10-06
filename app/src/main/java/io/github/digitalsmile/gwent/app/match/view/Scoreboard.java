package io.github.digitalsmile.gwent.app.match.view;

import java.util.Objects;
import java.util.Optional;

/// What the board shows besides the cards (ADR 0046): the round, whose turn the coin shows, and per
/// seat the crowns, the pass plaque and the piles. The scores are the cards' own: see [Tally].
///
/// @param round  the round being played, 0 before the first
/// @param turn   whose turn it is; empty before the coin is tossed and once the match is over
/// @param player the viewer's side
/// @param opponent the other side
public record Scoreboard(int round, Optional<Seat> turn, SideBoard player, SideBoard opponent) {

    /// Before anything is dealt.
    public static final Scoreboard EMPTY = new Scoreboard(0, Optional.empty(), SideBoard.EMPTY, SideBoard.EMPTY);

    public Scoreboard {
        Objects.requireNonNull(turn, "turn");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(opponent, "opponent");
    }

    public SideBoard side(Seat seat) {
        return seat == Seat.PLAYER ? player : opponent;
    }

    /// The same board with `seat`'s side replaced.
    public Scoreboard with(Seat seat, SideBoard value) {
        return seat == Seat.PLAYER ? new Scoreboard(round, turn, value, opponent) : new Scoreboard(round, turn, player, value);
    }

    public Scoreboard withRound(int value) {
        return new Scoreboard(value, turn, player, opponent);
    }

    public Scoreboard withTurn(Optional<Seat> value) {
        return new Scoreboard(round, value, player, opponent);
    }
}
