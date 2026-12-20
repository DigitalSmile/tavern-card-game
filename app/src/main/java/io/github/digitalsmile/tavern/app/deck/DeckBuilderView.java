package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.media.view.VideoView;
import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.progressbar.Progress;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.form.textinput.TextInput;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.art.ArtCrop;
import io.github.digitalsmile.tavern.app.art.ArtPanel;
import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.control.ChoiceBar;
import io.github.digitalsmile.tavern.app.control.ChoiceBar.Choice;
import io.github.digitalsmile.tavern.app.i18n.BuilderMsg;
import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.inspect.Inspector;
import io.github.digitalsmile.tavern.app.match.screen.InspectView;
import io.github.digitalsmile.tavern.app.match.screen.LabelInks;
import io.github.digitalsmile.tavern.app.premium.VideoReveal;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Spot;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.profile.browse.CardOrder;
import io.github.digitalsmile.tavern.profile.browse.CardQuery;
import io.github.digitalsmile.tavern.profile.deck.DeckBuilder;
import io.github.digitalsmile.tavern.profile.deck.DeckEntry;
import io.github.digitalsmile.tavern.profile.deck.Refusal;
import io.github.digitalsmile.tavern.profile.deck.SavedDeck;
import io.github.digitalsmile.tavern.profile.deck.ShelfCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/// The deck builder screen (ADR 0077; design system 9.3), laid out as tavern's (ADR 0190): the
/// collection at the left, the deck at the right.
///
/// - Each filter has its caption, the provisions are counted in tavern's bands, and the power has a bar of its
///   own (ADR 0193); the leader's banner and the stratagem pressed, and a deck card right-clicked, show the card
///   whole.
/// - The collection shows a page of the cards the deck may take, as many as the window has room for (ADR 0191),
///   each its portrait with its printed numbers (its premium video under its frame while the pointer is on it), its name, and its copies in the deck as pips, lit for those in it; a card that cannot be added now
///   is dimmed, and pressing it says why. Above it the search and three bars: the type, the color and the cost
///   ([ChoiceBar], each with All); under it the pages between round arrows.
/// - The deck: its leader ability on a banner over its art, stepped through with the arrows beside it, the
///   stratagem, the name, the counts as three plates (cards, units, provisions) and the provisions as a gold bar,
///   the validation line, and the cards, dearest first, each a strip over its art with its cost and its copies,
///   pressed to take a copy out. Save and Cancel at the bottom.
///
/// Placed by `flow.css`.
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
    /// The leader's banner over its art, the provisions' bar and the filters' bars (ADR 0190).
    public static final String LEADER_BANNER = "builder-leader-banner";
    public static final String PROVISIONS_BAR = "builder-provisions-bar";
    public static final String TYPES = "builder-types";
    public static final String COLORS = "builder-colors";
    public static final String COSTS = "builder-costs";
    /// The deck's cards' scroll.
    public static final String ENTRIES = "builder-entries";

    /// The provisions filter's ranges (ADR 0193): any, then tavern's cost bands; a card costs 4 at least.
    static final List<int[]> COST_RANGES = List.of(new int[]{0, Integer.MAX_VALUE}, new int[]{0, 5}, new int[]{6, 7},
            new int[]{8, 9}, new int[]{10, Integer.MAX_VALUE});
    /// The power filter's ranges (ADR 0193): any, then weak, middling and strong units.
    static final List<int[]> POWER_RANGES = List.of(new int[]{0, Integer.MAX_VALUE}, new int[]{0, 3}, new int[]{4, 6},
            new int[]{7, Integer.MAX_VALUE});
    /// The power filter's bar (ADR 0193).
    public static final String POWERS = "builder-powers";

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
    /// @param pointed   the pointer came onto a grid card (ADR 0191)
    /// @param left      the pointer left a grid card, by its id
    /// @param inspect   a grid card was pressed with the secondary button (ADR 0192)
    /// @param spotted   where the last frame painted a grid card, by its id, in the window's coordinates
    public record Actions(Consumer<CardDef> add, IntConsumer remove, IntConsumer page, Consumer<CardQuery> query,
                          Consumer<String> search, IntConsumer leader, IntConsumer stratagem, Consumer<String> rename,
                          Runnable save, Runnable discard, Consumer<CardDef> pointed, IntConsumer left,
                          Consumer<CardDef> inspect, BiConsumer<Integer, LogicalRect> spotted) {

        /// Actions that do nothing when the pointer comes and goes.
        public Actions(Consumer<CardDef> add, IntConsumer remove, IntConsumer page, Consumer<CardQuery> query,
                       Consumer<String> search, IntConsumer leader, IntConsumer stratagem, Consumer<String> rename,
                       Runnable save, Runnable discard) {
            this(add, remove, page, query, search, leader, stratagem, rename, save, discard, _ -> {
            }, _ -> {
            }, _ -> {
            }, (_, _) -> {
            });
        }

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
            Objects.requireNonNull(pointed, "pointed");
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(inspect, "inspect");
            Objects.requireNonNull(spotted, "spotted");
        }
    }

    /// The grid card under the pointer playing its premium video (ADR 0191): the card's id, its silent
    /// board stream's player and its frame without the art, laid over it.
    public record Preview(int cardId, VideoReveal.Moving moving) {

        public Preview {
            Objects.requireNonNull(moving, "moving");
        }
    }

    /// The id of the video playing on a grid card's face.
    public static final String PREVIEW = "builder-preview";

    /// The id of the grid's card `index` on the page shown, from 0.
    public static String cardId(int index) {
        return "builder-card-" + index;
    }

    /// The id of the deck's line of `cardId`.
    public static String entryId(int cardId) {
        return "builder-entry-" + cardId;
    }

    /// The id of a filter's segment: `type`, `color` or `cost`, and the option, 0 for all.
    public static String filterId(String filter, int option) {
        return "builder-filter-" + filter + "-" + option;
    }

    /// The screen for `editor`.
    ///
    /// @param names       the cards' names in the player's language
    /// @param portraits   a card's portrait once composed; empty while it is on its way or without art
    /// @param art         the leader's and the cards' art (ADR 0190)
    /// @param nameProblem whether the last save was refused for the name
    public static Widget of(DeckEditor editor, Texts texts, IntFunction<String> names,
                            Function<CardDef, Optional<Image>> portraits, LabelInks inks, MenuArt art, Actions actions,
                            boolean nameProblem) {
        return of(editor, texts, names, portraits, inks, art, Optional.empty(), actions, nameProblem);
    }

    /// The screen for `editor`, `preview`'s card playing its video (ADR 0191).
    public static Widget of(DeckEditor editor, Texts texts, IntFunction<String> names,
                            Function<CardDef, Optional<Image>> portraits, LabelInks inks, MenuArt art,
                            Optional<Preview> preview, Actions actions, boolean nameProblem) {
        var grid = new Column(grid(editor, texts, names, portraits, inks, preview, actions), Attributes.NONE.id(GRID));
        var deck = new Column(deck(editor, texts, names, art, actions, nameProblem), Attributes.NONE.id(DECK));
        return new Row(List.of(grid, deck), Attributes.NONE.id(ROOT));
    }

    private static List<Widget> grid(DeckEditor editor, Texts texts, IntFunction<String> names,
                                     Function<CardDef, Optional<Image>> portraits, LabelInks inks,
                                     Optional<Preview> preview, Actions actions) {
        var lines = new ArrayList<Widget>();
        var query = editor.query();
        lines.add(new Row(List.of(
                new TextInput(editor.search(), actions.search()).placeholder(texts.get(BuilderMsg.BUILDER_SEARCH))
                        .withAttributes(Attributes.NONE.id(SEARCH).classes("builder-search")),
                filter(texts.get(BuilderMsg.BUILDER_FILTER_TYPE), types(query, texts, actions.query())),
                filter(texts.get(BuilderMsg.BUILDER_FILTER_COLOR), colors(query, texts, actions.query())),
                filter(texts.get(BuilderMsg.BUILDER_FILTER_PROVISIONS), costs(query, texts, actions.query())),
                filter(texts.get(BuilderMsg.BUILDER_FILTER_POWER), powers(query, texts, actions.query()))),
                Attributes.NONE.classes("builder-toolbar")));
        var cards = editor.pageCards(names);
        if (cards.isEmpty()) {
            lines.add(new Text(texts.get(BuilderMsg.BUILDER_EMPTY), Attributes.NONE.classes(Css.BUILDER_NOTE)));
        }
        var rows = new ArrayList<Widget>();
        int columns = editor.columns();
        for (int from = 0; from < cards.size(); from += columns) {
            var row = new ArrayList<Widget>();
            for (int index = from; index < Math.min(cards.size(), from + columns); index++) {
                row.add(card(cards.get(index), names, portraits, inks, preview, actions, cardId(index)));
            }
            rows.add(new Row(row, Attributes.NONE.classes("builder-row")));
        }
        lines.add(new Column(rows, Attributes.NONE.classes("builder-cards")));
        editor.rejected().ifPresent(rejected -> lines.add(new Text(refusal(rejected, editor, texts, names),
                Attributes.NONE.id(REFUSAL).classes(Css.BUILDER_WARNING))));
        lines.add(pager(editor.page(), editor.pages(names), texts, actions.page()));
        return lines;
    }

    /// The type bar: all, units, specials, artifacts.
    static Widget types(CardQuery query, Texts texts, Consumer<CardQuery> filter) {
        var types = List.<Set<CardType>>of(Set.of(), Set.of(CardType.UNIT), Set.of(CardType.SPECIAL),
                Set.of(CardType.ARTIFACT));
        var labels = List.of(BuilderMsg.BUILDER_ALL, BuilderMsg.BUILDER_UNITS_ONLY, BuilderMsg.BUILDER_SPECIALS_ONLY,
                BuilderMsg.BUILDER_ARTIFACTS_ONLY);
        var choices = new ArrayList<Choice<Set<CardType>>>();
        for (int i = 0; i < types.size(); i++) {
            choices.add(new Choice<>(types.get(i), filterId("type", i), texts.get(labels.get(i))));
        }
        return ChoiceBar.of(TYPES, choices, query.types(), chosen -> filter.accept(query.withTypes(chosen)),
                Css.CHOICE_SMALL, "builder-types");
    }

    /// The color bar: all, gold, bronze.
    static Widget colors(CardQuery query, Texts texts, Consumer<CardQuery> filter) {
        var choices = new ArrayList<Choice<Set<CardColor>>>();
        choices.add(new Choice<>(Set.of(), filterId("color", 0), texts.get(BuilderMsg.BUILDER_ALL)));
        var colors = List.of(CardColor.GOLD, CardColor.BRONZE);
        for (int i = 0; i < colors.size(); i++) {
            choices.add(new Choice<>(Set.of(colors.get(i)), filterId("color", i + 1), texts.get(Texts.color(colors.get(i)))));
        }
        return ChoiceBar.of(COLORS, choices, query.colors(), chosen -> filter.accept(query.withColors(chosen)),
                Css.CHOICE_SMALL, "builder-colors");
    }

    /// A filter's bar under its caption: what it filters by, so the provisions are not taken for the power.
    private static Widget filter(String caption, Widget bar) {
        return new Column(List.of(new Text(caption, Attributes.NONE.classes("builder-filter-caption")), bar),
                Attributes.NONE.classes("builder-filter"));
    }

    /// The provisions bar: all, then the cost bands.
    static Widget costs(CardQuery query, Texts texts, Consumer<CardQuery> filter) {
        return ranges(COSTS, "cost", COST_RANGES, query.minProvision(), query.maxProvision(), texts,
                range -> filter.accept(query.withProvisions(range[0], range[1])), "builder-costs");
    }

    /// The power bar: all, then weak, middling and strong units (ADR 0193).
    static Widget powers(CardQuery query, Texts texts, Consumer<CardQuery> filter) {
        return ranges(POWERS, "power", POWER_RANGES, query.minPower(), query.maxPower(), texts,
                range -> filter.accept(query.withPower(range[0], range[1])), "builder-powers");
    }

    /// A bar of `ranges`, the first all of them, the one from `min` to `max` chosen.
    private static Widget ranges(String id, String filter, List<int[]> ranges, int min, int max, Texts texts,
                                 Consumer<int[]> choose, String type) {
        var choices = new ArrayList<Choice<Integer>>();
        int current = 0;
        for (int i = 0; i < ranges.size(); i++) {
            var range = ranges.get(i);
            var label = i == 0 ? texts.get(BuilderMsg.BUILDER_ALL)
                    : range[1] == Integer.MAX_VALUE ? range[0] + "+"
                    : range[0] == 0 ? "≤" + range[1] : range[0] + "–" + range[1];
            choices.add(new Choice<>(i, filterId(filter, i), label));
            if (min == range[0] && max == range[1]) {
                current = i;
            }
        }
        return ChoiceBar.of(id, choices, current, option -> choose.accept(ranges.get(option)), Css.CHOICE_SMALL, type);
    }

    /// ◀ "Page 1 of 2" ▶.
    static Widget pager(int page, int pages, Texts texts, IntConsumer turn) {
        return new Row(List.of(
                Ui.arrow("◀", () -> turn.accept(page - 1), PREVIOUS).disabled(page == 0),
                new Text(texts.get(BuilderMsg.BUILDER_PAGE, page + 1, pages),
                        Attributes.NONE.id(PAGE).classes("builder-page")),
                Ui.arrow("▶", () -> turn.accept(page + 1), NEXT).disabled(page + 1 >= pages)),
                Attributes.NONE.classes("builder-pager"));
    }

    /// A card of the collection: its portrait, or its premium video under its frame while the pointer is on
    /// it (ADR 0191), its name, and a pip for each copy that may be used, lit for those in the deck.
    private static Widget card(ShelfCard card, IntFunction<String> names, Function<CardDef, Optional<Image>> portraits,
                               LabelInks inks, Optional<Preview> preview, Actions actions, String id) {
        var def = card.card();
        var stats = Inspector.printed(def);
        var face = preview.filter(found -> found.cardId() == def.id()).<Widget>map(found -> new Stack(List.of(
                        new VideoView(found.moving().player(), Fit.FILL, Attributes.NONE.id(PREVIEW)
                                .classes("builder-video")),
                        new Canvas(new InspectView.Portrait(Optional.of(found.moving().overlay()), stats, inks), null,
                                Attributes.NONE.classes("builder-overlay"))),
                        Attributes.NONE.classes("builder-face")))
                .orElseGet(() -> new Canvas(new InspectView.Portrait(portraits.apply(def), stats, inks), null,
                        Attributes.NONE.classes("builder-face")));
        var name = new Text(names.apply(def.id()), Attributes.NONE.classes("builder-card-name"));
        var pips = new ArrayList<Widget>();
        for (int copy = 0; copy < card.owned(); copy++) {
            pips.add(new Column(List.of(), Attributes.NONE.classes(copy < card.inDeck() ? "builder-pip-on" : "builder-pip")));
        }
        var pressable = new Pressable(names.apply(def.id()), () -> actions.add().accept(def), false,
                // the name and the copies on one line under the face (ADR 0195), so the larger faces keep their rows
                List.of(face, new Row(List.of(name, new Row(pips, Attributes.NONE.id(id + "-pips").classes("builder-pips"))),
                        Attributes.NONE.classes("builder-card-foot"))),
                Attributes.NONE.id(id).classes(card.addable() ? "builder-card" : "builder-card-off")
                        .onPointerEnter(() -> actions.pointed().accept(def))
                        .onPointerExit(() -> actions.left().accept(def.id())));
        // where it is painted, for its description beside it, and its right click for its details (ADR 0192)
        return new Spot(pressable, rect -> actions.spotted().accept(def.id(), rect), () -> actions.inspect().accept(def),
                Attributes.NONE.id(id + "-spot").classes("builder-spot"));
    }

    private static List<Widget> deck(DeckEditor editor, Texts texts, IntFunction<String> names, MenuArt art,
                                     Actions actions, boolean nameProblem) {
        var draft = editor.draft();
        var summary = editor.summary();
        var lines = new ArrayList<Widget>();
        // the leader ability on its art, the arrows beside it
        var leader = draft.leader();
        lines.add(new Row(List.of(
                Ui.arrow("◀", () -> actions.leader().accept(-1), LEADER + "-previous"),
                // pressed, or right-clicked, the leader ability shows whole (ADR 0193)
                new Spot(new Pressable(names.apply(leader.id()), () -> actions.inspect().accept(leader), false, List.of(
                        ArtPanel.of(art.art(leader.id(), ArtCrop.BANNER), names.apply(leader.id()), List.of(
                                        new Text(texts.get(BuilderMsg.BUILDER_LEADER_ABILITY),
                                                Attributes.NONE.classes("builder-banner-caption")),
                                        new Text(names.apply(leader.id()),
                                                Attributes.NONE.id(LEADER).classes("builder-banner-name"))),
                                Attributes.NONE.classes("builder-leader-banner"))),
                        Attributes.NONE.id(LEADER_BANNER).classes("builder-leader-press")), _ -> {
                }, () -> actions.inspect().accept(leader), Attributes.NONE.classes("builder-leader-spot")),
                Ui.arrow("▶", () -> actions.leader().accept(1), LEADER + "-next")),
                Attributes.NONE.classes("builder-leader-row")));
        lines.add(new Row(List.of(
                Ui.arrow("◀", () -> actions.stratagem().accept(-1), STRATAGEM + "-previous"),
                new Pressable(names.apply(draft.stratagem().id()), () -> actions.inspect().accept(draft.stratagem()),
                        false, List.of(new Text(texts.get(BuilderMsg.BUILDER_STRATAGEM,
                        names.apply(draft.stratagem().id())), Attributes.NONE.id(STRATAGEM).classes("builder-slot"))),
                        Attributes.NONE.id(STRATAGEM + "-press").classes("builder-slot-press")),
                Ui.arrow("▶", () -> actions.stratagem().accept(1), STRATAGEM + "-next")),
                Attributes.NONE.classes("builder-stepper")));
        lines.add(new TextInput(draft.name(), actions.rename()).maxLength(SavedDeck.MAX_NAME)
                .placeholder(texts.get(BuilderMsg.BUILDER_NAME))
                .withAttributes(Attributes.NONE.id(NAME).classes("builder-name")));
        if (nameProblem) {
            lines.add(new Text(texts.get(BuilderMsg.BUILDER_BAD_NAME, SavedDeck.MAX_NAME),
                    Attributes.NONE.id(NAME_PROBLEM).classes(Css.BUILDER_WARNING)));
        }
        var rules = editor.builder();
        boolean over = summary.provisionsLeft() < 0;
        lines.add(new Row(List.of(
                stat(texts.get(BuilderMsg.BUILDER_CARDS),
                        texts.get(BuilderMsg.BUILDER_STAT_VALUE, summary.cards(), DeckBuilder.MAX_CARDS), CARDS,
                        summary.cards() < rules.rules().minDeckSize() || summary.cards() > DeckBuilder.MAX_CARDS),
                stat(texts.get(BuilderMsg.BUILDER_UNITS),
                        texts.get(BuilderMsg.BUILDER_STAT_VALUE, summary.units(), minUnits(rules)), UNITS,
                        summary.units() < minUnits(rules)),
                stat(texts.get(BuilderMsg.BUILDER_PROVISIONS),
                        texts.get(BuilderMsg.BUILDER_STAT_VALUE, summary.provisions(), summary.limit()), PROVISIONS, over)),
                Attributes.NONE.classes("builder-stats")));
        lines.add(new Progress(Math.min(summary.provisions(), summary.limit()), Math.max(1, summary.limit()), false, null,
                Attributes.NONE.id(PROVISIONS_BAR).classes(over ? "builder-bar-over" : "builder-bar")));
        lines.add(new Text(summary.legal() ? texts.get(DecksMsg.DECK_LEGAL)
                : DeckTexts.violation(summary.violations().getFirst(), texts, names),
                Attributes.NONE.id(VALIDATION).classes(summary.legal() ? "builder-good" : Css.BUILDER_WARNING)));
        var entries = new ArrayList<Widget>();
        var sorted = new ArrayList<>(draft.entries());
        sorted.sort(Comparator.comparing(DeckEntry::card, CardOrder.byCost(names)));
        for (var entry : sorted) {
            entries.add(entry(entry, names, art, actions));
        }
        if (entries.isEmpty()) {
            entries.add(new Text(texts.get(BuilderMsg.BUILDER_DECK_EMPTY), Attributes.NONE.classes(Css.BUILDER_NOTE)));
        }
        lines.add(new Scroll(entries, ScrollAxis.VERTICAL, Attributes.NONE.id(ENTRIES).classes("builder-entries")));
        lines.add(new Text(texts.get(BuilderMsg.BUILDER_HINT), Attributes.NONE.classes(Css.BUILDER_NOTE)));
        lines.add(new Row(List.of(
                Ui.primary(texts.get(BuilderMsg.BUILDER_SAVE), actions.save(), SAVE, Css.HOME_GROW),
                new Button(texts.get(BuilderMsg.BUILDER_DISCARD), actions.discard())
                        .withAttributes(Attributes.NONE.id(DISCARD).classes(Css.HOME_GROW))),
                Attributes.NONE.classes("builder-buttons")));
        return lines;
    }

    /// A count on its plate, its caption over its number (ADR 0196), red when the deck is outside it; `id` is the
    /// number's.
    private static Widget stat(String caption, String value, String id, boolean wrong) {
        return new Column(List.of(new Text(caption, Attributes.NONE.classes("builder-stat-caption")),
                new Text(value, Attributes.NONE.id(id).classes("builder-stat-value"))),
                Attributes.NONE.classes(wrong ? "builder-stat-wrong" : "builder-stat"));
    }

    /// A card of the deck: a strip over its art, its cost in a disc, its name, its copies; a gold card in gold.
    private static Widget entry(DeckEntry entry, IntFunction<String> names, MenuArt art, Actions actions) {
        var card = entry.card();
        var name = names.apply(card.id());
        var line = new ArrayList<Widget>();
        line.add(new Text(String.valueOf(card.provision()), Attributes.NONE.classes("builder-entry-cost")));
        line.add(new Text(name, Attributes.NONE.classes("builder-entry-name")));
        if (entry.copies() > 1) {
            line.add(new Text("×" + entry.copies(), Attributes.NONE.classes("builder-entry-copies")));
        }
        var strip = ArtPanel.of(art.art(card.id(), ArtCrop.STRIP), name,
                List.of(new Row(line, Attributes.NONE.classes("builder-entry-line"))),
                Attributes.NONE.classes(card.color() == CardColor.GOLD ? "builder-strip-gold" : "builder-strip"));
        // a right click shows the card whole (ADR 0193)
        return new Spot(new Pressable(name, () -> actions.remove().accept(card.id()), false, List.of(strip),
                Attributes.NONE.id(entryId(card.id())).classes(card.color() == CardColor.GOLD
                        ? "builder-entry-gold" : "builder-entry")), _ -> {
        }, () -> actions.inspect().accept(card), Attributes.NONE.classes("builder-entry-spot"));
    }

    private static int minUnits(DeckBuilder builder) {
        return builder.rules().minUnits();
    }

    /// Why the last card pressed was not added, in words.
    static String refusal(DeckEditor.Rejection rejected, DeckEditor editor, Texts texts, IntFunction<String> names) {
        var name = names.apply(rejected.card().id());
        return switch (rejected.reason()) {
            case Refusal.NOT_COLLECTIBLE -> texts.get(BuilderMsg.REFUSAL_NOT_COLLECTIBLE, name);
            case Refusal.WRONG_SLOT -> texts.get(BuilderMsg.REFUSAL_WRONG_SLOT, name);
            case Refusal.OTHER_FACTION -> texts.get(BuilderMsg.REFUSAL_OTHER_FACTION, name);
            case Refusal.NOT_OWNED -> texts.get(BuilderMsg.REFUSAL_NOT_OWNED, name);
            case Refusal.NO_COPIES_LEFT -> texts.get(BuilderMsg.REFUSAL_NO_COPIES_LEFT, name);
            case Refusal.DECK_FULL -> texts.get(BuilderMsg.REFUSAL_DECK_FULL, DeckBuilder.MAX_CARDS);
            case Refusal.TOO_MANY_OFF_FACTION -> texts.get(BuilderMsg.REFUSAL_TOO_MANY_OFF_FACTION, OffFaction.LIMIT);
            case Refusal.NO_PROVISIONS -> texts.get(BuilderMsg.REFUSAL_NO_PROVISIONS, name,
                    editor.builder().cost(rejected.card(), editor.draft().faction()),
                    Math.max(0, editor.summary().provisionsLeft()));
        };
    }
}
