package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyCode;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.cup.CupResult;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotNow;
import io.github.digitalsmile.tavern.net.lobby.run.RunSupport;
import io.github.digitalsmile.tavern.net.lobby.save.GameStore;
import io.github.digitalsmile.tavern.net.lobby.save.GameStoreException;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.net.protocol.CardFingerprint;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Act;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Again;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Ban;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Concede;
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
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Paused;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Refused;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.server.Acceptor;
import io.github.digitalsmile.tavern.net.server.Endpoint;
import io.github.digitalsmile.tavern.net.server.HostThread;
import io.github.digitalsmile.tavern.net.server.MatchTable;
import io.github.digitalsmile.tavern.net.server.clock.Delay;
import io.github.digitalsmile.tavern.net.server.clock.HostClock;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.net.transport.Transport;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.cup.Field;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.LongSupplier;

/// A multiplayer game's lobby (game-flow 7.5, ADR 0199, ADR 0200, ADR 0202): people join by code or address,
/// the lobby lists them and the Characters the host added with their ready states and ratings, and the owner
/// starts the game when every person is ready: a Series once both people are in, a Cup once it has three
/// entrants. Then everyone builds their Lineup at the same time, hidden from the others: the host's Deck
/// validator checks each one ([LineupCheck]), and when the deck timer runs out a person without one gets the
/// starter decks. When every Lineup is in, the Series ([SeriesHost]) or the Cup ([CupHost]) is played over the
/// same connections; after a Series the two may play another, with the same Lineups or new ones. A `run` (ADR 0231)
/// builds its Lineups from the Starter pool and holds everyone's cards, Stakes and Pot on the host. Its owner may
/// pause a Cup between Matches; it is saved and the lobby closes, and a lobby [#resume]d from the save reopens it for
/// the same people (ADR 0232).
///
/// An entrant is known by their identity's id: one who leaves after the start keeps their place and
/// comes back to it, one who leaves before it frees it. The identities' ids never go to another
/// client. A lobby nobody is connected to for the grace closes itself (ADR 0207): nobody came, or everyone
/// left. Everything runs on one thread ([HostThread]).
///
/// The lobby itself takes the connections in and hands each message to its part: who is here and the phase
/// ([LobbyGathering]), the Deck phase ([DeckPhase]), the game ([GameLauncher]) and what each person sees
/// ([LobbyViews]).
public final class LobbyServer implements AutoCloseable {

    /// The highest multiplayer rating a client may give.
    public static final int MAX_RATING = 5000;

    private final GameSetup setup;
    private final Endpoint endpoint;
    private final Duration grace;
    private final HostThread thread;
    private final ExecutorService workers;
    private final LobbyGathering gathering;
    private final GameLauncher launcher;
    private final DeckPhase decks;
    private final LobbyViews views;
    private final Acceptor acceptor;
    private final Optional<String> code;
    private final UUID id;
    private final UUID owner;
    private final DeckPool pool;
    private final Optional<GameStore> store;
    private final Optional<SavedGame.Cup> resumable;
    private volatile CompletableFuture<SavedGame> paused = new CompletableFuture<>();
    private final CompletableFuture<Void> closed = new CompletableFuture<>();
    private boolean pauseRequested;
    /// The grace an empty lobby has left before it closes, while it is empty.
    private Delay emptyClose = Delay.NONE;

    private LobbyServer(Builder builder) throws IOException {
        var engine = builder.engine;
        setup = builder.setup;
        endpoint = builder.endpoint;
        var support = setup.holdsCollections() ? Optional.of(RunSupport.of(engine.catalog(), builder.rules,
                builder.pool, builder.calibration, builder.collectible)) : Optional.<RunSupport>empty();
        var check = new LineupCheck(engine.catalog(), builder.pool, builder.rules, support);
        var time = builder.hostClock;
        grace = builder.grace;
        SeriesHost.Tables tables = (matchEngine, matchSetup) -> MatchTable.builder(matchEngine, matchSetup)
                .grace(builder.grace).showUp(builder.showUp).verifyViews(builder.verifyViews);
        var seeds = new SplittableRandom(builder.seed);
        var saved = builder.saved;
        var characters = saved.isPresent() ? saved.get().characters().stream().map(found -> builder.roster.find(found)
                        .orElseThrow(() -> new IllegalArgumentException("no Character " + found))).toList()
                : characters(setup.characters(), builder.roster, seeds.split());
        id = saved.map(SavedGame::id).orElseGet(UUID::randomUUID);
        owner = builder.owner;
        pool = builder.pool;
        store = builder.store;
        resumable = saved.map(SavedGame::cup);
        var calibration = builder.calibration;
        workers = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors()),
                Thread.ofPlatform().daemon().name("lobby-characters-", 0).factory());
        var strengths = new DeckStrengths(calibration);
        var play = new CharacterPlay(new CharacterLineups(builder.pool, strengths), new CharacterChoices(strengths),
                builder.effort, builder.clock, workers);
        thread = new HostThread("lobby", this::broke, builder.hostClock);
        gathering = new LobbyGathering(builder.owner, setup, characters);
        saved.ifPresent(game -> {
            for (var person : game.people()) {
                gathering.add(new Member(person.id(), person.name(), person.rating(),
                        SavedGame.Deck.lineup(person.lineup(), builder.pool, engine.catalog())));
            }
            gathering.phase(LobbyPhase.PAUSED);
        });
        launcher = new GameLauncher(engine, setup, tables, thread, time, gathering, calibration, seeds, play, workers,
                builder.choiceTime, support, this::broadcast);
        decks = new DeckPhase(setup, check, thread, time, gathering, this::broadcast, launcher::play);
        views = new LobbyViews(this::code, setup, gathering, calibration, decks, launcher);
        acceptor = endpoint.accept(engine.catalog(), thread, new Acceptor.Guests() {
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
        code = LobbyCode.of(endpoint.told(acceptor.address()));
        thread.post(this::closeIfEmpty);
    }

    /// A lobby for `setup` whose Matches `engine` runs, its decks checked against `pool` under `rules`,
    /// started by `owner`.
    public static Builder builder(GameSetup setup, Engine engine, DeckPool pool, RuleSet rules, UUID owner) {
        return new Builder(setup, engine, pool, rules, owner);
    }

    /// The lobby of the paused game `saved`, reopened (ADR 0232): its people listed, away until they rejoin with
    /// their identities, and nobody else let in; its owner resumes the Cup once every person is back and ready.
    public static Builder resume(SavedGame saved, Engine engine, DeckPool pool, RuleSet rules) {
        var builder = new Builder(saved.setup(), engine, pool, rules, saved.owner());
        builder.saved = Optional.of(saved);
        return builder;
    }

    /// The game's id, which names its save.
    public UUID id() {
        return id;
    }

    /// Pauses the Cup, as its owner's `Pause` does (ADR 0232): completes with the game as saved once its Series
    /// have stopped between Matches, after which the lobby closes; fails when there is no Cup under way, it ends
    /// first, or the store cannot keep it.
    public CompletableFuture<SavedGame> pause() {
        var answer = new CompletableFuture<SavedGame>();
        thread.post(() -> {
            if (pausable()) {
                pauseNow();
                paused.whenComplete((game, error) -> {
                    if (error == null) {
                        answer.complete(game);
                    } else {
                        answer.completeExceptionally(error);
                    }
                });
            } else {
                answer.completeExceptionally(new IllegalStateException("no Cup under way to pause"));
            }
        });
        return answer;
    }

    /// Completes with the game as saved, once a pause has saved it.
    public CompletableFuture<SavedGame> paused() {
        return paused;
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
        return launcher.lineups();
    }

    /// Completes with how the lobby's `number`th Series (from 0) ended.
    public CompletableFuture<SeriesResult> series(int number) {
        return launcher.series(number);
    }

    /// Completes with how the lobby's first Cup ended.
    public CompletableFuture<CupResult> cup() {
        return cup(0);
    }

    /// Completes with how the lobby's `number`th Cup (from 0) ended. A lobby opened from a save starts at 0.
    public CompletableFuture<CupResult> cup(int number) {
        return launcher.cupResult(number);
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
            launcher.abandon(closed);
            gathering.dropAll();
            launcher.fail(closed);
        });
        thread.close();
        workers.shutdownNow();
        closed.complete(null);
    }

    /// The Characters `picks` name, then a Tier's drawn with `random` from those not chosen ([Field#added]).
    ///
    /// @throws IllegalArgumentException for an unknown or doubled Character, or a Tier with none left
    static List<CharacterProfile> characters(List<CharacterPick> picks, Roster roster, SplittableRandom random) {
        var named = new ArrayList<String>();
        var tiers = new ArrayList<StrengthTier>();
        for (var pick : picks) {
            switch (pick) {
                case CharacterPick.Named(var id) -> named.add(id);
                case CharacterPick.OfTier(var tier) -> tiers.add(tier);
            }
        }
        return Field.added(named, tiers, roster, random);
    }

    // ---------------------------------------------------------------- clients

    private void heard(Connection<ClientMessage, ServerMessage> from, ClientMessage message) {
        var entrant = gathering.entrantOf(from);
        var phase = gathering.phase();
        // a Match under way is played to its end while the Cup pauses
        var playing = launcher.game().filter(_ -> phase == LobbyPhase.PLAYING || phase == LobbyPhase.PAUSING);
        var spectator = gathering.spectator(from);
        var cup = launcher.cup();
        switch (message) {
            case Hello hello when entrant.isEmpty() && spectator.isEmpty() -> welcome(from, hello);
            case Rating(int elo) when entrant.isPresent() && elo >= 0 && elo <= MAX_RATING
                    && phase != LobbyPhase.PLAYING && phase != LobbyPhase.PAUSING -> {
                entrant.get().rating(elo);
                broadcast();
            }
            case Ready(boolean ready) when entrant.isPresent()
                    && (phase == LobbyPhase.GATHERING || phase == LobbyPhase.PAUSED) -> {
                entrant.get().ready(ready);
                broadcast();
            }
            case Start _ when gathering.owns(from)
                    && (phase == LobbyPhase.GATHERING || phase == LobbyPhase.PAUSED
                    || (phase == LobbyPhase.OVER && setup.holdsCollections())) -> start(from);
            case Pause _ when gathering.owns(from) && pausable() -> pauseNow();
            case SubmitLineup(var lineup, var pot) when entrant.isPresent() && phase == LobbyPhase.DECKS ->
                    decks.submit(entrant.get(), lineup, pot);
            case PutStake(var stake) when entrant.isPresent() && playing.isPresent() ->
                    playing.get().stake(entrant.get(), stake);
            case RepairDeck(var deck, var list) when entrant.isPresent() && cup.isPresent() ->
                    from.send(new LineupChecked(cup.get().repair(entrant.get(), deck, list)));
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
            case RepairDeck _ when entrant.isPresent() -> from.send(new LineupChecked(List.of(new NotNow())));
            case Rating _, Ready _, Start _, SubmitLineup _, PutStake _, Ban _, Pick _, Again _, Watch _, Pause _
                    when entrant.isPresent() || spectator.isPresent() -> views.show(from::send, entrant);
            default -> from.sendAndClose(new Refused("not now: " + message.getClass().getSimpleName()));
        }
    }

    private static boolean seated(Optional<Member> entrant, Optional<Game> playing) {
        return entrant.isPresent() && playing.isPresent() && entrant.get().peer().map(playing.get()::seats).orElse(false);
    }

    private void welcome(Connection<ClientMessage, ServerMessage> guest, Hello hello) {
        var refusal = endpoint.refusal(hello);
        if (refusal.isPresent()) {
            guest.sendAndClose(new Refused(refusal.get()));
            return;
        }
        var id = hello.identity().id();
        if (hello.watch()) {
            gathering.watch(guest, id);
            views.show(guest::send, Optional.empty());
            return;
        }
        var known = gathering.entrant(id);
        if (known.isPresent()) {
            known.get().connect(guest);
            broadcast();
            launcher.game().ifPresent(host -> host.connected(known.get()));
            return;
        }
        if (gathering.phase() != LobbyPhase.GATHERING) {
            guest.sendAndClose(new Refused("the game has started"));
            return;
        }
        if (gathering.full()) {
            guest.sendAndClose(new Refused("the lobby is full"));
            return;
        }
        gathering.add(new Member(id, hello.identity().name(), guest));
        broadcast();
    }

    private void left(Connection<ClientMessage, ServerMessage> peer) {
        gathering.stopWatching(peer)
                .ifPresent(spectator -> launcher.game().ifPresent(host -> host.left(spectator.peer())));
        gathering.entrantOf(peer).ifPresent(entrant -> {
            if (gathering.phase() == LobbyPhase.GATHERING) {
                gathering.remove(entrant);
            } else {
                entrant.disconnect().ifPresent(gone -> launcher.game().ifPresent(host -> host.left(gone)));
            }
            broadcast();
        });
        closeIfEmpty();
    }

    /// When nobody is connected, closes the lobby after the grace unless somebody came in between.
    private void closeIfEmpty() {
        if (gathering.connected()) {
            return;
        }
        emptyClose.cancel();
        emptyClose = thread.later(grace, () -> {
            if (!gathering.connected()) {
                close();
            }
        });
    }

    // ---------------------------------------------------------------- the game

    private void start(Connection<ClientMessage, ServerMessage> by) {
        if (!gathering.startable()) {
            by.send(views.lobby(gathering.entrantOf(by)));
            return;
        }
        if (gathering.phase() == LobbyPhase.PAUSED) {
            launcher.resume(resumable.orElseThrow(), pool);
            broadcast();
        } else if (gathering.phase() == LobbyPhase.OVER) {
            if (pauseRequested) {
                paused = new CompletableFuture<>();
                pauseRequested = false;
            }
            decks.open(launcher.finishedCup().holdings().orElseThrow());
        } else {
            decks.open();
        }
    }

    /// The owner pauses the Cup: everyone sees it pausing; once its Series have stopped it is saved, everyone hears
    /// it, and the lobby closes.
    private void pauseNow() {
        if (gathering.phase() == LobbyPhase.PAUSING) {
            return;
        }
        pauseRequested = true;
        var savedGame = paused;
        gathering.phase(LobbyPhase.PAUSING);
        broadcast();
        launcher.pause().whenComplete((cup, error) -> thread.post(() -> {
            if (error != null) {
                savedGame.completeExceptionally(error);
                return;
            }
            var game = new SavedGame(id, setup, owner, gathering.entrants().stream()
                    .map(member -> new SavedGame.Person(member.id(), member.name(), member.rating(),
                            SavedGame.Deck.of(member.lineup().orElseThrow()))).toList(),
                    gathering.characters().stream().map(CharacterProfile::id).toList(), cup);
            Optional<String> name;
            try {
                name = store.map(found -> found.save(game));
            } catch (GameStoreException e) {
                gathering.phase(LobbyPhase.PAUSED);
                broadcast();
                savedGame.completeExceptionally(e);
                return;
            }
            gathering.phase(LobbyPhase.PAUSED);
            broadcast();
            var farewell = new Paused(name);
            gathering.entrants().forEach(member -> member.farewell(farewell));
            gathering.spectators().forEach(spectator -> spectator.sendAndClose(farewell));
            savedGame.complete(game);
            closeAfterPause();
        }));
    }

    /// Whether a Cup is under way, or already pausing.
    private boolean pausable() {
        var phase = gathering.phase();
        return (phase == LobbyPhase.PLAYING || phase == LobbyPhase.PAUSING)
                && launcher.cup().filter(cup -> !cup.result().isDone()).isPresent();
    }

    /// The game is saved: the lobby stops taking anyone and ends, its connections closing after their last message.
    private void closeAfterPause() {
        acceptor.close();
        launcher.fail(new IllegalStateException("the game was paused"));
        emptyClose.cancel();
        thread.close();
        workers.shutdownNow();
        closed.complete(null);
    }

    /// `entrant` asks for another Series; when both have, it begins, with the same Lineups if both
    /// want them, else after a new Deck phase.
    private void again(Member entrant, boolean sameDecks) {
        entrant.again(Optional.of(sameDecks));
        var entrants = gathering.entrants();
        if (entrants.stream().allMatch(each -> each.again().isPresent())) {
            if (entrants.stream().allMatch(each -> each.again().orElseThrow())) {
                launcher.play(Optional.empty());
            } else {
                decks.open();
            }
        } else {
            broadcast();
        }
    }

    private void broadcast() {
        views.broadcast();
    }

    private void broke(RuntimeException e) {
        launcher.abandon(e);
        launcher.fail(e);
        acceptor.close();
        gathering.dropAll();
    }

    /// Sets the lobby up, then binds it.
    public static final class Builder {

        private final GameSetup setup;
        private final Engine engine;
        private final DeckPool pool;
        private final RuleSet rules;
        private final UUID owner;
        private Endpoint endpoint = Endpoint.LOOPBACK;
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
        private List<CardDef> collectible = List.of();
        private Optional<GameStore> store = Optional.empty();
        private Optional<SavedGame> saved = Optional.empty();

        private Builder(GameSetup setup, Engine engine, DeckPool pool, RuleSet rules, UUID owner) {
            this.setup = Objects.requireNonNull(setup, "setup");
            this.engine = Objects.requireNonNull(engine, "engine");
            this.pool = Objects.requireNonNull(pool, "pool");
            this.rules = Objects.requireNonNull(rules, "rules");
            this.owner = Objects.requireNonNull(owner, "owner");
        }

        /// Plain TCP unless set.
        public Builder transport(Transport transport) {
            endpoint = endpoint.withTransport(transport);
            return this;
        }

        /// The loopback address on a free port unless set.
        public Builder address(InetSocketAddress address) {
            endpoint = endpoint.withAddress(address);
            return this;
        }

        /// The host the code tells others, when it is not the bound address: a LAN address, or the
        /// router's for a forwarded port. The port is the one the lobby bound.
        public Builder shared(InetAddress host) {
            endpoint = endpoint.withShared(host);
            return this;
        }

        /// The host's [CardFingerprint]; a client with other cards is refused.
        public Builder cards(String fingerprint) {
            endpoint = endpoint.withCards(fingerprint);
            return this;
        }

        /// The transport, address, shared host and card fingerprint at once, in place of each set before.
        public Builder endpoint(Endpoint value) {
            endpoint = Objects.requireNonNull(value, "value");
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

        /// The cards that may be in a deck, from which a `run`'s Characters' Unbound pools come (ADR 0231); a
        /// `run` needs them.
        public Builder collectible(List<CardDef> cards) {
            collectible = List.copyOf(cards);
            return this;
        }

        /// Where a pause keeps the game (ADR 0232); a pause without one only completes [LobbyServer#paused].
        public Builder store(GameStore value) {
            store = Optional.of(value);
            return this;
        }

        /// Binds the lobby and starts accepting.
        ///
        /// @throws IllegalStateException for a `run` without the collectible cards
        public LobbyServer start() throws IOException {
            endpoint.fingerprint(); // throws when none was set
            if (setup.holdsCollections() && collectible.isEmpty()) {
                throw new IllegalStateException("a run needs the cards that may be in a deck");
            }
            return new LobbyServer(this);
        }
    }
}
