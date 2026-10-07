package io.github.digitalsmile.gwent.app.home;

import io.github.digitalsmile.gwent.app.deck.DeckEditor;
import io.github.digitalsmile.gwent.app.deck.DeckKind;
import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.browse.Catalogue;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.deck.DeckBuilder;
import io.github.digitalsmile.gwent.profile.deck.Opened;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.deck.SavedDecks;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.Loaded.Missing;
import io.github.digitalsmile.gwent.profile.store.Loaded.Unreadable;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.profile.store.ProfileStoreException;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/// The main menu's model (ADR 0076), without widgets: the profile loaded from its store, the first
/// run's starter deck, the deck list's edits and the deck a match is played with; the builder's
/// decks of both lists (ADR 0077, ADR 0078) and what free play can play. Every change is
/// saved at once; a save that fails keeps the change for this run and says why in [#problem].
public final class HomeController {

    private static final Logger LOG = LoggerFactory.getLogger(HomeController.class);

    private final ProfileStore store;
    private final CardPool pool;
    private final RuleSet rules;
    private Optional<Profile> profile = Optional.empty();
    private Optional<String> problem = Optional.empty();

    public HomeController(ProfileStore store, CardPool pool, RuleSet rules) {
        this.store = Objects.requireNonNull(store, "store");
        this.pool = Objects.requireNonNull(pool, "pool");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /// Reads the profile and says where the menu opens: the starter choice for a new player, the
    /// main menu, or the unreadable profile's page.
    public Page open() {
        return switch (store.load()) {
            case Missing _ -> new Page.Starter();
            case Found(var found) -> {
                profile = Optional.of(found);
                yield new Page.Main();
            }
            case Unreadable(var reason) -> new Page.Unreadable(reason);
        };
    }

    /// Moves the unreadable profile aside; the player chooses a starter deck next.
    ///
    /// @return where the old profile went, for the player
    public String setAside() {
        return store.setAside();
    }

    /// The starter decks a new profile can begin with.
    public List<StarterDeck> starters() {
        return StarterDecks.all();
    }

    /// Begins a new profile with `starter` and saves it.
    public void begin(StarterDeck starter) {
        change(Profile.starting(starter));
    }

    public Optional<Profile> profile() {
        return profile;
    }

    /// Why the last change could not be saved, if it could not.
    public Optional<String> problem() {
        return problem;
    }

    /// Every card there is to collect (ADR 0078).
    public Catalogue catalogue() {
        return new Catalogue(pool);
    }

    /// The builder over the profile's collection.
    public DeckBuilder builder() {
        return builder(DeckKind.COLLECTION);
    }

    /// The builder of `kind`'s decks: over the collection, or over every implemented card.
    public DeckBuilder builder(DeckKind kind) {
        return new DeckBuilder(rules, pool, switch (kind) {
            case COLLECTION -> required().collection();
            case FREE_PLAY -> CardCollection.EVERYTHING;
        });
    }

    /// The decks built from the collection, opened in the builder.
    public List<DeckRow> decks() {
        return decks(DeckKind.COLLECTION);
    }

    /// The decks of `kind`, opened in its builder.
    public List<DeckRow> decks(DeckKind kind) {
        var decks = list(kind);
        var builder = builder(kind);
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

    /// The deck Play uses, if there is one.
    public Optional<DeckRow> selected() {
        return decks().stream().filter(DeckRow::selected).findFirst();
    }

    public void select(int index) {
        changeDecks(DeckKind.COLLECTION, list(DeckKind.COLLECTION).select(index));
    }

    /// Renames the deck at `index`.
    ///
    /// @return false, changing nothing, when `name` is not a deck name ([SavedDeck])
    public boolean rename(int index, String name) {
        var decks = list(DeckKind.COLLECTION);
        SavedDeck renamed;
        try {
            renamed = decks.get(index).withName(name);
        } catch (IllegalArgumentException _) {
            return false;
        }
        changeDecks(DeckKind.COLLECTION, decks.replace(index, renamed));
        return true;
    }

    /// Adds a copy of the deck at `index` called `name`, cut to the longest name, and selects it.
    public void copy(int index, String name) {
        var decks = list(DeckKind.COLLECTION);
        var cut = name.strip().length() > SavedDeck.MAX_NAME ? name.strip().substring(0, SavedDeck.MAX_NAME) : name;
        changeDecks(DeckKind.COLLECTION, decks.add(decks.get(index).withName(cut)));
    }

    /// Whether a deck of the collection may be deleted: not the last one, so that the main menu
    /// always has a deck.
    public boolean deletable() {
        return deletable(DeckKind.COLLECTION);
    }

    /// Whether a deck of `kind` may be deleted: any free-play deck, not the collection's last.
    public boolean deletable(DeckKind kind) {
        return kind == DeckKind.FREE_PLAY || list(kind).size() > 1;
    }

    /// Deletes the collection's deck at `index`, unless it is the last.
    public void delete(int index) {
        delete(DeckKind.COLLECTION, index);
    }

    /// Deletes `kind`'s deck at `index`, when [#deletable(DeckKind)].
    public void delete(DeckKind kind, int index) {
        if (deletable(kind)) {
            changeDecks(kind, list(kind).remove(index));
        }
    }

    /// A new deck of the collection called `name` led by `leader`, in the builder.
    public DeckEditor create(String name, CardDef leader) {
        return create(DeckKind.COLLECTION, name, leader);
    }

    /// A new deck of `kind` called `name` led by `leader`, in the builder.
    public DeckEditor create(DeckKind kind, String name, CardDef leader) {
        var builder = builder(kind);
        return new DeckEditor(builder, kind, builder.start(name, leader), OptionalInt.empty());
    }

    /// The collection's deck at `index` in the builder; empty when its leader can no longer lead.
    public Optional<DeckEditor> edit(int index) {
        return edit(DeckKind.COLLECTION, index);
    }

    /// `kind`'s deck at `index` in the builder; empty when its leader can no longer lead a deck.
    public Optional<DeckEditor> edit(DeckKind kind, int index) {
        var builder = builder(kind);
        return builder.open(list(kind).get(index))
                .map(opened -> new DeckEditor(builder, kind, opened.draft(), OptionalInt.of(index)));
    }

    /// Keeps the editor's deck in its list: in place of the deck it opened, or added and selected.
    ///
    /// @return false, keeping nothing, when its name is not a deck name
    public boolean keep(DeckEditor editor) {
        var saved = editor.saved();
        if (saved.isEmpty()) {
            return false;
        }
        var decks = list(editor.kind());
        var index = editor.index();
        changeDecks(editor.kind(), index.isPresent() ? decks.replace(index.getAsInt(), saved.get())
                : decks.add(saved.get()));
        return true;
    }

    /// The selected deck against its opponent, when it can be played. Until the roster (M8) the
    /// opponent plays the first starter deck of another faction.
    public Optional<MatchDecks> play() {
        return selected().filter(DeckRow::playable).flatMap(row -> row.opened().map(Opened::draft)).map(draft -> {
            var opponent = opponent(draft.faction());
            return new MatchDecks(draft.deck(), draft.name(), opponent.deck(pool), opponent.name());
        });
    }

    /// The starter deck the AI plays against a deck of `faction`.
    public StarterDeck opponent(Faction faction) {
        return starters().stream().filter(starter -> starter.faction() != faction).findFirst()
                .orElse(starters().getFirst());
    }

    /// What free play may pit against each other (ADR 0078): the starter decks, then the playable
    /// free-play decks, then the playable decks of the collection.
    public List<DeckChoice> freePlayChoices() {
        var choices = new ArrayList<DeckChoice>();
        for (var starter : starters()) {
            choices.add(new DeckChoice(starter.name(), starter.faction(), starter.deck(pool), DeckChoice.Origin.STARTER));
        }
        for (var kind : List.of(DeckKind.FREE_PLAY, DeckKind.COLLECTION)) {
            for (var row : decks(kind)) {
                if (row.playable()) {
                    var draft = row.opened().orElseThrow().draft();
                    choices.add(new DeckChoice(draft.name(), draft.faction(), draft.deck(),
                            kind == DeckKind.FREE_PLAY ? DeckChoice.Origin.FREE_PLAY : DeckChoice.Origin.COLLECTION));
                }
            }
        }
        return choices;
    }

    private Profile required() {
        return profile.orElseThrow(() -> new IllegalStateException("no profile yet"));
    }

    private SavedDecks list(DeckKind kind) {
        return switch (kind) {
            case COLLECTION -> required().decks();
            case FREE_PLAY -> required().freePlay();
        };
    }

    private void changeDecks(DeckKind kind, SavedDecks decks) {
        change(switch (kind) {
            case COLLECTION -> required().withDecks(decks);
            case FREE_PLAY -> required().withFreePlay(decks);
        });
    }

    private void change(Profile next) {
        profile = Optional.of(next);
        try {
            store.save(next);
            problem = Optional.empty();
        } catch (ProfileStoreException e) {
            LOG.warn("cannot save the profile: {}", e.getMessage());
            problem = Optional.of(e.getMessage());
        }
    }
}
