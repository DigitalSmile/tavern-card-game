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
import io.github.digitalsmile.gwent.net.protocol.CardFingerprint;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Hello;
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
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/// A multiplayer game's lobby (game-flow 7.5, ADR 0199): people join by code or address, the lobby
/// lists them with their ready states, and the owner starts the game when the field is full and every
/// person is ready. Then everyone builds their Lineup at the same time, hidden from the others: the
/// host's Deck validator checks each one ([LineupCheck]), and when the deck timer runs out a person
/// without one gets the starter decks. When every Lineup is in, the Series is played.
///
/// An entrant is known by their identity's id: one who leaves the Deck phase keeps their place and
/// comes back to it, one who leaves before the start frees it. The identities' ids never go to another
/// client. Everything runs on one thread ([HostThread]).
public final class LobbyServer implements AutoCloseable {

    private final GameSetup setup;
    private final UUID owner;
    private final String cards;
    private final LineupCheck check;
    private final InstantSource time;
    private final HostThread thread;
    private final Acceptor acceptor;
    private final Optional<String> code;
    private final List<Entrant> entrants = new ArrayList<>();
    private final Map<Connection<ClientMessage, ServerMessage>, UUID> spectators = new HashMap<>();
    private final CompletableFuture<List<Lineup>> lineups = new CompletableFuture<>();
    private LobbyPhase phase = LobbyPhase.GATHERING;
    private Optional<Instant> deckDeadline = Optional.empty();

    private LobbyServer(Builder builder) throws IOException {
        setup = builder.setup;
        owner = builder.owner;
        cards = builder.cards;
        check = new LineupCheck(builder.catalog, builder.pool, builder.rules);
        time = builder.time;
        thread = new HostThread("lobby", this::broke);
        acceptor = new Acceptor(builder.transport, builder.address, Protocol.codec(builder.catalog), thread,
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
        code = builder.shared.flatMap(LobbyCode::of)
                .or(() -> LobbyCode.of(acceptor.address()));
    }

    /// A lobby for `setup`, its decks checked against `catalog` and `pool` under `rules`, started by
    /// `owner`.
    public static Builder builder(GameSetup setup, CardCatalog catalog, DeckPool pool, RuleSet rules, UUID owner) {
        return new Builder(setup, catalog, pool, rules, owner);
    }

    /// Where clients connect.
    public InetSocketAddress address() {
        return acceptor.address();
    }

    /// The code to share, for an IPv4 address.
    public Optional<String> code() {
        return code;
    }

    /// Completes with every entrant's Lineup, in the order they came, when the Deck phase ends.
    public CompletableFuture<List<Lineup>> lineups() {
        return lineups;
    }

    @Override
    public void close() {
        acceptor.close();
        thread.post(() -> {
            entrants.forEach(Entrant::drop);
            spectators.keySet().forEach(Connection::close);
            lineups.completeExceptionally(new IllegalStateException("the lobby closed"));
        });
        thread.close();
    }

    // ---------------------------------------------------------------- clients

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        var entrant = entrantOf(from);
        switch (message) {
            case Hello hello when entrant.isEmpty() && !spectators.containsKey(from) -> welcome(from, hello);
            case Ready(boolean ready) when entrant.isPresent() && phase == LobbyPhase.GATHERING -> {
                entrant.get().ready(ready);
                broadcast();
            }
            case Start _ when owns(from) && phase == LobbyPhase.GATHERING -> start(from);
            case SubmitLineup(var decks) when entrant.isPresent() && phase == LobbyPhase.DECKS ->
                    submit(entrant.get(), decks);
            case Ready _, Start _, SubmitLineup _ when entrant.isPresent() || spectators.containsKey(from) ->
                    from.send(lobbyView(entrant));
            default -> from.sendAndClose(new Refused("not now: " + message.getClass().getSimpleName()));
        }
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
        } else if (phase != LobbyPhase.GATHERING) {
            guest.sendAndClose(new Refused("the game has started"));
            return;
        } else if (entrants.size() == setup.field()) {
            guest.sendAndClose(new Refused("the lobby is full"));
            return;
        } else {
            entrants.add(new Entrant(id, hello.identity().name(), guest));
        }
        broadcast();
    }

    private void left(Connection<ClientMessage, ServerMessage> peer) {
        spectators.remove(peer);
        entrantOf(peer).ifPresent(entrant -> {
            if (phase == LobbyPhase.GATHERING) {
                entrants.remove(entrant);
            } else {
                entrant.disconnect();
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
        phase = LobbyPhase.DECKS;
        setup.deckTimer().ifPresent(timer -> {
            deckDeadline = Optional.of(time.instant().plus(timer));
            thread.later(timer, this::decksDue);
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

    private void play() {
        phase = LobbyPhase.PLAYING;
        deckDeadline = Optional.empty();
        broadcast();
        lineups.complete(entrants.stream().map(entrant -> entrant.lineup().orElseThrow()).toList());
    }

    private void broadcast() {
        for (var entrant : entrants) {
            entrant.send(lobbyView(Optional.of(entrant)));
        }
        spectators.keySet().forEach(spectator -> spectator.send(lobbyView(Optional.empty())));
    }

    private Lobby lobbyView(Optional<Entrant> you) {
        var views = entrants.stream().map(entrant -> new EntrantView(entrant.name(), entrant.id().equals(owner),
                entrant.present(), entrant.ready(), entrant.hasLineup())).toList();
        var left = deckDeadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
        return new Lobby(new LobbyView(code, setup, phase, views, you.map(entrants::indexOf).orElse(-1), left));
    }

    private void broke(RuntimeException e) {
        lineups.completeExceptionally(e);
        acceptor.close();
        entrants.forEach(Entrant::drop);
        spectators.keySet().forEach(Connection::close);
    }

    /// Sets the lobby up, then binds it.
    public static final class Builder {

        private final GameSetup setup;
        private final CardCatalog catalog;
        private final DeckPool pool;
        private final RuleSet rules;
        private final UUID owner;
        private Transport transport = Transport.PLAIN;
        private InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), 0);
        private Optional<InetSocketAddress> shared = Optional.empty();
        private String cards;
        private InstantSource time = InstantSource.system();

        private Builder(GameSetup setup, CardCatalog catalog, DeckPool pool, RuleSet rules, UUID owner) {
            this.setup = Objects.requireNonNull(setup, "setup");
            this.catalog = Objects.requireNonNull(catalog, "catalog");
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

        /// The address the code tells others, when it is not the bound one: a LAN address or a
        /// forwarded port.
        public Builder shared(InetSocketAddress address) {
            shared = Optional.of(address);
            return this;
        }

        /// The host's [CardFingerprint]; a client with other cards is refused.
        public Builder cards(String fingerprint) {
            cards = Objects.requireNonNull(fingerprint, "fingerprint");
            return this;
        }

        /// The clock of the deck timer; the system's unless set.
        public Builder time(InstantSource time) {
            this.time = Objects.requireNonNull(time, "time");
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
