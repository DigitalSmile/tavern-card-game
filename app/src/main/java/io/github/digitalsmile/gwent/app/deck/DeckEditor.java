package io.github.digitalsmile.gwent.app.deck;

import io.github.digitalsmile.gwent.profile.browse.CardQuery;
import io.github.digitalsmile.gwent.profile.deck.DeckBuilder;
import io.github.digitalsmile.gwent.profile.deck.DeckDraft;
import io.github.digitalsmile.gwent.profile.deck.DeckSummary;
import io.github.digitalsmile.gwent.profile.deck.Edit;
import io.github.digitalsmile.gwent.profile.deck.Edit.Done;
import io.github.digitalsmile.gwent.profile.deck.Refusal;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.deck.ShelfCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntFunction;

/// The deck builder screen's model (M7 slice 3, ADR 0077), without widgets: one draft being edited
/// with the [DeckBuilder]'s rules, the grid's filters and page ([CardGrid]), and what the last
/// refused card was.
///
/// @see DeckBuilderView
public final class DeckEditor {

    /// A card the builder would not take, and why.
    public record Rejection(CardDef card, Refusal reason) {
        public Rejection {
            Objects.requireNonNull(card, "card");
            Objects.requireNonNull(reason, "reason");
        }
    }

    private final DeckBuilder builder;
    private final DeckKind kind;
    private final OptionalInt index;
    private final DeckDraft initial;
    private DeckDraft draft;
    private final CardGrid grid = new CardGrid(CardQuery.ALL);
    private Optional<Rejection> rejected = Optional.empty();

    /// A deck of the collection.
    ///
    /// @param index the saved deck's place in the profile's list; empty for a new deck
    public DeckEditor(DeckBuilder builder, DeckDraft draft, OptionalInt index) {
        this(builder, DeckKind.COLLECTION, draft, index);
    }

    /// @param kind  which of the profile's lists the deck goes to
    /// @param index the saved deck's place in that list; empty for a new deck
    public DeckEditor(DeckBuilder builder, DeckKind kind, DeckDraft draft, OptionalInt index) {
        this.builder = Objects.requireNonNull(builder, "builder");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.draft = Objects.requireNonNull(draft, "draft");
        this.initial = draft;
        this.index = Objects.requireNonNull(index, "index");
    }

    public DeckBuilder builder() {
        return builder;
    }

    public DeckKind kind() {
        return kind;
    }

    /// Where the deck goes when kept: in place of the saved deck at the index, or added.
    public OptionalInt index() {
        return index;
    }

    public DeckDraft draft() {
        return draft;
    }

    /// Whether anything changed since the editor opened.
    public boolean changed() {
        return !draft.equals(initial);
    }

    public DeckSummary summary() {
        return builder.summary(draft);
    }

    public CardQuery query() {
        return grid.query();
    }

    /// Filters the grid by `value`, from its first page.
    public void query(CardQuery value) {
        grid.query(value);
    }

    /// The search as typed.
    public String search() {
        return grid.search();
    }

    /// Searches names and categories for `typed`, from the grid's first page.
    public void search(String typed) {
        grid.search(typed);
    }

    /// The whole grid: the owned cards the deck may take that pass the filters, dearest first.
    public List<ShelfCard> shelf(IntFunction<String> names) {
        return builder.shelf(draft, grid.query(), names);
    }

    /// Pages of the grid, at least one.
    public int pages(IntFunction<String> names) {
        return CardGrid.pages(shelf(names).size());
    }

    /// The page shown, from 0.
    public int page() {
        return grid.page();
    }

    /// Shows page `value`, kept within the grid.
    public void page(int value, IntFunction<String> names) {
        grid.page(value, shelf(names).size());
    }

    /// The cards of the page shown.
    public List<ShelfCard> pageCards(IntFunction<String> names) {
        return grid.slice(shelf(names));
    }

    /// The last card refused, until the next edit.
    public Optional<Rejection> rejected() {
        return rejected;
    }

    /// Adds one copy of `card`, unless the builder refuses it.
    public Edit add(CardDef card) {
        var edit = builder.add(draft, card);
        apply(edit, card);
        return edit;
    }

    /// Takes one copy of `cardId` out.
    public void remove(int cardId) {
        draft = draft.minus(cardId);
        rejected = Optional.empty();
    }

    /// The leader `step` places on in the faction's list, going round.
    public void cycleLeader(int step) {
        var leaders = builder.leaders(draft.faction());
        var next = leaders.get(Math.floorMod(leaders.indexOf(draft.leader()) + step, leaders.size()));
        apply(builder.leader(draft, next), next);
    }

    /// The stratagem `step` places on in the faction's list, going round.
    public void cycleStratagem(int step) {
        var stratagems = builder.stratagems(draft.faction());
        var next = stratagems.get(Math.floorMod(stratagems.indexOf(draft.stratagem()) + step, stratagems.size()));
        apply(builder.stratagem(draft, next), next);
    }

    /// Renames the draft; the name is checked when the deck is kept.
    public void rename(String name) {
        draft = draft.withName(Objects.requireNonNull(name, "name"));
    }

    /// The deck to keep, or empty when its name is not a deck name ([SavedDeck]).
    public Optional<SavedDeck> saved() {
        try {
            return Optional.of(draft.save());
        } catch (IllegalArgumentException _) {
            return Optional.empty();
        }
    }

    private void apply(Edit edit, CardDef card) {
        switch (edit) {
            case Done(var next) -> {
                draft = next;
                rejected = Optional.empty();
            }
            case Edit.Refused(var reason) -> rejected = Optional.of(new Rejection(card, reason));
        }
    }
}
