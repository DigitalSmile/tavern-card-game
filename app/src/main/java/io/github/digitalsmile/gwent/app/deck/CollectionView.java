package io.github.digitalsmile.gwent.app.deck;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.form.textinput.TextInput;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.panel.CloseCross;
import io.github.digitalsmile.gwent.profile.browse.CardQuery;
import io.github.digitalsmile.gwent.profile.browse.CollectionCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/// The collection browser (M7 slice 4, ADR 0078; plan section 9, "collection browser"): every card
/// there is to collect, the player's copies under each, the cards not owned dimmed. The filters of
/// the builder ([DeckBuilderView]) with the factions and "Owned only" besides; a press shows nothing
/// more for now. Placed by `home.css`.
public final class CollectionView {

    public static final String ROOT = "collection";
    public static final String OWNED = "collection-owned";
    public static final String BACK = "collection-back";
    public static final String CLOSE = "collection-close";

    private CollectionView() {
    }

    /// What the browser's controls do.
    ///
    /// @param query  filters the grid
    /// @param search searches for the text typed
    /// @param page   shows a page
    /// @param back   returns to the main menu
    public record Actions(Consumer<CardQuery> query, Consumer<String> search, IntConsumer page, Runnable back) {
        public Actions {
            Objects.requireNonNull(query, "query");
            Objects.requireNonNull(search, "search");
            Objects.requireNonNull(page, "page");
            Objects.requireNonNull(back, "back");
        }
    }

    /// The id of the grid's card `index` on the page shown.
    public static String cardId(int index) {
        return "collection-card-" + index;
    }

    public static Widget of(CollectionBrowser browser, Texts texts, IntFunction<String> names,
                            Function<CardDef, Optional<Image>> portraits, LabelInks inks, Actions actions) {
        var lines = new ArrayList<Widget>();
        var query = browser.query();
        lines.add(new Row(List.of(
                new Text(texts.get(Msg.COLLECTION_TITLE), Attributes.NONE.classes("home-title")),
                new Text(texts.get(Msg.COLLECTION_OWNED, browser.owned(), browser.size()),
                        Attributes.NONE.id(OWNED).classes("home-label"))),
                Attributes.NONE.classes("collection-head")));
        var factions = new ArrayList<Widget>();
        factions.add(DeckBuilderView.filter("faction", 0, texts.get(Msg.BUILDER_ALL), query.factions().isEmpty(),
                () -> actions.query().accept(query.withFactions(Set.of()))));
        var all = browser.factions();
        for (int i = 0; i < all.size(); i++) {
            var faction = all.get(i);
            factions.add(DeckBuilderView.filter("faction", i + 1, texts.get(Texts.faction(faction)),
                    query.factions().equals(Set.of(faction)),
                    () -> actions.query().accept(query.withFactions(Set.of(faction)))));
        }
        lines.add(new Row(factions, Attributes.NONE.classes("builder-filters")));
        lines.add(new Row(DeckBuilderView.typeAndColor(query, texts, actions.query()),
                Attributes.NONE.classes("builder-filters")));
        var third = new ArrayList<Widget>();
        third.add(new TextInput(browser.search(), actions.search()).placeholder(texts.get(Msg.BUILDER_SEARCH))
                .withAttributes(Attributes.NONE.id(DeckBuilderView.SEARCH).classes("builder-search")));
        third.addAll(DeckBuilderView.costs(query, actions.query()));
        third.add(new Text("·", Attributes.NONE.classes("builder-divider")));
        third.add(DeckBuilderView.filter("owned", 0, texts.get(Msg.COLLECTION_OWNED_ONLY), query.ownedOnly(),
                () -> actions.query().accept(query.withOwnedOnly(!query.ownedOnly()))));
        lines.add(new Row(third, Attributes.NONE.classes("builder-filters")));
        var cards = browser.pageCards(names);
        if (cards.isEmpty()) {
            lines.add(new Text(texts.get(Msg.BUILDER_EMPTY), Attributes.NONE.classes("builder-note")));
        }
        var rows = new ArrayList<Widget>();
        for (int from = 0; from < cards.size(); from += CardGrid.PER_ROW) {
            var row = new ArrayList<Widget>();
            for (int index = from; index < Math.min(cards.size(), from + CardGrid.PER_ROW); index++) {
                row.add(card(cards.get(index), texts, names, portraits, inks, cardId(index)));
            }
            rows.add(new Row(row, Attributes.NONE.classes("builder-row")));
        }
        lines.add(new Column(rows, Attributes.NONE.classes("builder-cards")));
        lines.add(DeckBuilderView.pager(browser.page(), browser.pages(names), texts, actions.page()));
        lines.add(new Button(texts.get(Msg.DECKS_BACK), actions.back()).withAttributes(Attributes.NONE.id(BACK)));
        lines.add(CloseCross.of(CLOSE, actions.back()));
        return new Column(lines, Attributes.NONE.id(ROOT));
    }

    private static Widget card(CollectionCard card, Texts texts, IntFunction<String> names,
                               Function<CardDef, Optional<Image>> portraits, LabelInks inks, String id) {
        var def = card.card();
        var face = new Canvas(new InspectView.Portrait(portraits.apply(def), Inspector.printed(def), inks), null,
                Attributes.NONE.classes("builder-face"));
        var name = new Text(names.apply(def.id()), Attributes.NONE.classes("builder-card-name"));
        var count = new Text(card.owned() ? "×" + card.copies() : texts.get(Msg.COLLECTION_NOT_OWNED),
                Attributes.NONE.classes("builder-card-count"));
        return new Pressable(names.apply(def.id()), null, false, List.of(face, name, count),
                Attributes.NONE.id(id).classes(card.owned() ? "builder-card" : "builder-card-off"));
    }
}
