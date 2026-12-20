package io.github.digitalsmile.tavern.net.protocol;

import io.github.digitalsmile.tavern.host.match.Verdict;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.lobby.LobbyView;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem;
import io.github.digitalsmile.tavern.net.lobby.run.HoldingView;
import io.github.digitalsmile.tavern.net.lobby.series.MatchScore;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesView;

import java.time.Duration;
import java.util.List;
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

    /// The lobby as it stands now (ADR 0199): sent on every change.
    record Lobby(LobbyView view) implements ServerMessage {

        public Lobby {
            Objects.requireNonNull(view, "view");
        }
    }

    /// The host's Deck validator's answer to the client's Lineup or repair: no problem, or why it is refused.
    record LineupChecked(List<LineupProblem> problems) implements ServerMessage {

        public LineupChecked {
            problems = List.copyOf(problems);
        }
    }

    /// The Series as it stands now (ADR 0200): sent on every change.
    record SeriesState(SeriesView view) implements ServerMessage {

        public SeriesState {
            Objects.requireNonNull(view, "view");
        }
    }

    /// The multiplayer Cup as it stands now (ADR 0202): sent on every change.
    record CupState(CupView view) implements ServerMessage {

        public CupState {
            Objects.requireNonNull(view, "view");
        }
    }

    /// What the client holds in a `run` now (ADR 0231): sent to them alone when the Cup starts and on every change.
    record HoldingState(HoldingView view) implements ServerMessage {

        public HoldingState {
            Objects.requireNonNull(view, "view");
        }
    }

    /// What the client's last Match earned them.
    record Scored(MatchScore score) implements ServerMessage {

        public Scored {
            Objects.requireNonNull(score, "score");
        }
    }

    /// The Cup is paused and saved (ADR 0232), kept as `game` when its host keeps games; the lobby closes after it.
    record Paused(Optional<String> game) implements ServerMessage {

        public Paused {
            Objects.requireNonNull(game, "game");
        }
    }

    /// A dedicated host's answer to [ClientMessage.HostGame] and [ClientMessage.CloseGame]: the game's
    /// lobby listens on `port`, with the code to share; or it was closed, `open` false.
    record Hosted(int port, Optional<String> code, boolean open) implements ServerMessage {

        public Hosted {
            Objects.requireNonNull(code, "code");
        }
    }
}
