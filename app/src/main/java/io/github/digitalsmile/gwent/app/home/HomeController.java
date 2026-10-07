package io.github.digitalsmile.gwent.app.home;

import io.github.digitalsmile.gwent.app.deck.DeckEditor;
import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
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
/// run's starter deck, the deck list's edits and the deck a match is played with. Every change is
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

    /// The builder over the profile's collection.
    public DeckBuilder builder() {
        return new DeckBuilder(rules, pool, required().collection());
    }

    /// Every deck of the profile, opened in the builder.
    public List<DeckRow> decks() {
        var decks = required().decks();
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

    /// The deck Play uses, if there is one.
    public Optional<DeckRow> selected() {
        return decks().stream().filter(DeckRow::selected).findFirst();
    }

    public void select(int index) {
        changeDecks(required().decks().select(index));
    }

    /// Renames the deck at `index`.
    ///
    /// @return false, changing nothing, when `name` is not a deck name ([SavedDeck])
    public boolean rename(int index, String name) {
        var decks = required().decks();
        SavedDeck renamed;
        try {
            renamed = decks.get(index).withName(name);
        } catch (IllegalArgumentException _) {
            return false;
        }
        changeDecks(decks.replace(index, renamed));
        return true;
    }

    /// Adds a copy of the deck at `index` called `name`, cut to the longest name, and selects it.
    public void copy(int index, String name) {
        var decks = required().decks();
        var cut = name.strip().length() > SavedDeck.MAX_NAME ? name.strip().substring(0, SavedDeck.MAX_NAME) : name;
        changeDecks(decks.add(decks.get(index).withName(cut)));
    }

    /// Whether a deck may be deleted: not the last one, so that the main menu always has a deck.
    public boolean deletable() {
        return required().decks().size() > 1;
    }

    /// Deletes the deck at `index`, unless it is the last.
    public void delete(int index) {
        if (deletable()) {
            changeDecks(required().decks().remove(index));
        }
    }

    /// A new deck called `name` led by `leader`, in the builder.
    public DeckEditor create(String name, CardDef leader) {
        return new DeckEditor(builder(), builder().start(name, leader), OptionalInt.empty());
    }

    /// The deck at `index` in the builder; empty when its leader can no longer lead a deck.
    public Optional<DeckEditor> edit(int index) {
        var builder = builder();
        return builder.open(required().decks().get(index))
                .map(opened -> new DeckEditor(builder, opened.draft(), OptionalInt.of(index)));
    }

    /// Keeps the editor's deck: in place of the deck it opened, or added and selected.
    ///
    /// @return false, keeping nothing, when its name is not a deck name
    public boolean keep(DeckEditor editor) {
        var saved = editor.saved();
        if (saved.isEmpty()) {
            return false;
        }
        var decks = required().decks();
        var index = editor.index();
        changeDecks(index.isPresent() ? decks.replace(index.getAsInt(), saved.get()) : decks.add(saved.get()));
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

    private Profile required() {
        return profile.orElseThrow(() -> new IllegalStateException("no profile yet"));
    }

    private void changeDecks(SavedDecks decks) {
        change(required().withDecks(decks));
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
