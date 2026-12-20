package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.weather.Weather;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A moment of a [Timeline] the board announces (ADR 0046): a banner, a plaque stamped, a crown
/// lit, a row's weather coming, going or striking (ADR 0069). It fires at its keyframe; the [Keyframe#board()] from then on shows its outcome.
public sealed interface Cue {

    /// The coin was tossed: `first` begins (design system 7, "Match start").
    record Coin(TableSide first) implements Cue {
        public Coin {
            Objects.requireNonNull(first, "first");
        }
    }

    /// `seat`'s turn begins: the coin turns, the turn banner shows.
    record Turn(TableSide seat) implements Cue {
        public Turn {
            Objects.requireNonNull(seat, "seat");
        }
    }

    /// `seat` passed: its plaque is stamped.
    record Pass(TableSide seat) implements Cue {
        public Pass {
            Objects.requireNonNull(seat, "seat");
        }
    }

    /// The round's totals are compared (ADR 0059; design system 7, "Round end: score compare, 600
    /// ms"): the winner's medallion swells and glows.
    ///
    /// @param winner empty for a draw
    record ScoreCompare(Optional<TableSide> winner) implements Cue {
        public ScoreCompare {
            Objects.requireNonNull(winner, "winner");
        }
    }

    /// Round `round` was scored: the result banner. The crowns light at [Crowns], after it.
    ///
    /// @param winner empty for a draw
    /// @param playerWins   the viewer's rounds won after it
    /// @param opponentWins the other side's rounds won after it
    record RoundOver(int round, int playerScore, int opponentScore, Optional<TableSide> winner, int playerWins,
                     int opponentWins) implements Cue {
        public RoundOver {
            Objects.requireNonNull(winner, "winner");
        }
    }

    /// The round's crowns light (ADR 0059; design system 7, "crown ignites, 700 ms"): the sides in
    /// `lit` won a round, and the board's rounds won become these.
    ///
    /// @param lit the sides whose wins went up: the winner, both for a draw that counts for both,
    ///            none for one that counts for neither
    record Crowns(List<TableSide> lit, int playerWins, int opponentWins) implements Cue {
        public Crowns {
            lit = List.copyOf(lit);
        }
    }

    /// Round `round` begins: its banner; the plaques come off.
    record RoundStart(int round) implements Cue {
    }

    /// A row's weather comes (`weather` present) or goes (ADR 0069): the board's [Scoreboard#weather]
    /// changes from then on.
    record Sky(Lane lane, Optional<Weather> weather) implements Cue {
        public Sky {
            Objects.requireNonNull(lane, "lane");
            Objects.requireNonNull(weather, "weather");
        }
    }

    /// A row's weather acts (ADR 0069; design system 6.4): a burst over the row and a flash of its
    /// light; a Dragon's Dream ignites as it runs out.
    record Strike(Lane lane, Weather weather) implements Cue {
        public Strike {
            Objects.requireNonNull(lane, "lane");
            Objects.requireNonNull(weather, "weather");
        }
    }
}
