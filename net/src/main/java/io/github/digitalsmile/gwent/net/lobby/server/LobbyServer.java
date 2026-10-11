package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.net.lobby.EntrantView;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyCode;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.LobbyView;
import io.github.digitalsmile.gwent.net.lobby.MultiplayerRules;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Illegal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesResult;
import io.github.digitalsmile.gwent.net.protocol.CardFingerprint;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Again;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Ban;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Concede;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Pick;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Rating;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Ready;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Start;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.SubmitLineup;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.server.Acceptor;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.server.MatchTable;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/// A multiplayer game's lobby (game-flow 7.5, ADR 0199, ADR 0200): people join by code or address, the
/// lobby lists them with their ready states and ratings, and the owner starts the game when the field
/// is full and every person is ready. Then everyone builds their Lineup at the same time, hidden from
/// the others: the host's Deck validator checks each one ([LineupCheck]), and when the deck timer runs
/// out a person without one gets the starter decks. When every Lineup is in, the Series is played
/// ([SeriesHost]) over the same connections; after it the two may play another, with the same Lineups
/// or new ones.
///
/// An entrant is known by their identity's id: one who leaves after the start keeps their place and
/// comes back to it, one who leaves before it frees it. The identities' ids never go to another
/// client. Everything runs on one thread ([HostThread]).
public final class LobbyServer implements AutoCloseable {

    /// The highest multiplayer rating a client may give.
    public static final int MAX_RATING = 5000;

    private final Engine engine;
    private final GameSetup setup;
    private final UUID owner;
    private final String cards;
    private final LineupCheck check;
    private final InstantSource time;
    private final SeriesHost.Tables tables;
    private final SplittableRandom seeds;
    private final Duration choiceTime;
    private final HostThread thread;
    private final Acceptor acceptor;
    private final Optional<String> code;
    private final List<Entrant> entrants = new ArrayList<>();
    private final Map<Connection<ClientMessage, ServerMessage>, UUID> spectators = new HashMap<>();
    private final CompletableFuture<List<Lineup>> lineups = new CompletableFuture<>();
    private final Map<Integer, CompletableFuture<SeriesResult>> results = new ConcurrentHashMap<>();
    private LobbyPhase phase = LobbyPhase.GATHERING;
    private Optional<Instant> deckDeadline = Optional.empty();
    private int deckRound;
    private Optional<SeriesHost> series = Optional.empty();
    private int seriesPlayed;

    private LobbyServer(Builder builder) throws IOException {
        engine = builder.engine;
        setup = builder.setup;
        owner = builder.owner;
        cards = builder.cards;
        check = new LineupCheck(engine.catalog(), builder.pool, builder.rules);
        time = builder.time;
        tables = (matchEngine, matchSetup) -> MatchTable.builder(matchEngine, matchSetup).grace(builder.grace)
                .showUp(builder.showUp).verifyViews(builder.verifyViews).time(builder.time);
        seeds = new SplittableRandom(builder.seed);
        choiceTime = builder.choiceTime;
        thread = new HostThread("lobby", this::broke);
        acceptor = new Acceptor(builder.transport, builder.address, Protocol.codec(engine.catalog()), thread,
                new Acceptor.Guests() {
                    @Override
                    public void opened(Connection<ClientMessage, ServerMessage> guest) {
                    }

                    @Override
                    public void received(Connection<ClientMessage, ServerMessage> guest, ClientMessage message) {
                        heard(guest, message);
                    }

                    @Override
                    public void closed(Connection<ClientMessage, ServerMessage> guest) {
                        left(guest);
                    }
                });
        var bound = acceptor.address();
        code = LobbyCode.of(builder.shared.map(host -> new InetSocketAddress(host, bound.getPort())).orElse(bound));
    }

    /// A lobby for `setup` whose Matches `engine` runs, its decks checked against `pool` under `rules`,
    /// started by `owner`.
    public static Builder builder(GameSetup setup, Engine engine, DeckPool pool, RuleSet rules, UUID owner) {
        return new Builder(setup, engine, pool, rules, owner);
    }

    /// Where clients connect.
    public InetSocketAddress address() {
        return acceptor.address();
    }

    /// The code to share, for an IPv4 address.
    public Optional<String> code() {
        return code;
    }

    /// Completes with every entrant's Lineup, in the order they came, when the first Deck phase ends.
    public CompletableFuture<List<Lineup>> lineups() {
        return lineups;
    }

    /// Completes with how the lobby's `number`th Series (from 0) ended.
    public CompletableFuture<SeriesResult> series(int number) {
        return results.computeIfAbsent(number, _ -> new CompletableFuture<>());
    }

    @Override
    public void close() {
        acceptor.close();
        thread.post(() -> {
            var closed = new IllegalStateException("the lobby closed");
            series.ifPresent(host -> host.abandon(closed));
            entrants.forEach(Entrant::drop);
            spectators.keySet().forEach(Connection::close);
            lineups.completeExceptionally(closed);
            results.values().forEach(result -> result.completeExceptionally(closed));
        });
        thread.close();
    }

    // ---------------------------------------------------------------- clients

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        var entrant = entrantOf(from);
        var playing = series.filter(_ -> phase == LobbyPhase.PLAYING);
        switch (message) {
            case Hello hello when entrant.isEmpty() && !spectators.containsKey(from) -> welcome(from, hello);
            case Rating(int elo) when entrant.isPresent() && elo >= 0 && elo <= MAX_RATING
                    && phase != LobbyPhase.PLAYING -> {
                entrant.get().rating(elo);
                broadcast();
            }
            case Ready(boolean ready) when entrant.isPresent() && phase == LobbyPhase.GATHERING -> {
                entrant.get().ready(ready);
                broadcast();
            }
            case Start _ when owns(from) && phase == LobbyPhase.GATHERING -> start(from);
            case SubmitLineup(var decks) when entrant.isPresent() && phase == LobbyPhase.DECKS ->
                    submit(entrant.get(), decks);
            case Ban(var deck) when entrant.isPresent() && playing.isPresent() -> playing.get().ban(entrant.get(), deck);
            case Pick(var deck) when entrant.isPresent() && playing.isPresent() -> playing.get().pick(entrant.get(), deck);
            case Act(int sequence, var action) when seated(entrant, playing) ->
                    playing.get().act(entrant.get().peer().orElseThrow(), sequence, action);
            case Concede _ when seated(entrant, playing) -> playing.get().concede(entrant.get().peer().orElseThrow());
            case Again(boolean sameDecks) when entrant.isPresent() && phase == LobbyPhase.OVER ->
                    again(entrant.get(), sameDecks);
            case Rating _, Ready _, Start _, SubmitLineup _, Ban _, Pick _, Again _
                    when entrant.isPresent() || spectators.containsKey(from) -> from.send(lobbyView(entrant));
            default -> from.sendAndClose(new Refused("not now: " + message.getClass().getSimpleName()));
        }
    }

    private static boolean seated(Optional<Entrant> entrant, Optional<SeriesHost> playing) {
        return entrant.isPresent() && playing.isPresent() && entrant.get().peer().map(playing.get()::seats).orElse(false);
    }

    private void welcome(Connection<ClientMessage, ServerMessage> guest, Hello hello) {
        var refusal = Acceptor.refusal(hello, cards);
        if (refusal.isPresent()) {
            guest.sendAndClose(new Refused(refusal.get()));
            return;
        }
        var id = hello.identity().id();
        if (hello.watch()) {
            spectators.put(guest, id);
            guest.send(lobbyView(Optional.empty()));
            return;
        }
        var known = entrants.stream().filter(entrant -> entrant.id().equals(id)).findFirst();
        if (known.isPresent()) {
            known.get().connect(guest);
            broadcast();
            series.ifPresent(host -> host.connected(known.get()));
            return;
        }
        if (phase != LobbyPhase.GATHERING) {
            guest.sendAndClose(new Refused("the game has started"));
            return;
        }
        if (entrants.size() == setup.field()) {
            guest.sendAndClose(new Refused("the lobby is full"));
            return;
        }
        entrants.add(new Entrant(id, hello.identity().name(), guest));
        broadcast();
    }

    private void left(Connection<ClientMessage, ServerMessage> peer) {
        spectators.remove(peer);
        entrantOf(peer).ifPresent(entrant -> {
            if (phase == LobbyPhase.GATHERING) {
                entrants.remove(entrant);
            } else {
                entrant.disconnect().ifPresent(gone -> series.ifPresent(host -> host.left(gone)));
            }
            broadcast();
        });
    }

    private Optional<Entrant> entrantOf(Connection<ClientMessage, ServerMessage> peer) {
        return entrants.stream().filter(entrant -> entrant.heldBy(peer)).findFirst();
    }

    private boolean owns(Connection<ClientMessage, ServerMessage> peer) {
        return entrantOf(peer).map(entrant -> entrant.id().equals(owner))
                .orElseGet(() -> owner.equals(spectators.get(peer)));
    }

    // ---------------------------------------------------------------- the game

    private void start(Connection<ClientMessage, ServerMessage> by) {
        var everyone = entrants.size() == setup.field()
                && entrants.stream().allMatch(entrant -> entrant.present() && entrant.ready());
        if (!everyone) {
            by.send(lobbyView(entrantOf(by)));
            return;
        }
        decks();
    }

    /// The Deck phase: everyone builds, under the deck timer.
    private void decks() {
        phase = LobbyPhase.DECKS;
        entrants.forEach(Entrant::clearLineup);
        int round = ++deckRound;
        deckDeadline = Optional.empty();
        setup.deckTimer().ifPresent(timer -> {
            deckDeadline = Optional.of(time.instant().plus(timer));
            thread.later(timer, () -> {
                if (deckRound == round) {
                    decksDue();
                }
            });
        });
        broadcast();
    }

    private void submit(Entrant entrant, List<DeckChoice> decks) {
        switch (check.check(setup, decks)) {
            case Legal(var lineup) -> {
                entrant.lineup(lineup);
                entrant.send(new LineupChecked(List.of()));
                if (entrants.stream().allMatch(Entrant::hasLineup)) {
                    play();
                } else {
                    broadcast();
                }
            }
            case Illegal(var problems) -> entrant.send(new LineupChecked(problems));
        }
    }

    /// The deck timer ran out: a person without a Lineup plays the starter decks.
    private void decksDue() {
        if (phase != LobbyPhase.DECKS) {
            return;
        }
        for (var entrant : entrants) {
            if (!entrant.hasLineup()) {
                switch (check.check(setup, check.fallback(setup))) {
                    case Legal(var lineup) -> entrant.lineup(lineup);
                    case Illegal(var problems) ->
                            throw new IllegalStateException("the starter decks are refused: " + problems);
                }
            }
        }
        play();
    }

    /// Every Lineup is in: the Series begins.
    private void play() {
        phase = LobbyPhase.PLAYING;
        deckDeadline = Optional.empty();
        entrants.forEach(entrant -> entrant.again(Optional.empty()));
        broadcast();
        lineups.complete(entrants.stream().map(entrant -> entrant.lineup().orElseThrow()).toList());
        int number = seriesPlayed++;
        var host = new SeriesHost(engine, setup, tables, thread, time, entrants, seeds.nextLong(), choiceTime,
                this::broadcast);
        series = Optional.of(host);
        host.result().whenComplete((result, error) -> thread.post(() -> {
            if (series.orElse(null) != host) {
                return;
            }
            if (error == null) {
                phase = LobbyPhase.OVER;
                broadcast();
                series(number).complete(result);
            } else {
                series(number).completeExceptionally(error);
            }
        }));
        host.start();
    }

    /// `entrant` asks for another Series; when both have, it begins, with the same Lineups if both
    /// want them, else after a new Deck phase.
    private void again(Entrant entrant, boolean sameDecks) {
        entrant.again(Optional.of(sameDecks));
        if (entrants.stream().allMatch(each -> each.again().isPresent())) {
            if (entrants.stream().allMatch(each -> each.again().orElseThrow())) {
                play();
            } else {
                decks();
            }
        } else {
            broadcast();
        }
    }

    private void broadcast() {
        for (var entrant : entrants) {
            entrant.send(lobbyView(Optional.of(entrant)));
        }
        spectators.keySet().forEach(spectator -> spectator.send(lobbyView(Optional.empty())));
    }

    private Lobby lobbyView(Optional<Entrant> you) {
        var views = entrants.stream().map(entrant -> new EntrantView(entrant.name(), entrant.id().equals(owner),
                entrant.present(), entrant.ready(), entrant.hasLineup(), entrant.rating())).toList();
        var left = deckDeadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
        return new Lobby(new LobbyView(code, setup, phase, views, you.map(entrants::indexOf).orElse(-1), left));
    }

    private void broke(RuntimeException e) {
        series.ifPresent(host -> host.abandon(e));
        lineups.completeExceptionally(e);
        results.values().forEach(result -> result.completeExceptionally(e));
        acceptor.close();
        entrants.forEach(Entrant::drop);
        spectators.keySet().forEach(Connection::close);
    }

    /// Sets the lobby up, then binds it.
    public static final class Builder {

        private final GameSetup setup;
        private final Engine engine;
        private final DeckPool pool;
        private final RuleSet rules;
        private final UUID owner;
        private Transport transport = Transport.PLAIN;
        private InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        private Optional<InetAddress> shared = Optional.empty();
        private String cards;
        private InstantSource time = InstantSource.system();
        private long seed = new SecureRandom().nextLong();
        private Duration grace = MatchTable.GRACE;
        private Duration showUp = MatchTable.GRACE;
        private boolean verifyViews;
        private Duration choiceTime = SeriesHost.CHOICE_TIME;

        private Builder(GameSetup setup, Engine engine, DeckPool pool, RuleSet rules, UUID owner) {
            this.setup = Objects.requireNonNull(setup, "setup");
            this.engine = Objects.requireNonNull(engine, "engine");
            this.pool = Objects.requireNonNull(pool, "pool");
            this.rules = Objects.requireNonNull(rules, "rules");
            this.owner = Objects.requireNonNull(owner, "owner");
        }

        /// Plain TCP unless set.
        public Builder transport(Transport transport) {
            this.transport = Objects.requireNonNull(transport, "transport");
            return this;
        }

        /// The loopback address on a free port unless set.
        public Builder address(InetSocketAddress address) {
            this.address = Objects.requireNonNull(address, "address");
            return this;
        }

        /// The host the code tells others, when it is not the bound address: a LAN address, or the
        /// router's for a forwarded port. The port is the one the lobby bound.
        public Builder shared(InetAddress host) {
            shared = Optional.of(Objects.requireNonNull(host, "host"));
            return this;
        }

        /// The host's [CardFingerprint]; a client with other cards is refused.
        public Builder cards(String fingerprint) {
            cards = Objects.requireNonNull(fingerprint, "fingerprint");
            return this;
        }

        /// The clock of the timers; the system's unless set.
        public Builder time(InstantSource time) {
            this.time = Objects.requireNonNull(time, "time");
            return this;
        }

        /// The seed of the Series' Matches and views, from a secure source unless set (tests).
        public Builder seed(long seed) {
            this.seed = seed;
            return this;
        }

        /// How long a player who left a Match may take to come back; [MatchTable#GRACE] unless set.
        public Builder grace(Duration grace) {
            this.grace = Objects.requireNonNull(grace, "grace");
            return this;
        }

        /// How long after a Match is called an empty Seat forfeits it; [MatchTable#GRACE] unless set.
        public Builder showUp(Duration showUp) {
            this.showUp = Objects.requireNonNull(showUp, "showUp");
            return this;
        }

        /// The time to ban or pick in a Series with a turn timer; a minute unless set.
        public Builder choiceTime(Duration choiceTime) {
            this.choiceTime = Objects.requireNonNull(choiceTime, "choiceTime");
            return this;
        }

        /// Checks after every step that the views follow every card (tests).
        public Builder verifyViews(boolean verify) {
            verifyViews = verify;
            return this;
        }

        /// Binds the lobby and starts accepting.
        public LobbyServer start() throws IOException {
            if (cards == null) {
                throw new IllegalStateException("no card fingerprint");
            }
            if (setup.rules() == MultiplayerRules.RUN || !setup.oneSeries()) {
                throw new UnsupportedOperationException("Cups and the run rule set come with M13 slice 4");
            }
            return new LobbyServer(this);
        }
    }
}
