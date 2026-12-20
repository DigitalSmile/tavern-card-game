package io.github.digitalsmile.tavern.net.lobby.client;

import io.github.digitalsmile.tavern.host.match.Verdict;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.net.client.Joining;
import io.github.digitalsmile.tavern.net.client.RefusedException;
import io.github.digitalsmile.tavern.net.client.SeatPlay;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.LobbyView;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem;
import io.github.digitalsmile.tavern.net.lobby.run.HoldingView;
import io.github.digitalsmile.tavern.net.lobby.series.MatchScore;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesView;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Again;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Ban;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Pause;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Pick;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.PutStake;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Rating;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Ready;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.RepairDeck;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Start;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.SubmitLineup;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Watch;
import io.github.digitalsmile.tavern.net.protocol.Protocol;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.HoldingState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Paused;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Scored;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.SeriesState;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/// A person's, or a spectator's, connection to a lobby (game-flow 7.5, ADR 0199, ADR 0200, ADR 0202). The
/// lobby's, the Series' and the Cup's changes, what a `run`'s person holds (ADR 0231), each Match's Score and
/// replay reach the [Listener]; the Matches
/// themselves are played by a [PlayerOccupant], as on a Match Host in-process ([SeatPlay]). A spectator's
/// occupant sees the public Views of the Cup's Series it [#watchSeries watches]. Everything arrives on the
/// connection's reading thread, in the host's order.
///
/// To come back after a lost connection, join again with the same identity: the person gets their
/// place, the Series as it stands, and their Seat in a Match under way with its latest View.
public final class LobbyClient implements AutoCloseable {

    private final Connection<ServerMessage, ClientMessage> connection;
    private final Listener listener;
    private final SeatPlay play;
    private final CompletableFuture<LobbyView> first = new CompletableFuture<>();
    private final CompletableFuture<Void> closed = new CompletableFuture<>();
    private final Queue<CompletableFuture<List<LineupProblem>>> checks = new ConcurrentLinkedQueue<>();
    private volatile Optional<SeriesView> series = Optional.empty();
    private volatile Optional<CupView> cup = Optional.empty();
    private volatile Optional<HoldingView> holding = Optional.empty();

    private LobbyClient(Joining joining, Optional<Integer> rating, Listener listener, PlayerOccupant player,
                        boolean watch) throws IOException {
        this.listener = Objects.requireNonNull(listener, "listener");
        var socket = joining.transport().connect(joining.address(), joining.timeout());
        connection = new Connection<>(socket, Protocol.codec(joining.catalog()), ServerMessage.class,
                ClientMessage.class, Protocol.SERVER_FRAME_LIMIT);
        play = new SeatPlay(player, connection::send, new SeatPlay.Events() {
            @Override
            public void welcomed(Viewer viewer) {
            }

            @Override
            public void released(Replay replay) {
                listener.released(replay);
            }

            @Override
            public void broken(Exception e) {
                connection.close();
            }
        });
        connection.start(new Connection.Listener<>() {
            @Override
            public void received(ServerMessage message) {
                heard(message);
            }

            @Override
            public void closed(Optional<Throwable> why) {
                ended(why);
            }
        });
        connection.send(new Hello(Protocol.VERSION, joining.identity(), joining.fingerprint(), watch));
        rating.ifPresent(elo -> connection.send(new Rating(elo)));
    }

    /// Enters the lobby `joining` names as an entrant with the multiplayer rating `rating` of their
    /// Record, or comes back to one's place in it; `player` plays the Series' Matches.
    public static LobbyClient join(Joining joining, int rating, Listener listener, PlayerOccupant player)
            throws IOException {
        return new LobbyClient(joining, Optional.of(rating), listener, player, false);
    }

    /// Enters the lobby to gather and build only: at the starting rating, with nobody to play a Match.
    public static LobbyClient join(Joining joining, Consumer<LobbyView> listener) throws IOException {
        return new LobbyClient(joining, Optional.empty(), listener::accept, Idle.PLAYER, false);
    }

    /// Watches the lobby `joining` names; its owner may start the game from here.
    public static LobbyClient watch(Joining joining, Consumer<LobbyView> listener) throws IOException {
        return new LobbyClient(joining, Optional.empty(), listener::accept, Idle.PLAYER, true);
    }

    /// Watches the lobby `joining` names, its Cup's Series too: `watcher` sees the public Views of the Series it
    /// [#watchSeries watches] (ADR 0202), as an eliminated person or an invited spectator.
    public static LobbyClient watch(Joining joining, Listener listener, PlayerOccupant watcher) throws IOException {
        return new LobbyClient(joining, Optional.empty(), listener, watcher, true);
    }

    /// Completes with the first view of the lobby; fails if the host refused ([RefusedException]) or
    /// the connection closed first.
    public CompletableFuture<LobbyView> entered() {
        return first;
    }

    /// Completes when the connection closes.
    public CompletableFuture<Void> closed() {
        return closed;
    }

    /// The Series as last seen.
    public Optional<SeriesView> series() {
        return series;
    }

    /// The Cup as last seen.
    public Optional<CupView> cup() {
        return cup;
    }

    /// What the person holds in a `run`, as last seen.
    public Optional<HoldingView> holding() {
        return holding;
    }

    public void ready(boolean ready) {
        connection.send(new Ready(ready));
    }

    /// Starts the game or enters the next Cup of a `run`; the host's owner only, once every person is ready.
    public void start() {
        connection.send(new Start());
    }

    /// Sends the Lineup; completes with the host's problems with it, none when it is taken.
    public CompletableFuture<List<LineupProblem>> submit(List<DeckChoice> decks) {
        return submit(decks, Optional.empty());
    }

    /// Sends the Lineup of a `run` and what the person pays into its Pot, none when they will not; completes with
    /// the host's problems with them, none when they are taken.
    public CompletableFuture<List<LineupProblem>> submit(List<DeckChoice> decks, Optional<Stake> pot) {
        return checked(new SubmitLineup(decks, pot));
    }

    /// Repairs the deck `deck` of the person's Lineup with `list`, between their Series of a `run`; completes with
    /// the host's problems with it, none when it is taken.
    public CompletableFuture<List<LineupProblem>> repair(String deck, DeckList list) {
        return checked(new RepairDeck(deck, list));
    }

    /// Stakes `stake` on the Series of a `run`, or declines when empty.
    public void stake(Optional<Stake> stake) {
        connection.send(new PutStake(stake));
    }

    private CompletableFuture<List<LineupProblem>> checked(ClientMessage message) {
        var answer = new CompletableFuture<List<LineupProblem>>();
        checks.add(answer);
        connection.send(message);
        return answer;
    }

    /// Bans the deck `deck` of the other's Lineup.
    public void ban(String deck) {
        connection.send(new Ban(deck));
    }

    /// Plays the deck `deck` in the next Match.
    public void pick(String deck) {
        connection.send(new Pick(deck));
    }

    /// A spectator watches the Cup's Series `index`, as [CupView#series] numbers them.
    public void watchSeries(int index) {
        connection.send(new Watch(index));
    }

    /// The host's owner pauses the Cup, to save it (ADR 0232); the lobby closes once it is saved.
    public void pause() {
        connection.send(new Pause());
    }

    /// Asks for another Series after this one, with the same Lineups or new ones.
    public void again(boolean sameDecks) {
        connection.send(new Again(sameDecks));
    }

    /// The prompt of the Match under way that the person has not answered yet.
    public Optional<Prompt> prompt() {
        return play.prompt();
    }

    /// When the open prompt's time runs out, by this machine's clock.
    public Optional<Instant> deadline() {
        return play.deadline();
    }

    /// Answers the open prompt; completes with the host's verdict.
    public CompletableFuture<Verdict> submit(Action action) {
        return play.submit(action);
    }

    /// Gives the Match under way up.
    public void concede() {
        play.concede();
    }

    @Override
    public void close() {
        connection.close();
    }

    private void heard(ServerMessage message) {
        if (play.heard(message)) {
            return;
        }
        switch (message) {
            case Lobby(var view) -> {
                if (view.phase() == LobbyPhase.DECKS) {
                    series = Optional.empty();
                    cup = Optional.empty();
                    play.closed(new IllegalStateException("the previous Match has ended"));
                }
                listener.lobby(view);
                first.complete(view);
            }
            case LineupChecked(var problems) -> {
                var waiting = checks.poll();
                if (waiting != null) {
                    waiting.complete(problems);
                }
            }
            case SeriesState(var view) -> {
                series = Optional.of(view);
                listener.series(view);
            }
            case Scored(var score) -> listener.scored(score);
            case HoldingState(var view) -> {
                holding = Optional.of(view);
                listener.holding(view);
            }
            case CupState(var view) -> {
                cup = Optional.of(view);
                listener.cup(view);
            }
            case Paused(var game) -> listener.paused(game);
            case Refused(var reason) -> first.completeExceptionally(new RefusedException(reason));
            default -> throw new IllegalStateException("a match's message the seat did not take: " + message);
        }
    }

    private void ended(Optional<Throwable> why) {
        var cause = why.orElseGet(() -> new IOException("the host closed the connection"));
        first.completeExceptionally(cause);
        for (var waiting = checks.poll(); waiting != null; waiting = checks.poll()) {
            waiting.completeExceptionally(cause);
        }
        play.closed(cause);
        closed.complete(null);
    }

    /// What a lobby tells its client besides the Matches' Views and prompts.
    public interface Listener {

        /// The lobby changed.
        void lobby(LobbyView view);

        /// The Series changed.
        default void series(SeriesView view) {
        }

        /// The Cup changed.
        default void cup(CupView view) {
        }

        /// The Cup is paused and saved, kept as `game` when its host keeps games; the lobby closes after it
        /// (ADR 0232).
        default void paused(Optional<String> game) {
        }

        /// What the person holds in a `run` changed.
        default void holding(HoldingView view) {
        }

        /// What the last Match earned the person.
        default void scored(MatchScore score) {
        }

        /// A Match is over: its replay, released to both players.
        default void released(Replay replay) {
        }
    }

    /// Nobody to play a Match: a client that only gathers, builds or watches.
    private enum Idle implements PlayerOccupant {
        PLAYER;

        @Override
        public void see(View view) {
        }
    }
}
