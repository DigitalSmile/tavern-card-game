package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.app.random.RandomGameStart;
import io.github.digitalsmile.tavern.app.tournament.TournamentMatch;
import io.github.digitalsmile.tavern.app.tournament.WatchedMatch;

import java.util.Objects;
import java.util.OptionalLong;

/// The kind of match the menus start ([MatchStart]), and what each kind brings: who books it, and where
/// its seed and opponent come from.
public sealed interface MatchKind {

    /// Free play's match (ADR 0078, ADR 0099), which books nothing; "again" plays another.
    ///
    /// @param opponent the AI or the Character free play chose
    /// @param seed     the first match's seed free play chose; a new one otherwise, and for every later match
    record Free(Opponent opponent, OptionalLong seed) implements MatchKind {
        public Free {
            Objects.requireNonNull(opponent, "opponent");
            Objects.requireNonNull(seed, "seed");
        }
    }

    /// A Random game (ADR 0101, ADR 0182): its matches are booked into the Record, the one being played can
    /// be kept, and "again" plays the next roll's.
    ///
    /// @param start the roll, the filters, the Mode and the saved match it goes on from
    record Random(RandomGameStart start) implements MatchKind {
        public Random {
            Objects.requireNonNull(start, "start");
        }
    }

    /// The player's Tournament Match (ADR 0169), which its Run books and keeps; there is no "again".
    ///
    /// @param match the plan and the Run's session
    record Tournament(TournamentMatch match) implements MatchKind {
        public Tournament {
            Objects.requireNonNull(match, "match");
        }
    }

    /// A Characters' Match played back (ADR 0179), which books nothing; there is no "again".
    ///
    /// @param watched the replay and who sat where
    record Watch(WatchedMatch watched) implements MatchKind {
        public Watch {
            Objects.requireNonNull(watched, "watched");
        }
    }
}
