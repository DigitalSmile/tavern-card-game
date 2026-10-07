package io.github.digitalsmile.gwent.app.deck;

import io.github.digitalsmile.gwent.profile.browse.Catalogue;
import io.github.digitalsmile.gwent.profile.browse.CardQuery;
import io.github.digitalsmile.gwent.profile.browse.CollectionCard;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

/// The collection browser's model (M7 slice 4, ADR 0078), without widgets: every card there is to
/// collect with the player's copies, through the grid's filters and pages ([CardGrid]).
public final class CollectionBrowser {

    private final Catalogue catalogue;
    private final CardCollection collection;
    private final CardGrid grid = new CardGrid(CardQuery.ALL);

    public CollectionBrowser(Catalogue catalogue, CardCollection collection) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.collection = Objects.requireNonNull(collection, "collection");
    }

    /// The factions there are cards of, Neutral included.
    public List<Faction> factions() {
        return catalogue.factions();
    }

    /// Different cards owned, of [#size].
    public int owned() {
        return catalogue.owned(collection);
    }

    /// Different cards there are to collect.
    public int size() {
        return catalogue.size();
    }

    public CardQuery query() {
        return grid.query();
    }

    /// Filters by `value`, from the first page.
    public void query(CardQuery value) {
        grid.query(value);
    }

    public String search() {
        return grid.search();
    }

    /// Searches names and categories for `typed`, from the first page.
    public void search(String typed) {
        grid.search(typed);
    }

    /// Every card through the filters: by faction, dearest first.
    public List<CollectionCard> cards(IntFunction<String> names) {
        return catalogue.list(collection, grid.query(), names);
    }

    public int pages(IntFunction<String> names) {
        return CardGrid.pages(cards(names).size());
    }

    public int page() {
        return grid.page();
    }

    /// Shows page `value`, kept within the grid.
    public void page(int value, IntFunction<String> names) {
        grid.page(value, cards(names).size());
    }

    /// The cards of the page shown.
    public List<CollectionCard> pageCards(IntFunction<String> names) {
        return grid.slice(cards(names));
    }
}
