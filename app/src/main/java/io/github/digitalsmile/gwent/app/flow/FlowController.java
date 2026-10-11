package io.github.digitalsmile.gwent.app.flow;

import io.github.digitalsmile.gwent.app.deck.DeckEditor;
import io.github.digitalsmile.gwent.app.tournament.ModernSource;
import io.github.digitalsmile.gwent.app.random.RandomGameSetup;
import io.github.digitalsmile.gwent.app.random.RandomGameStart;
import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.pool.PoolEntry;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.deck.DeckBuilder;
import io.github.digitalsmile.gwent.profile.deck.DeckDraft;
import io.github.digitalsmile.gwent.profile.deck.Opened;
import io.github.digitalsmile.gwent.profile.deck.SavedDecks;
import io.github.digitalsmile.gwent.profile.random.Roll;
import io.github.digitalsmile.gwent.profile.random.Roller;
import io.github.digitalsmile.gwent.profile.record.Record;
import io.github.digitalsmile.gwent.profile.save.SavedGame;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.Loaded.Missing;
import io.github.digitalsmile.gwent.profile.store.Loaded.Unreadable;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.profile.store.ProfileStoreException;
import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.StarterPool;
import io.github.digitalsmile.gwent.roster.build.search.SearchSettings;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.run.RunServices;
import io.github.digitalsmile.gwent.tournament.run.RunSession;
import io.github.digitalsmile.gwent.tournament.run.store.RunStore;
import io.github.digitalsmile.gwent.tournament.run.store.RunStoreException;
import io.github.digitalsmile.gwent.rules.replay.ReplayRunner;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ExecutorService;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;

/// The game's flow outside a match (ADR 0096; ADR 0076 before it), without widgets: the profile
/// loaded from its store, and free play, the sandbox under New game: its decks (ADR 0078) and what
/// it can pit against each other. A missing profile is an [Profile#empty()] one, written with the
/// first change. Every change is saved at once; a save that fails keeps the change for this run and
/// says why in [#problem].
public final class FlowController {

    private static final Logger LOG = LoggerFactory.getLogger(FlowController.class);

    private final ProfileStore store;
    private final CardPool pool;
    private final RuleSet rules;
    /// The Tournament Run's file (ADR 0169), and the background Characters' effort: 1 in the game.
    private RunStore runs = RunStore.inMemory();
    private double effort = 1;
    /// How hard the Characters' Deck builder tests its swaps in a Modern Run (ADR 0187).
    private SearchSettings search = SearchSettings.STANDARD;
    private Optional<String> runProblem = Optional.empty();
    private Optional<Profile> profile = Optional.empty();
    private Optional<String> problem = Optional.empty();
    private Optional<String> broken = Optional.empty();

    public FlowController(ProfileStore store, CardPool pool, RuleSet rules) {
        this.store = Objects.requireNonNull(store, "store");
        this.pool = Objects.requireNonNull(pool, "pool");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /// This flow keeping its Tournament Run in `value`, the background Characters thinking at `factor`
    /// times their iterations (tests play them faster).
    public FlowController withRuns(RunStore value, double factor) {
        runs = Objects.requireNonNull(value, "value");
        effort = factor;
        return this;
    }

    /// This flow's Characters testing their decks' swaps by `value` in a Modern Run (tests search less, or not).
    public FlowController withSearch(SearchSettings value) {
        search = Objects.requireNonNull(value, "value");
        return this;
    }

    /// The Tournament Run under way, if there is one; none, and why in [#runProblem], when its file
    /// cannot be read.
    public Optional<Run> run() {
        try {
            runProblem = Optional.empty();
            return runs.load();
        } catch (RunStoreException e) {
            LOG.warn("{}", e.getMessage());
            runProblem = Optional.of(e.getMessage());
            return Optional.empty();
        }
    }

    /// Why the Run's file could not be read, if it could not.
    public Optional<String> runProblem() {
        return runProblem;
    }

    /// Gives the Run under way up: its file is deleted, nothing of it is booked on the ladders.
    public void giveUpRun() {
        runs.delete();
    }

    /// What a Tournament Run works with (ADR 0168).
    public RunServices services() {
        return new RunServices(new Engine(ScriptRegistry.standard(), pool), Roster.standard(), DeckPool.standard(),
                Calibration.standard(), effort, store, runs, pool.collectible().map(PoolEntry::def).toList(), search);
    }

    /// A session of `run`, its Cup's other Series on `executor` (ADR 0168).
    public RunSession session(Run run, ExecutorService executor) {
        return new RunSession(run, services(), executor);
    }

    /// Where the player's Modern decks come from (ADR 0184): for a new Run (`run` empty) the Starter pool at a
    /// person's starting allowance, else the Run's Collection at the player's allowance.
    public ModernSource modernSource(Optional<Run> run) {
        var services = services();
        var holdings = run.flatMap(Run::holdings);
        var stock = holdings.map(found -> found.player().collection().all())
                .orElseGet(() -> services.starterPool().stock(rules));
        int allowance = holdings.map(found -> found.player().allowance()).orElseGet(() -> services.allowances().person());
        var starter = holdings.isPresent() ? Optional.<StarterPool>empty() : Optional.of(services.starterPool());
        var unbound = holdings.map(found -> found.player().collection().unbound()).orElse(CardStock.EMPTY);
        return new ModernSource(services.modernDecks(), stock, allowance, services.deckCheck(), starter, unbound);
    }

    /// The deck builder on a Modern Run's `deck`, called `name`: its cards from `source`, under `offFaction` at
    /// the source's allowance (ADR 0184).
    public DeckEditor runDeck(PredefinedDeck deck, ModernSource source, OffFaction offFaction, String name) {
        var builder = new DeckBuilder(rules, pool, CardCollection.of(source.stock().copies()),
                source.rules(offFaction));
        var resolved = deck.deck(pool);
        return new DeckEditor(builder, new DeckDraft(name, resolved.leader(), resolved.stratagem(), resolved.cards()),
                OptionalInt.empty());
    }

    /// Reads the profile and says where the game opens: the main menu, or the unreadable profile's
    /// page.
    public Flow open() {
        return switch (store.load()) {
            case Missing _ -> {
                profile = Optional.of(Profile.empty());
                yield new Flow.Main();
            }
            case Found(var found) -> {
                profile = Optional.of(found);
                yield new Flow.Main();
            }
            case Unreadable(var reason) -> new Flow.Unreadable(reason);
        };
    }

    /// Moves the unreadable profile aside and begins an empty one.
    ///
    /// @return where the old profile went, for the player
    public String setAside() {
        var aside = store.setAside();
        profile = Optional.of(Profile.empty());
        return aside;
    }

    /// The starter decks, which free play offers first.
    public List<StarterDeck> starters() {
        return StarterDecks.all();
    }

    public Optional<Profile> profile() {
        return profile;
    }

    /// Why the last change could not be saved, if it could not.
    public Optional<String> problem() {
        return problem;
    }

    /// The builder of free-play decks: every implemented card.
    public DeckBuilder builder() {
        return new DeckBuilder(rules, pool, CardCollection.EVERYTHING);
    }

    /// The free-play decks, opened in the builder.
    public List<DeckRow> decks() {
        var decks = required().freePlay();
        var builder = builder();
        var rows = new ArrayList<DeckRow>(decks.size());
        for (int i = 0; i < decks.size(); i++) {
            var deck = decks.get(i);
            var opened = builder.open(deck);
            var faction = pool.find(deck.list().leaderId()).map(CardDef::faction);
            rows.add(new DeckRow(i, deck, faction, opened, opened.map(o -> builder.summary(o.draft())),
                    i == decks.selected()));
        }
        return rows;
    }

    /// Deletes the free-play deck at `index`.
    public void delete(int index) {
        changeDecks(required().freePlay().remove(index));
    }

    /// A new free-play deck called `name` led by `leader`, in the builder.
    public DeckEditor create(String name, CardDef leader) {
        var builder = builder();
        return new DeckEditor(builder, builder.start(name, leader), OptionalInt.empty());
    }

    /// The free-play deck at `index` in the builder; empty when its leader can no longer lead a deck.
    public Optional<DeckEditor> edit(int index) {
        var builder = builder();
        return builder.open(required().freePlay().get(index))
                .map(opened -> new DeckEditor(builder, opened.draft(), OptionalInt.of(index)));
    }

    /// Keeps the editor's deck among the free-play decks: in place of the deck it opened, or added.
    ///
    /// @return false, keeping nothing, when its name is not a deck name
    public boolean keep(DeckEditor editor) {
        var saved = editor.saved();
        if (saved.isEmpty()) {
            return false;
        }
        var decks = required().freePlay();
        var index = editor.index();
        changeDecks(index.isPresent() ? decks.replace(index.getAsInt(), saved.get()) : decks.add(saved.get()));
        return true;
    }

    /// What free play may pit against each other (ADR 0078, ADR 0098): the Predefined decks named in
    /// the language `code`, then the playable free-play decks, then the playable decks a profile of
    /// ADR 0075 built from its collection.
    public List<DeckChoice> freePlayChoices(String code) {
        var choices = new ArrayList<DeckChoice>();
        for (var deck : DeckPool.standard().all()) {
            choices.add(new DeckChoice(deck.name(code), deck.faction(), deck.deck(pool), DeckChoice.Origin.PREDEFINED,
                    Optional.of(deck.id())));
        }
        for (var row : decks()) {
            if (row.playable()) {
                var draft = row.opened().orElseThrow().draft();
                choices.add(new DeckChoice(draft.name(), draft.faction(), draft.deck(), DeckChoice.Origin.FREE_PLAY));
            }
        }
        var collected = new DeckBuilder(rules, pool, required().collection());
        for (var deck : required().decks().decks()) {
            collected.open(deck).map(Opened::draft).filter(draft -> collected.summary(draft).legal())
                    .ifPresent(draft -> choices.add(new DeckChoice(draft.name(), draft.faction(), draft.deck(),
                            DeckChoice.Origin.COLLECTION)));
        }
        return choices;
    }

    /// Reads the profile again: a match booked into it meanwhile (ADR 0101). An unreadable one keeps
    /// what was read before.
    public void reload() {
        if (store.load() instanceof Found(var found)) {
            profile = Optional.of(found);
        }
    }

    /// The Random game's page, rolled for the Record as it is (ADR 0101).
    public RandomGameSetup randomGame(RandomGenerator random) {
        return new RandomGameSetup(new Roller(Roster.standard(), DeckPool.standard()), this::record, random);
    }

    /// `deck` with the card pool's definitions.
    public Deck deck(PredefinedDeck deck) {
        return deck.deck(pool);
    }

    /// The unfinished Random game Save and exit kept, if any (ADR 0102).
    public Optional<SavedGame> save() {
        return required().save();
    }

    /// Why the last saved game could not go on, if it could not.
    public Optional<String> broken() {
        return broken;
    }

    /// Forgets the saved game.
    public void deleteSave() {
        change(current -> current.withSave(Optional.empty()));
    }

    /// Takes the saved game out of the profile to go on with it (ADR 0102): a saved game is played on
    /// once. One whose Character or deck is gone, or whose match no longer replays under these rules,
    /// is dropped, and [#broken] says why.
    public Optional<RandomGameStart> resume() {
        var saved = save();
        if (saved.isEmpty()) {
            return Optional.empty();
        }
        var game = saved.get();
        broken = Optional.empty();
        deleteSave();
        var opponent = Roster.standard().find(game.opponent());
        var deck = DeckPool.standard().find(game.deck());
        if (opponent.isEmpty() || deck.isEmpty()) {
            broken = Optional.of("no " + (opponent.isEmpty() ? "Character " + game.opponent() : "deck " + game.deck()));
            return Optional.empty();
        }
        try {
            new ReplayRunner(new Engine(ScriptRegistry.standard(), pool), pool).run(game.replay());
        } catch (RuntimeException e) {
            LOG.warn("the saved game does not replay: {}", e.getMessage());
            broken = Optional.of(e.getMessage());
            return Optional.empty();
        }
        return Optional.of(new RandomGameStart(new Roll(opponent.get(), deck.get()), game.filters(), game.mode(),
                Optional.of(game.replay())));
    }

    /// The player's Record (ADR 0100): ladders, Ratings and Dossiers.
    public Record record() {
        return required().record();
    }

    /// Forgets what the Character `id` has recorded about the player (game-flow 7.6).
    public void resetDossier(String id) {
        change(current -> current.withRecord(current.record().withoutDossier(id)));
    }

    /// The Characters free play may seat (ADR 0099), in the roster's order.
    public List<CharacterProfile> characters() {
        return Roster.standard().all();
    }

    /// The place among `choices` of the deck `character` plays, if it is there.
    public static OptionalInt deckOf(List<DeckChoice> choices, CharacterProfile character) {
        var id = Optional.of(character.deck().id());
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i).poolId().equals(id)) {
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }

    /// Free play's opponent for `choices.get(yours)`: the first choice of another faction, else the
    /// first.
    public static int opponent(List<DeckChoice> choices, int yours) {
        Faction faction = choices.get(yours).faction();
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i).faction() != faction) {
                return i;
            }
        }
        return 0;
    }

    private Profile required() {
        return profile.orElseThrow(() -> new IllegalStateException("no profile yet"));
    }

    private void changeDecks(SavedDecks decks) {
        change(current -> current.withFreePlay(decks));
    }

    /// Applies `change` to the profile and keeps it: the store changes its own copy (ADR 0100), so a
    /// part this controller does not hold (the settings) is never put back as it was. A change that
    /// cannot be kept stays here and says why.
    private void change(UnaryOperator<Profile> change) {
        try {
            profile = Optional.of(store.update(change));
            problem = Optional.empty();
        } catch (ProfileStoreException e) {
            LOG.warn("cannot save the profile: {}", e.getMessage());
            profile = Optional.of(change.apply(required()));
            problem = Optional.of(e.getMessage());
        }
    }
}
