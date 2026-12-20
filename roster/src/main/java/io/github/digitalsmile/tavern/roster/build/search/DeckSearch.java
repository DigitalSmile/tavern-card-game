package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.DeckBuilding;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.concurrent.Waiting;
import io.github.digitalsmile.tavern.roster.concurrent.Waiting.Rethrown;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.random.SplitMix;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.function.Function;

/// The Deck builder (AI) of game-flow 3.3 in full (ADR 0187): the greedy pass, then for T3 and up the search
/// pass, then for a T4 that knows the player's deck the tech slots, in the background and seeded.
///
/// - **Seeded**: a rebuild's Matches follow from the Run's seed, the Character, the deck it builds around, the
///   cards it builds from, its deck rules and the player's deck it knows. The same request builds the same deck,
///   whichever thread gets to it and whenever.
/// - **Cached**: each request is built once ([#start]); asking again waits for the same build. The cards a
///   Character builds from stand for game-flow's "Collection version": they change exactly when its Collection
///   or allowance does.
/// - **In the background**: the builds that play Matches run on virtual threads, their Matches on `trials`,
///   threads of low priority by default ([#background]); the greedy pass alone is built at once. Whoever needs a
///   deck waits for it ([#deck]); [#ready] tells whether it would wait.
///
/// The search pass plays the deck and each swap against the gauntlet of [Gauntlet] for one round, and keeps the
/// best swap that raises the win rate by the margin. The tech slots play against a [StandIn] on the player's
/// list, around its leader ability's archetype, for up to the Tier's three rounds of one-card swaps.
public final class DeckSearch implements AutoCloseable {

    /// How a deck is waited for: an interrupted wait is a cancellation, a failed build throws its own failure.
    private static final Waiting WAITING = new Waiting(
            _ -> new CancellationException("the wait for a deck was interrupted"), Rethrown.RUNTIME,
            cause -> new IllegalStateException("the Deck builder failed", cause));

    private final Engine engine;
    private final Roster roster;
    private final DeckPool pool;
    private final CharacterDecks decks;
    private final SearchSettings settings;
    private final long seed;
    private final ExecutorService trials;
    private final ExecutorService builds = Executors.newVirtualThreadPerTaskExecutor();
    private final SearchPass pass;
    private final Map<Key, CompletableFuture<Optional<Deck>>> cache = new ConcurrentHashMap<>();
    private volatile StandIn standIn;

    /// What a Character asks the Deck builder for.
    ///
    /// @param character the Character
    /// @param archetype the deck it builds around: its leader ability, stratagem, ratings and taste
    /// @param stock     the cards it builds from
    /// @param rules     the deck rules it builds under: the `off-faction` value and its allowance
    /// @param against   the player's deck it knows, for the tech slots; none outside the player's Series
    public record Request(CharacterProfile character, PredefinedDeck archetype, CardStock stock, DeckRules rules,
                          Optional<DeckList> against) {

        public Request {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(archetype, "archetype");
            Objects.requireNonNull(stock, "stock");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(against, "against");
        }

        /// A request outside the player's Series: no tech slots.
        public Request(CharacterProfile character, PredefinedDeck archetype, CardStock stock, DeckRules rules) {
            this(character, archetype, stock, rules, Optional.empty());
        }

        /// The request's own seed out of the Run's `seed`. Built of values whose hashes do not change between runs
        /// of the game: strings, numbers and the cards' ids.
        long seed(long seed) {
            long mixed = SplitMix.at(seed, character.id().hashCode());
            mixed = SplitMix.at(mixed, archetype.id().hashCode());
            mixed = SplitMix.at(mixed, stock.copies().hashCode());
            mixed = SplitMix.at(mixed, rules.offFaction().ordinal() * 1_000L + rules.allowance());
            return SplitMix.at(mixed, against.map(DeckList::hashCode).orElse(0));
        }

        private Key key() {
            return new Key(character.id(), archetype.id(), archetype.list(), stock, rules, against);
        }
    }

    private record Key(String character, String archetype, DeckList list, CardStock stock, DeckRules rules,
                       Optional<DeckList> against) {
    }

    /// The Deck builder of a Run seeded `seed`, its Matches on `trials`.
    ///
    /// @param engine   the rules and the cards
    /// @param roster   the Characters the gauntlets come from
    /// @param pool     the deck pool: the archetype of the player's leader ability
    /// @param decks    the greedy pass and the Characters' values
    /// @param settings how hard it tests
    /// @param seed     the Run's seed
    /// @param trials   the threads the Matches run on; closed with the search
    public DeckSearch(Engine engine, Roster roster, DeckPool pool, CharacterDecks decks, SearchSettings settings,
                      long seed, ExecutorService trials) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.pool = Objects.requireNonNull(pool, "pool");
        this.decks = Objects.requireNonNull(decks, "decks");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.seed = seed;
        this.trials = Objects.requireNonNull(trials, "trials");
        this.pass = new SearchPass(new Trials(engine, trials), new SwapProposals(decks.catalog(), decks.rules()),
                settings);
    }

    /// Threads of low priority for the Matches, one fewer than the machine's processors (at least one), that
    /// never keep the game from exiting.
    public static ExecutorService background() {
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        ThreadFactory factory = Thread.ofPlatform().name("deck-search-", 0).daemon(true)
                .priority(Thread.MIN_PRIORITY).factory();
        return Executors.newFixedThreadPool(threads, factory);
    }

    /// How hard it tests.
    public SearchSettings settings() {
        return settings;
    }

    /// Starts building the deck of `request`, unless it is built or being built. A request that plays no Matches
    /// (a Tier without a search, or the search off) is built at once: the greedy pass takes milliseconds.
    public CompletableFuture<Optional<Deck>> start(Request request) {
        return cache.computeIfAbsent(request.key(), _ -> searches(request)
                ? CompletableFuture.supplyAsync(() -> build(request), builds)
                : CompletableFuture.completedFuture(build(request)));
    }

    /// Whether building `request` plays Matches.
    boolean searches(Request request) {
        var building = DeckBuilding.of(request.character().tier());
        return settings.on() && building.builds() && (building.candidates() > 0
                || building.techSlots() > 0 && settings.tech() > 0 && request.against().isPresent());
    }

    /// The deck of `request`, waiting for it: none when the cards make no legal deck.
    ///
    /// @throws CancellationException when the search is closed or the wait interrupted
    public Optional<Deck> deck(Request request) {
        return WAITING.get(start(request));
    }

    /// Whether the deck of `request` is built, so [#deck] would not wait.
    public boolean ready(Request request) {
        var found = cache.get(request.key());
        return found != null && found.isDone();
    }

    /// Stops the Matches; builds under way, and whoever waits for them, fail.
    @Override
    public void close() {
        cache.values().forEach(build -> build.completeExceptionally(new CancellationException("the search is closed")));
        trials.shutdownNow();
        builds.shutdownNow();
    }

    /// The greedy pass, then the search pass and the tech slots as the Character's Tier has them.
    Optional<Deck> build(Request request) {
        var character = request.character();
        var greedy = decks.deck(character, request.archetype(), request.stock(), request.rules());
        var building = DeckBuilding.of(character.tier());
        if (greedy.isEmpty() || !settings.on() || !building.builds()) {
            return greedy;
        }
        long own = request.seed(seed);
        var value = decks.value(character, request.archetype());
        var player = player(character, request.archetype());
        var deck = greedy.get();
        if (building.candidates() > 0) {
            deck = pass.improve(deck, player, request.stock(), request.rules(), value,
                    Gauntlet.of(roster, character, decks.catalog(), settings, own), building.candidates(), true, 1,
                    own).deck();
        }
        if (building.techSlots() > 0 && settings.tech() > 0 && request.against().isPresent()) {
            var known = request.against().get();
            var archetype = pool.archetype(known.leaderId());
            if (archetype.isPresent()) {
                var opponent = standIn().on(archetype.get().withList(known), settings);
                deck = pass.improve(deck, player, request.stock(), request.rules(), value, List.of(opponent),
                        settings.tech(), false, building.techSlots(), SplitMix.at(own, -1)).deck();
            }
        }
        return Optional.of(deck);
    }

    /// The agents of `character` playing a deck built around `archetype`, at the reduced Budget.
    private Function<Deck, AgentFactory> player(CharacterProfile character, PredefinedDeck archetype) {
        double effort = Gauntlet.effort(character, settings);
        return deck -> {
            var played = character.withDeck(archetype.withList(DeckList.of(deck)));
            return (engine, matchSeed) -> played.agent(engine, matchSeed, Dossier.EMPTY, effort, null);
        };
    }

    private StandIn standIn() {
        var found = standIn;
        if (found == null) {
            found = new StandIn(engine.catalog());
            standIn = found;
        }
        return found;
    }
}
