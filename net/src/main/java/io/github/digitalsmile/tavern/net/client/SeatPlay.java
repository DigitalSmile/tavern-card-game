package io.github.digitalsmile.tavern.net.client;

import io.github.digitalsmile.tavern.host.match.Verdict;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Concede;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Answered;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Expired;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Released;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Welcome;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.replay.ReplayFormat;
import io.github.digitalsmile.tavern.rules.replay.ReplayFormatException;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/// The match half of a client (ADR 0197, ADR 0198, ADR 0200): it hands a host's Views and prompts to a
/// [PlayerOccupant], as a Match Host in-process would, sends the occupant's answers, and keeps the
/// open prompt, its deadline and the Intents waiting for their verdict. A [MatchClient] plays one
/// match with it, a lobby's client every Match of a Series.
public final class SeatPlay {

    private final PlayerOccupant player;
    private final Consumer<ClientMessage> send;
    private final Events events;
    private final Queue<CompletableFuture<Verdict>> pending = new ConcurrentLinkedQueue<>();
    private volatile Optional<Prompt> prompt = Optional.empty();
    private volatile Optional<Instant> deadline = Optional.empty();

    /// @param send   how a message reaches the host
    /// @param events what else the match tells
    public SeatPlay(PlayerOccupant player, Consumer<ClientMessage> send, Events events) {
        this.player = Objects.requireNonNull(player, "player");
        this.send = Objects.requireNonNull(send, "send");
        this.events = Objects.requireNonNull(events, "events");
    }

    /// The prompt the Seat has not answered yet.
    public Optional<Prompt> prompt() {
        return prompt;
    }

    /// When the open prompt's time runs out, by this machine's clock; empty without a timer or a prompt.
    public Optional<Instant> deadline() {
        return deadline;
    }

    /// Sends `action` as the answer to the open prompt; completes with the host's verdict.
    ///
    /// @throws IllegalStateException if the Seat has no open prompt
    public CompletableFuture<Verdict> submit(Action action) {
        var open = prompt.orElseThrow(() -> new IllegalStateException("the Seat is not asked to act"));
        return send(open, action);
    }

    /// Gives the match up.
    public void concede() {
        send.accept(new Concede());
    }

    /// Takes the match's messages; false for any other.
    public boolean heard(ServerMessage message) {
        switch (message) {
            case Welcome(var viewer) -> events.welcomed(viewer);
            case Shown(var view) -> player.see(view);
            case Asked(var asked, var timeLeft) -> {
                deadline = timeLeft.map(Instant.now()::plus);
                prompt = Optional.of(asked);
                player.act(asked).ifPresent(action -> send(asked, action));
            }
            case Expired(int sequence) -> {
                if (prompt.map(open -> open.sequence() == sequence).orElse(false)) {
                    closePrompt();
                }
            }
            case Answered(var verdict) -> {
                if (verdict instanceof Verdict.Applied) {
                    closePrompt();
                }
                var waiting = pending.poll();
                if (waiting != null) {
                    waiting.complete(verdict);
                }
            }
            case Released(var text) -> {
                closePrompt();
                try {
                    events.released(ReplayFormat.parse(text));
                } catch (ReplayFormatException e) {
                    events.broken(e);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /// The connection closed: every Intent waiting fails with `cause`.
    public void closed(Throwable cause) {
        closePrompt();
        for (var waiting = pending.poll(); waiting != null; waiting = pending.poll()) {
            waiting.completeExceptionally(cause);
        }
    }

    private CompletableFuture<Verdict> send(Prompt open, Action action) {
        var verdict = new CompletableFuture<Verdict>();
        pending.add(verdict);
        send.accept(new Act(open.sequence(), action));
        return verdict;
    }

    private void closePrompt() {
        prompt = Optional.empty();
        deadline = Optional.empty();
    }

    /// What else a match tells its client.
    public interface Events {

        /// The host seated the client as `viewer`: a player, or a spectator.
        void welcomed(Viewer viewer);

        /// The match is over: its replay.
        void released(Replay replay);

        /// The host sent a replay that cannot be read.
        void broken(Exception e);
    }
}
