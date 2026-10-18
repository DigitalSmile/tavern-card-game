package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.net.lobby.CharacterPick;
import io.github.digitalsmile.gwent.net.lobby.EntrantView;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyCode;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.LobbyView;
import io.github.digitalsmile.gwent.net.lobby.MultiplayerRules;
import io.github.digitalsmile.gwent.net.lobby.cup.CupResult;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Illegal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesResult;
import io.github.digitalsmile.gwent.net.protocol.CardFingerprint;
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
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Watch;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.server.Acceptor;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.server.MatchTable;
import io.github.digitalsmile.gwent.net.server.Peer;
import io.github.digitalsmile.gwent.net.server.clock.Delay;
import io.github.digitalsmile.gwent.net.server.clock.HostClock;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Localized;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.gwent.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.LongSupplier;

/// A multiplayer game's lobby (game-flow 7.5, ADR 0199, ADR 0200, ADR 0202): people join by code or address,
/// the lobby lists them and the Characters the host added with their ready states and ratings, and the owner
/// starts the game when every person is ready: a Series once both people are in, a Cup once it has three
/// entrants. Then everyone builds their Lineup at the same time, hidden from the others: the host's Deck
/// validator checks each one ([LineupCheck]), and when the deck timer runs out a person without one gets the
/// starter decks. When every Lineup is in, the Series ([SeriesHost]) or the Cup ([CupHost]) is played over the
/// same connections; after a Series the two may play another, with the same Lineups or new ones.
///
/// An entrant is known by their identity's id: one who leaves after the start keeps their place and
/// comes back to it, one who leaves before it frees it. The identities' ids never go to another
/// client. A lobby nobody is connected to for the grace closes itself (ADR 0207): nobody came, or everyone
/// left. Everything runs on one thread ([HostThread]).
public final class LobbyServer implements AutoCloseable {

    /// The highest multiplayer rating a client may give.
    public static final int MAX_RATING = 5000;

    private final Engine engine;
    private final GameSetup setup;
    private final UUID owner;
    private final String cards;
    private final LineupCheck check;
    private final HostClock time;
    private final SeriesHost.Tables tables;
    private final SplittableRandom seeds;
    private final Duration choiceTime;
    private final HostThread thread;
    private final Acceptor acceptor;
    private final Optional<String> code;
    private final List<CharacterProfile> characters;
    private final Calibration calibration;
    private final ExecutorService workers;
    private final CharacterPlay play;
    private final List<Member> entrants = new ArrayList<>();
    private final Map<Connection<ClientMessage, ServerMessage>, Spectator> spectators = new HashMap<>();
    private final CompletableFuture<List<Lineup>> lineups = new CompletableFuture<>();
    private final Map<Integer, CompletableFuture<SeriesResult>> results = new ConcurrentHashMap<>();
    private final CompletableFuture<CupResult> cupResult = new CompletableFuture<>();
    private final CompletableFuture<Void> closed = new CompletableFuture<>();
    private final Duration grace;
    /// The grace an empty lobby has left before it closes, while it is empty.
    private Delay emptyClose = Delay.NONE;
    private LobbyPhase phase = LobbyPhase.GATHERING;
    private Optional<Instant> deckDeadline = Optional.empty();
    private Delay deckTimer = Delay.NONE;
    private Optional<Game> game = Optional.empty();
    private Optional<CupHost> cup = Optional.empty();
    private int seriesPlayed;

    /// A spectator's identity and the peer the tables write to.
    private record Spectator(UUID id, Peer peer) {
    }

    private LobbyServer(Builder builder) throws IOException {
        engine = builder.engine;
        setup = builder.setup;
        owner = builder.owner;
        cards = builder.cards;
        check = new LineupCheck(engine.catalog(), builder.pool, builder.rules);
        time = builder.hostClock;
        grace = builder.grace;
        tables = (matchEngine, matchSetup) -> MatchTable.builder(matchEngine, matchSetup).grace(builder.grace)
                .showUp(builder.showUp).verifyViews(builder.verifyViews);
        seeds = new SplittableRandom(builder.seed);
        choiceTime = builder.choiceTime;
        characters = characters(setup.characters(), builder.roster, seeds.split());
        calibration = builder.calibration;
        workers = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors()),
                Thread.ofPlatform().daemon().name("lobby-characters-", 0).factory());
        var strengths = new DeckStrengths(calibration);
        play = new CharacterPlay(new CharacterLineups(builder.pool, strengths), new CharacterChoices(strengths),
                builder.effort, builder.clock, workers);
        thread = new HostThread("lobby", this::broke, builder.hostClock);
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
        thread.post(this::closeIfEmpty);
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

    /// Completes with how the lobby's Cup ended.
    public CompletableFuture<CupResult> cup() {
        return cupResult;
    }

    /// Completes once the lobby is closed: by its owner, or by itself when nobody was connected to it for
    /// the grace.
    public CompletableFuture<Void> closed() {
        return closed;
    }

    @Override
    public void close() {
        acceptor.close();
        thread.post(() -> {
            var closed = new IllegalStateException("the lobby closed");
            game.ifPresent(host -> host.abandon(closed));
            entrants.forEach(Member::drop);
            spectators.keySet().forEach(Connection::close);
            lineups.completeExceptionally(closed);
            results.values().forEach(result -> result.completeExceptionally(closed));
            cupResult.completeExceptionally(closed);
        });
        thread.close();
        workers.shutdownNow();
        closed.complete(null);
    }

    /// The Characters `picks` name, a Tier's drawn with `random` from those not named.
    ///
    /// @throws IllegalArgumentException for an unknown or doubled Character, or a Tier with none left
    static List<CharacterProfile> characters(List<CharacterPick> picks, Roster roster, SplittableRandom random) {
        var chosen = new ArrayList<CharacterProfile>();
        for (var pick : picks) {
            if (pick instanceof CharacterPick.Named(var id)) {
                var character = roster.find(id).orElseThrow(() -> new IllegalArgumentException("no Character " + id));
                if (chosen.contains(character)) {
                    throw new IllegalArgumentException(id + " is picked twice");
                }
                chosen.add(character);
            }
        }
        for (var pick : picks) {
            if (pick instanceof CharacterPick.OfTier(var tier)) {
                var left = roster.all().stream().filter(character -> character.tier() == tier)
                        .filter(character -> !chosen.contains(character)).toList();
                if (left.isEmpty()) {
                    throw new IllegalArgumentException("no Character of " + tier + " is left");
                }
                chosen.add(left.get(random.nextInt(left.size())));
            }
        }
        return List.copyOf(chosen);
    }

    // ---------------------------------------------------------------- clients

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        var entrant = entrantOf(from);
        var playing = game.filter(_ -> phase == LobbyPhase.PLAYING);
        var spectator = Optional.ofNullable(spectators.get(from));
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
            case Again(boolean sameDecks) when entrant.isPresent() && phase == LobbyPhase.OVER && setup.oneSeries() ->
                    again(entrant.get(), sameDecks);
            case Watch(int index) when spectator.isPresent() && cup.isPresent() && phase == LobbyPhase.PLAYING -> {
                if (!cup.get().watch(spectator.get().peer(), index)) {
                    from.send(new CupState(cup.get().view(Optional.empty())));
                }
            }
            case Rating _, Ready _, Start _, SubmitLineup _, Ban _, Pick _, Again _, Watch _
                    when entrant.isPresent() || spectator.isPresent() -> {
                from.send(lobbyView(entrant));
                cup.ifPresent(open -> from.send(new CupState(open.view(entrant))));
            }
            default -> from.sendAndClose(new Refused("not now: " + message.getClass().getSimpleName()));
        }
    }

    private static boolean seated(Optional<Member> entrant, Optional<Game> playing) {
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
            spectators.put(guest, new Spectator(id, Peer.staying(guest)));
            guest.send(lobbyView(Optional.empty()));
            cup.ifPresent(open -> guest.send(new CupState(open.view(Optional.empty()))));
            return;
        }
        var known = entrants.stream().filter(entrant -> entrant.id().equals(id)).findFirst();
        if (known.isPresent()) {
            known.get().connect(guest);
            broadcast();
            game.ifPresent(host -> host.connected(known.get()));
            return;
        }
        if (phase != LobbyPhase.GATHERING) {
            guest.sendAndClose(new Refused("the game has started"));
            return;
        }
        if (entrants.size() == setup.places()) {
            guest.sendAndClose(new Refused("the lobby is full"));
            return;
        }
        entrants.add(new Member(id, hello.identity().name(), guest));
        broadcast();
    }

    private void left(Connection<ClientMessage, ServerMessage> peer) {
        var spectator = spectators.remove(peer);
        if (spectator != null) {
            game.ifPresent(host -> host.left(spectator.peer()));
        }
        entrantOf(peer).ifPresent(entrant -> {
            if (phase == LobbyPhase.GATHERING) {
                entrants.remove(entrant);
            } else {
                entrant.disconnect().ifPresent(gone -> game.ifPresent(host -> host.left(gone)));
            }
            broadcast();
        });
        closeIfEmpty();
    }

    /// When nobody is connected, closes the lobby after the grace unless somebody came in between.
    private void closeIfEmpty() {
        if (connected()) {
            return;
        }
        emptyClose.cancel();
        emptyClose = thread.later(grace, () -> {
            if (!connected()) {
                close();
            }
        });
    }

    private boolean connected() {
        return !spectators.isEmpty() || entrants.stream().anyMatch(Member::present);
    }

    private Optional<Member> entrantOf(Connection<ClientMessage, ServerMessage> peer) {
        return entrants.stream().filter(entrant -> entrant.heldBy(peer)).findFirst();
    }

    private boolean owns(Connection<ClientMessage, ServerMessage> peer) {
        return entrantOf(peer).map(entrant -> entrant.id().equals(owner))
                .orElseGet(() -> Optional.ofNullable(spectators.get(peer)).map(Spectator::id).filter(owner::equals)
                        .isPresent());
    }

    // ---------------------------------------------------------------- the game

    private void start(Connection<ClientMessage, ServerMessage> by) {
        var enough = setup.oneSeries() ? entrants.size() == GameSetup.MIN_FIELD
                : !entrants.isEmpty() && entrants.size() + characters.size() >= GameSetup.MIN_LEAGUE;
        var everyone = enough && entrants.stream().allMatch(entrant -> entrant.present() && entrant.ready());
        if (!everyone) {
            by.send(lobbyView(entrantOf(by)));
            return;
        }
        decks();
    }

    /// The Deck phase: everyone builds, under the deck timer.
    private void decks() {
        phase = LobbyPhase.DECKS;
        entrants.forEach(Member::clearLineup);
        deckTimer.cancel();
        deckDeadline = Optional.empty();
        setup.deckTimer().ifPresent(timer -> {
            deckDeadline = Optional.of(time.instant().plus(timer));
            deckTimer = thread.later(timer, this::decksDue);
        });
        broadcast();
    }

    private void submit(Member entrant, List<DeckChoice> decks) {
        switch (check.check(setup, decks)) {
            case Legal(var lineup) -> {
                entrant.lineup(lineup);
                entrant.send(new LineupChecked(List.of()));
                if (entrants.stream().allMatch(Member::hasLineup)) {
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

    /// Every Lineup is in: the Series or the Cup begins.
    private void play() {
        phase = LobbyPhase.PLAYING;
        deckDeadline = Optional.empty();
        entrants.forEach(entrant -> entrant.again(Optional.empty()));
        lineups.complete(entrants.stream().map(entrant -> entrant.lineup().orElseThrow()).toList());
        if (!setup.oneSeries()) {
            var host = new CupHost(engine, setup, tables, thread, time, entrants, characters, calibration,
                    seeds.nextLong(), play, workers, choiceTime, this::broadcast);
            game = Optional.of(host);
            cup = Optional.of(host);
            host.result().whenComplete((result, error) -> thread.post(() -> {
                if (error == null) {
                    phase = LobbyPhase.OVER;
                    broadcast();
                    cupResult.complete(result);
                } else {
                    cupResult.completeExceptionally(error);
                }
            }));
            host.start();
            return;
        }
        broadcast();
        int number = seriesPlayed++;
        var host = new SeriesHost(engine, setup, tables, thread, time,
                entrants.stream().<Contender>map(Contender.Person::new).toList(), play, seeds.nextLong(), choiceTime,
                this::broadcast);
        game = Optional.of(host);
        host.result().whenComplete((result, error) -> thread.post(() -> {
            if (game.orElse(null) != host) {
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
    private void again(Member entrant, boolean sameDecks) {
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
            cup.ifPresent(open -> entrant.send(new CupState(open.view(Optional.of(entrant)))));
        }
        for (var spectator : spectators.keySet()) {
            spectator.send(lobbyView(Optional.empty()));
            cup.ifPresent(open -> spectator.send(new CupState(open.view(Optional.empty()))));
        }
    }

    private Lobby lobbyView(Optional<Member> you) {
        var views = new ArrayList<EntrantView>();
        entrants.forEach(entrant -> views.add(new EntrantView(entrant.name(), entrant.id().equals(owner),
                entrant.present(), entrant.ready(), entrant.hasLineup(), entrant.rating(), Optional.empty())));
        characters.forEach(character -> views.add(new EntrantView(character.name().in(Localized.ENGLISH), false,
                true, true, true, calibration.eloOf(character), Optional.of(character.id()))));
        var left = deckDeadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
        return new Lobby(new LobbyView(code, setup, phase, views, you.map(entrants::indexOf).orElse(-1), left));
    }

    private void broke(RuntimeException e) {
        game.ifPresent(host -> host.abandon(e));
        lineups.completeExceptionally(e);
        results.values().forEach(result -> result.completeExceptionally(e));
        cupResult.completeExceptionally(e);
        acceptor.close();
        entrants.forEach(Member::drop);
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
        private HostClock hostClock = HostClock.system();
        private long seed = new SecureRandom().nextLong();
        private Duration grace = MatchTable.GRACE;
        private Duration showUp = MatchTable.GRACE;
        private boolean verifyViews;
        private Duration choiceTime = SeriesHost.CHOICE_TIME;
        private Roster roster = Roster.standard();
        private Calibration calibration = Calibration.standard();
        private double effort = 1;
        private LongSupplier clock = System::nanoTime;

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

        /// The clock of the lobby's timers and their deadlines, its Matches' too (ADR 0209); the system's unless
        /// set.
        public Builder clock(HostClock clock) {
            hostClock = Objects.requireNonNull(clock, "clock");
            return this;
        }

        /// The seed of the lobby's draws: the Characters drawn by Tier, and the seed of each Series or Cup it
        /// starts; from a secure source unless set (tests).
        public Builder seed(long seed) {
            this.seed = seed;
            return this;
        }

        /// How long a player who left a Match may take to come back, and an empty lobby stays open;
        /// [MatchTable#GRACE] unless set.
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

        /// The Characters a Cup's host may add; the game's unless set.
        public Builder roster(Roster roster) {
            this.roster = Objects.requireNonNull(roster, "roster");
            return this;
        }

        /// The Characters' calibrated Elos and the decks' strengths; the game's unless set.
        public Builder calibration(Calibration calibration) {
            this.calibration = Objects.requireNonNull(calibration, "calibration");
            return this;
        }

        /// The factor on the Characters' iterations, 1 unless set (tests play them weaker), and the clock their
        /// search keeps its time cap by, the system's unless set (null for none).
        public Builder characters(double effort, LongSupplier clock) {
            if (!(effort > 0)) {
                throw new IllegalArgumentException("effort must be positive: " + effort);
            }
            this.effort = effort;
            this.clock = clock;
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
            if (setup.rules() == MultiplayerRules.RUN) {
                throw new UnsupportedOperationException("the run rule set comes with M13 slice 4b");
            }
            return new LobbyServer(this);
        }
    }
}
