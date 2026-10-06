package io.github.digitalsmile.gwent.app.match.present;

import io.github.digitalsmile.gwent.app.match.view.Seat;

import java.util.Objects;
import java.util.Optional;

/// A moment of a [Timeline] the board announces (ADR 0046): a banner, a plaque stamped, a crown
/// lit. It fires at its keyframe; the [Keyframe#board()] from then on shows its outcome.
public sealed interface Cue {

    /// The coin was tossed: `first` begins (design system 7, "Match start").
    record Coin(Seat first) implements Cue {
        public Coin {
            Objects.requireNonNull(first, "first");
        }
    }

    /// `seat`'s turn begins: the coin turns, the turn banner shows.
    record Turn(Seat seat) implements Cue {
        public Turn {
            Objects.requireNonNull(seat, "seat");
        }
    }

    /// `seat` passed: its plaque is stamped.
    record Pass(Seat seat) implements Cue {
        public Pass {
            Objects.requireNonNull(seat, "seat");
        }
    }

    /// Round `round` was scored: the result banner, the winner's crown lit.
    ///
    /// @param winner empty for a draw
    /// @param playerWins   the viewer's rounds won after it
    /// @param opponentWins the other side's rounds won after it
    record RoundOver(int round, int playerScore, int opponentScore, Optional<Seat> winner, int playerWins,
                     int opponentWins) implements Cue {
        public RoundOver {
            Objects.requireNonNull(winner, "winner");
        }
    }

    /// Round `round` begins: its banner; the plaques come off.
    record RoundStart(int round) implements Cue {
    }
}
