package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.core.image.ImageView;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.art.ArtCrop;
import io.github.digitalsmile.tavern.app.art.ArtPanel;
import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.control.CrestPicker;
import io.github.digitalsmile.tavern.app.control.FactionCrests;
import io.github.digitalsmile.tavern.app.i18n.BuilderMsg;
import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.app.i18n.FreePlayMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/// The deck library (ADR 0190), the main menu's Decks: the player's decks as tall tiles over their cover cards'
/// art, as tavern's deck list shows them, each with its faction's crest, its name and whether it is ready to
/// play; pressing one opens it in the deck builder, Delete under it lets it go. The first tile starts a new
/// deck. The factions' crests above them show one faction's decks, or all.
public final class DeckLibraryView {

    /// The tile that starts a new deck.
    public static final String NEW = "free-new-deck";
    /// The tiles' grid.
    public static final String GRID = "decks-grid";
    /// The line when there is no deck yet.
    public static final String EMPTY = "decks-empty";

    private DeckLibraryView() {
    }

    /// A deck on its tile.
    ///
    /// @param index    its place among the saved decks
    /// @param name     its name
    /// @param faction  its leader's faction; empty when its leader is gone
    /// @param cover    the card whose art the tile shows
    /// @param status   ready to play, or the first thing in the way
    /// @param playable whether it is ready to play
    /// @param editable whether the builder can open it: not when its leader is gone
    /// @param counts   its cards and provisions, in words
    public record Tile(int index, String name, Optional<Faction> faction, int cover, String status, boolean playable,
                       boolean editable, String counts) {

        public Tile {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(faction, "faction");
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(counts, "counts");
        }
    }

    /// What the page's controls do.
    ///
    /// @param filter shows one faction's decks, or all
    /// @param create starts a new deck
    /// @param edit   opens the deck at an index in the builder
    /// @param delete lets the deck at an index go
    public record Actions(Consumer<Optional<Faction>> filter, Runnable create, IntConsumer edit, IntConsumer delete) {

        public Actions {
            Objects.requireNonNull(filter, "filter");
            Objects.requireNonNull(create, "create");
            Objects.requireNonNull(edit, "edit");
            Objects.requireNonNull(delete, "delete");
        }
    }

    /// The id of `action`'s control on the tile of the deck at `index`: `row` (the tile), `edit` (its picture),
    /// `title`, `status` and `delete`.
    public static String tileId(int index, String action) {
        return "free-deck-" + index + "-" + action;
    }

    /// The id of the filter's crest for `faction`, `any` for none.
    public static String filterId(Optional<Faction> faction) {
        return "decks-faction-" + faction.map(Words::of)
                .orElse("any");
    }

    /// The page's lines under its title: the filter, the tiles, and a note when there is no deck.
    ///
    /// @param factions the factions a deck may be built for
    /// @param names    the factions' names
    public static List<Widget> of(List<Tile> tiles, Optional<Faction> filter, List<Faction> factions, Texts texts,
                                  Function<Faction, String> names, MenuArt art, Actions actions) {
        var lines = new ArrayList<Widget>();
        lines.add(CrestPicker.of(FactionCrests.withAny(texts.get(BuilderMsg.BUILDER_ALL), factions,
                DeckLibraryView::filterId, names, art), filter, actions.filter()));
        var shown = new ArrayList<Widget>();
        shown.add(new Pressable(texts.get(DecksMsg.DECKS_NEW), actions.create(), false, List.of(
                new Text("+", Attributes.NONE.classes("deck-tile-plus")),
                new Text(texts.get(DecksMsg.DECKS_NEW), Attributes.NONE.classes("deck-tile-new-name"))),
                Attributes.NONE.id(NEW).classes("deck-tile-new")));
        for (var tile : tiles) {
            if (filter.isEmpty() || tile.faction().equals(filter)) {
                shown.add(tile(tile, texts, art, actions));
            }
        }
        lines.add(new Scroll(List.of(new Row(shown, Attributes.NONE.id(GRID).classes("deck-tiles"))), ScrollAxis.VERTICAL,
                Attributes.NONE.classes("deck-tiles-scroll")));
        if (tiles.isEmpty()) {
            lines.add(Ui.note(texts.get(FreePlayMsg.FREE_NO_DECKS), EMPTY));
        }
        return lines;
    }

    /// One deck's tile: its picture, pressed to edit it, and Delete under it.
    private static Widget tile(Tile tile, Texts texts, MenuArt art, Actions actions) {
        int index = tile.index();
        var over = new ArrayList<Widget>();
        tile.faction().flatMap(art::crest).ifPresent(crest -> over.add(new Row(List.of(
                new ImageView(crest, tile.faction().get().name()).fit(Fit.CONTAIN)
                        .withAttributes(Attributes.NONE.classes("deck-tile-crest"))),
                Attributes.NONE.classes("deck-tile-top"))));
        over.add(new Text(tile.name(), Attributes.NONE.id(tileId(index, "title")).classes("deck-tile-name")));
        over.add(new Text(tile.counts(), Attributes.NONE.classes("deck-tile-counts")));
        over.add(new Text(tile.status(), Attributes.NONE.id(tileId(index, "status"))
                .classes(tile.playable() ? "deck-tile-good" : "deck-tile-warning")));
        var picture = ArtPanel.of(art.art(tile.cover(), ArtCrop.TILE), tile.name(), over,
                Attributes.NONE.classes("deck-tile-art"));
        return new Column(List.of(
                new Pressable(tile.name(), () -> actions.edit().accept(index), !tile.editable(), List.of(picture),
                        Attributes.NONE.id(tileId(index, "edit")).classes("deck-tile-press")),
                new Button(texts.get(DecksMsg.DECKS_DELETE), () -> actions.delete().accept(index))
                        .withAttributes(Attributes.NONE.id(tileId(index, "delete")).classes("deck-tile-delete"))),
                Attributes.NONE.id(tileId(index, "row")).classes("deck-tile"));
    }
}
