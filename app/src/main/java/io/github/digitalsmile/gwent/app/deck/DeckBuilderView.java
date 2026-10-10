package io.github.digitalsmile.gwent.app.deck;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.form.textinput.TextInput;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.profile.browse.CardOrder;
import io.github.digitalsmile.gwent.profile.browse.CardQuery;
import io.github.digitalsmile.gwent.profile.deck.DeckBuilder;
import io.github.digitalsmile.gwent.profile.deck.DeckEntry;
import io.github.digitalsmile.gwent.profile.deck.Refusal;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.deck.ShelfCard;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/// The deck builder screen (M7 slice 3, ADR 0077; design system 9.3): the collection grid at the
/// left, the deck at the right.
///
/// - The grid shows a page of [CardGrid#PAGE] cards the deck may take, each its portrait with its
///   printed numbers, its name, and its copies in the deck of those that may be used; a card that
///   cannot be added now is dimmed, and pressing it says why. Above it the filters: the type (one of
///   all, units, specials, artifacts), the color and the cost (each pressed again to let every card
///   through), and the search; under it the pages.
/// - The deck: its name, the leader and the stratagem (stepped through with ◀ ▶), the provision
///   meter, the unit and card counts, the validation line, and the cards, dearest first, each
///   pressed to take a copy out. Save and Cancel at the bottom.
///
/// Placed by `home.css`.
public final class DeckBuilderView {

    public static final String ROOT = "builder";
    public static final String GRID = "builder-grid";
    public static final String DECK = "builder-deck";
    public static final String NAME = "builder-name";
    public static final String SEARCH = "builder-search";
    public static final String LEADER = "builder-leader";
    public static final String STRATAGEM = "builder-stratagem";
    public static final String PROVISIONS = "builder-provisions";
    public static final String UNITS = "builder-units";
    public static final String CARDS = "builder-cards";
    public static final String VALIDATION = "builder-validation";
    public static final String REFUSAL = "builder-refusal";
    public static final String PAGE = "builder-page";
    public static final String PREVIOUS = "builder-previous";
    public static final String NEXT = "builder-next";
    public static final String SAVE = "builder-save";
    public static final String DISCARD = "builder-discard";
    public static final String NAME_PROBLEM = "builder-name-problem";

    /// The cost filter's ranges: any, cheap, middling, dear.
    static final List<int[]> COSTS = List.of(new int[]{0, Integer.MAX_VALUE}, new int[]{0, 5}, new int[]{6, 8},
            new int[]{9, Integer.MAX_VALUE});

    private DeckBuilderView() {
    }

    /// What the screen's controls do.
    ///
    /// @param add       adds a copy of a grid card (or says why not)
    /// @param remove    takes a copy of a card id out of the deck
    /// @param page      shows a page of the grid
    /// @param query     filters the grid
    /// @param search    searches the grid for the text typed
    /// @param leader    steps through the leaders
    /// @param stratagem steps through the stratagems
    /// @param rename    the name typed
    /// @param save      keeps the deck
    /// @param discard   leaves without keeping
    public record Actions(Consumer<CardDef> add, IntConsumer remove, IntConsumer page, Consumer<CardQuery> query,
                          Consumer<String> search, IntConsumer leader, IntConsumer stratagem, Consumer<String> rename,
                          Runnable save, Runnable discard) {

        public Actions {
            Objects.requireNonNull(add, "add");
            Objects.requireNonNull(remove, "remove");
            Objects.requireNonNull(page, "page");
            Objects.requireNonNull(query, "query");
            Objects.requireNonNull(search, "search");
            Objects.requireNonNull(leader, "leader");
            Objects.requireNonNull(stratagem, "stratagem");
            Objects.requireNonNull(rename, "rename");
            Objects.requireNonNull(save, "save");
            Objects.requireNonNull(discard, "discard");
        }
    }

    /// The id of the grid's card `index` on the page shown, from 0.
    public static String cardId(int index) {
        return "builder-card-" + index;
    }

    /// The id of the deck's line of `cardId`.
    public static String entryId(int cardId) {
        return "builder-entry-" + cardId;
    }

    /// The id of a filter button.
    public static String filterId(String filter, int option) {
        return "builder-filter-" + filter + "-" + option;
    }

    /// The screen for `editor`.
    ///
    /// @param names       the cards' names in the player's language
    /// @param portraits   a card's portrait once composed; empty while it is on its way or without art
    /// @param nameProblem whether the last save was refused for the name
    public static Widget of(DeckEditor editor, Texts texts, IntFunction<String> names,
                            Function<CardDef, Optional<Image>> portraits, LabelInks inks, Actions actions,
                            boolean nameProblem) {
        var grid = new Column(grid(editor, texts, names, portraits, inks, actions), Attributes.NONE.id(GRID));
        var deck = new Column(deck(editor, texts, names, actions, nameProblem), Attributes.NONE.id(DECK));
        return new Row(List.of(grid, deck), Attributes.NONE.id(ROOT));
    }

    private static List<Widget> grid(DeckEditor editor, Texts texts, IntFunction<String> names,
                                     Function<CardDef, Optional<Image>> portraits, LabelInks inks, Actions actions) {
        var lines = new ArrayList<Widget>();
        var query = editor.query();
        lines.add(new Row(typeAndColor(query, texts, actions.query()), Attributes.NONE.classes("builder-filters")));
        var second = new ArrayList<Widget>();
        second.add(new TextInput(editor.search(), actions.search()).placeholder(texts.get(Msg.BUILDER_SEARCH))
                .withAttributes(Attributes.NONE.id(SEARCH).classes("builder-search")));
        second.addAll(costs(query, actions.query()));
        lines.add(new Row(second, Attributes.NONE.classes("builder-filters")));
        var cards = editor.pageCards(names);
        if (cards.isEmpty()) {
            lines.add(new Text(texts.get(Msg.BUILDER_EMPTY), Attributes.NONE.classes("builder-note")));
        }
        var rows = new ArrayList<Widget>();
        for (int from = 0; from < cards.size(); from += CardGrid.PER_ROW) {
            var row = new ArrayList<Widget>();
            for (int index = from; index < Math.min(cards.size(), from + CardGrid.PER_ROW); index++) {
                row.add(card(cards.get(index), names, portraits, inks, actions, cardId(index)));
            }
            rows.add(new Row(row, Attributes.NONE.classes("builder-row")));
        }
        lines.add(new Column(rows, Attributes.NONE.classes("builder-cards")));
        editor.rejected().ifPresent(rejected -> lines.add(new Text(refusal(rejected, editor, texts, names),
                Attributes.NONE.id(REFUSAL).classes("builder-warning"))));
        lines.add(pager(editor.page(), editor.pages(names), texts, actions.page()));
        return lines;
    }

    /// A filter's button, pressed while `on`.
    static Widget filter(String filter, int option, String label, boolean on, Runnable press) {
        return new Button(label, press).withAttributes(Attributes.NONE.id(filterId(filter, option))
                .classes(on ? "primary" : "outlined"));
    }

    /// The type filters (one of all, units, specials, artifacts) and, after a divider, the color
    /// filters, each pressed again to let every color through.
    static List<Widget> typeAndColor(CardQuery query, Texts texts, Consumer<CardQuery> filter) {
        var buttons = new ArrayList<Widget>();
        var types = List.<Set<CardType>>of(Set.of(), Set.of(CardType.UNIT), Set.of(CardType.SPECIAL),
                Set.of(CardType.ARTIFACT));
        var labels = List.of(Msg.BUILDER_ALL, Msg.BUILDER_UNITS_ONLY, Msg.BUILDER_SPECIALS_ONLY,
                Msg.BUILDER_ARTIFACTS_ONLY);
        for (int i = 0; i < types.size(); i++) {
            var type = types.get(i);
            buttons.add(filter("type", i, texts.get(labels.get(i)), query.types().equals(type),
                    () -> filter.accept(query.withTypes(type))));
        }
        buttons.add(new Text("·", Attributes.NONE.classes("builder-divider")));
        var colors = List.of(CardColor.GOLD, CardColor.BRONZE);
        for (int i = 0; i < colors.size(); i++) {
            var color = Set.of(colors.get(i));
            boolean on = query.colors().equals(color);
            buttons.add(filter("color", i + 1, texts.get(Texts.color(colors.get(i))), on,
                    () -> filter.accept(query.withColors(on ? Set.of() : color))));
        }
        return buttons;
    }

    /// A divider and the cost filters, each pressed again to let every cost through.
    static List<Widget> costs(CardQuery query, Consumer<CardQuery> filter) {
        var buttons = new ArrayList<Widget>();
        buttons.add(new Text("·", Attributes.NONE.classes("builder-divider")));
        var any = COSTS.getFirst();
        for (int i = 1; i < COSTS.size(); i++) {
            var range = COSTS.get(i);
            boolean on = query.minProvision() == range[0] && query.maxProvision() == range[1];
            var label = range[1] == Integer.MAX_VALUE ? range[0] + "+" : range[0] + "–" + range[1];
            buttons.add(filter("cost", i, label, on, () -> filter.accept(on
                    ? query.withProvisions(any[0], any[1]) : query.withProvisions(range[0], range[1]))));
        }
        return buttons;
    }

    /// ◀ "Page 1 of 2" ▶.
    static Widget pager(int page, int pages, Texts texts, IntConsumer turn) {
        return new Row(List.of(
                new Button("◀", () -> turn.accept(page - 1)).disabled(page == 0)
                        .withAttributes(Attributes.NONE.id(PREVIOUS)),
                new Text(texts.get(Msg.BUILDER_PAGE, page + 1, pages), Attributes.NONE.id(PAGE)),
                new Button("▶", () -> turn.accept(page + 1)).disabled(page + 1 >= pages)
                        .withAttributes(Attributes.NONE.id(NEXT))),
                Attributes.NONE.classes("builder-pager"));
    }

    private static Widget card(ShelfCard card, IntFunction<String> names, Function<CardDef, Optional<Image>> portraits,
                               LabelInks inks, Actions actions, String id) {
        var def = card.card();
        var face = new Canvas(new InspectView.Portrait(portraits.apply(def), Inspector.printed(def), inks), null,
                Attributes.NONE.classes("builder-face"));
        var name = new Text(names.apply(def.id()), Attributes.NONE.classes("builder-card-name"));
        var count = new Text(card.inDeck() + "/" + card.owned() + " · " + def.provision(),
                Attributes.NONE.classes("builder-card-count"));
        return new Pressable(names.apply(def.id()), () -> actions.add().accept(def), false, List.of(face, name, count),
                Attributes.NONE.id(id).classes(card.addable() ? "builder-card" : "builder-card-off"));
    }

    private static List<Widget> deck(DeckEditor editor, Texts texts, IntFunction<String> names, Actions actions,
                                     boolean nameProblem) {
        var draft = editor.draft();
        var summary = editor.summary();
        var lines = new ArrayList<Widget>();
        lines.add(new TextInput(draft.name(), actions.rename()).maxLength(SavedDeck.MAX_NAME)
                .placeholder(texts.get(Msg.BUILDER_NAME))
                .withAttributes(Attributes.NONE.id(NAME).classes("builder-name")));
        if (nameProblem) {
            lines.add(new Text(texts.get(Msg.BUILDER_BAD_NAME, SavedDeck.MAX_NAME),
                    Attributes.NONE.id(NAME_PROBLEM).classes("builder-warning")));
        }
        lines.add(stepper(LEADER, texts.get(Msg.BUILDER_LEADER, names.apply(draft.leader().id())), actions.leader()));
        lines.add(stepper(STRATAGEM, texts.get(Msg.BUILDER_STRATAGEM, names.apply(draft.stratagem().id())),
                actions.stratagem()));
        var rules = editor.builder();
        lines.add(new Text(texts.get(Msg.BUILDER_PROVISIONS, summary.provisions(), summary.limit()),
                Attributes.NONE.id(PROVISIONS).classes(summary.provisionsLeft() < 0 ? "builder-warning" : "builder-meter")));
        lines.add(new Row(List.of(
                new Text(texts.get(Msg.BUILDER_UNITS, summary.units(), minUnits(rules)), Attributes.NONE.id(UNITS)
                        .classes("builder-count")),
                new Text(texts.get(Msg.BUILDER_CARDS, summary.cards(), DeckBuilder.MAX_CARDS), Attributes.NONE.id(CARDS)
                        .classes("builder-count"))),
                Attributes.NONE.classes("builder-counts")));
        lines.add(new Text(summary.legal() ? texts.get(Msg.DECK_LEGAL)
                : DeckTexts.violation(summary.violations().getFirst(), texts, names),
                Attributes.NONE.id(VALIDATION).classes(summary.legal() ? "builder-good" : "builder-warning")));
        var entries = new ArrayList<Widget>();
        var sorted = new ArrayList<>(draft.entries());
        sorted.sort(Comparator.comparing(DeckEntry::card, CardOrder.byCost(names)));
        for (var entry : sorted) {
            entries.add(entry(entry, names, actions));
        }
        if (entries.isEmpty()) {
            entries.add(new Text(texts.get(Msg.BUILDER_DECK_EMPTY), Attributes.NONE.classes("builder-note")));
        }
        lines.add(new Scroll(entries, ScrollAxis.VERTICAL, Attributes.NONE.classes("builder-entries")));
        lines.add(new Text(texts.get(Msg.BUILDER_HINT), Attributes.NONE.classes("builder-note")));
        lines.add(new Row(List.of(
                new Button(texts.get(Msg.BUILDER_SAVE), actions.save())
                        .withAttributes(Attributes.NONE.id(SAVE).classes("primary")),
                new Button(texts.get(Msg.BUILDER_DISCARD), actions.discard())
                        .withAttributes(Attributes.NONE.id(DISCARD))),
                Attributes.NONE.classes("builder-buttons")));
        return lines;
    }

    private static Widget stepper(String id, String label, IntConsumer step) {
        return new Row(List.of(
                new Button("◀", () -> step.accept(-1)).withAttributes(Attributes.NONE.id(id + "-previous")),
                new Text(label, Attributes.NONE.id(id).classes("builder-slot")),
                new Button("▶", () -> step.accept(1)).withAttributes(Attributes.NONE.id(id + "-next"))),
                Attributes.NONE.classes("builder-stepper"));
    }

    private static Widget entry(DeckEntry entry, IntFunction<String> names, Actions actions) {
        var card = entry.card();
        var label = (entry.copies() > 1 ? "×" + entry.copies() + "  " : "") + names.apply(card.id());
        return new Pressable(names.apply(card.id()), () -> actions.remove().accept(card.id()), false, List.of(
                new Text(String.valueOf(card.provision()), Attributes.NONE.classes("builder-entry-cost")),
                new Text(label, Attributes.NONE.classes("builder-entry-name"))),
                Attributes.NONE.id(entryId(card.id())).classes(card.color() == CardColor.GOLD
                        ? "builder-entry-gold" : "builder-entry"));
    }

    private static int minUnits(DeckBuilder builder) {
        return builder.rules().minUnits();
    }

    /// Why the last card pressed was not added, in words.
    static String refusal(DeckEditor.Rejection rejected, DeckEditor editor, Texts texts, IntFunction<String> names) {
        var name = names.apply(rejected.card().id());
        return switch (rejected.reason()) {
            case Refusal.NOT_COLLECTIBLE -> texts.get(Msg.REFUSAL_NOT_COLLECTIBLE, name);
            case Refusal.WRONG_SLOT -> texts.get(Msg.REFUSAL_WRONG_SLOT, name);
            case Refusal.OTHER_FACTION -> texts.get(Msg.REFUSAL_OTHER_FACTION, name);
            case Refusal.NOT_OWNED -> texts.get(Msg.REFUSAL_NOT_OWNED, name);
            case Refusal.NO_COPIES_LEFT -> texts.get(Msg.REFUSAL_NO_COPIES_LEFT, name);
            case Refusal.DECK_FULL -> texts.get(Msg.REFUSAL_DECK_FULL, DeckBuilder.MAX_CARDS);
            case Refusal.TOO_MANY_OFF_FACTION -> texts.get(Msg.REFUSAL_TOO_MANY_OFF_FACTION, OffFaction.LIMIT);
            case Refusal.NO_PROVISIONS -> texts.get(Msg.REFUSAL_NO_PROVISIONS, name,
                    editor.builder().cost(rejected.card(), editor.draft().faction()),
                    Math.max(0, editor.summary().provisionsLeft()));
        };
    }
}
