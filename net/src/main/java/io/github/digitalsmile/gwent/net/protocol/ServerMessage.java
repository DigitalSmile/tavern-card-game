package io.github.digitalsmile.gwent.net.protocol;

import io.github.digitalsmile.gwent.host.match.Verdict;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.host.view.Viewer;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/// What a host sends a client (game-flow 7.5, ADR 0197).
public sealed interface ServerMessage {

    /// The host took the client in as `viewer`: a Seat's player, or a spectator.
    record Welcome(Viewer viewer) implements ServerMessage {

        public Welcome {
            Objects.requireNonNull(viewer, "viewer");
        }
    }

    /// The host did not take the client in; the connection closes after it.
    record Refused(String reason) implements ServerMessage {

        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }

    /// The client's View of one step. The first a client gets may be of any step: its snapshot is
    /// the whole table as the client may know it.
    record Shown(View view) implements ServerMessage {

        public Shown {
            Objects.requireNonNull(view, "view");
        }
    }

    /// The client's Seat is to act, within `timeLeft` when a timer runs (ADR 0198).
    record Asked(Prompt prompt, Optional<Duration> timeLeft) implements ServerMessage {

        public Asked {
            Objects.requireNonNull(prompt, "prompt");
            Objects.requireNonNull(timeLeft, "timeLeft");
        }
    }

    /// The time of the prompt after View `sequence` ran out: the host played for the Seat, and the
    /// Views that follow show what (ADR 0198).
    record Expired(int sequence) implements ServerMessage {
    }

    /// The host's answer to the client's oldest unanswered [ClientMessage.Act].
    record Answered(Verdict verdict) implements ServerMessage {

        public Answered {
            Objects.requireNonNull(verdict, "verdict");
        }
    }

    /// The match is over: its replay in `ReplayFormat`'s text, released to both players (game-flow
    /// 7.5). A spectator gets none.
    record Released(String replay) implements ServerMessage {

        public Released {
            Objects.requireNonNull(replay, "replay");
        }
    }
}
