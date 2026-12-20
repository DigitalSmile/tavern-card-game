package io.github.digitalsmile.tavern.app.match.screen;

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
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.browse.Browse;
import io.github.digitalsmile.tavern.app.match.browse.CardFilter;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.panel.CloseCross;
import io.github.digitalsmile.tavern.app.widget.Css;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/// The graveyard browser (ADR 0058; design system 9.2, "Graveyard and deck browser: overlay grid,
/// filter by type"): on a scrim, the graveyard's title, a button per filter with its count (the one
/// on marked), its cards newest first in rows of [#PER_ROW] that scroll, each its face over its name,
/// pressed to see it whole, and Close. Placed by `match.css`.
public final class BrowseView {

    public static final String SCRIM = "browse-scrim";
    public static final String PANEL = "browse-panel";
    public static final String CLOSE = "browse-close";
    static final int PER_ROW = 6;

    private BrowseView() {
    }

    /// The id of filter `filter`'s button.
    public static String filterId(CardFilter filter) {
        return "browse-filter-" + filter.ordinal();
    }

    /// The id of the browser's card `index`, counted from 0.
    public static String cardId(int index) {
        return "browse-card-" + index;
    }

    /// @param portraits the faces composed so far, by card
    /// @param filter    what a filter's button does
    /// @param inspect   what pressing a card does with its instance
    public static Widget of(Browse browse, Function<PickCard, Optional<Image>> portraits, Texts texts, LabelInks inks,
                            Consumer<CardFilter> filter, IntConsumer inspect, Runnable close) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(browse.title(), Attributes.NONE.classes(Css.PICK_TITLE)));
        var filters = new ArrayList<Widget>();
        for (var each : CardFilter.values()) {
            var attributes = Attributes.NONE.id(filterId(each));
            filters.add(new Button(browse.filters().get(each.ordinal()), () -> filter.accept(each))
                    .withAttributes(each == browse.filter() ? attributes.classes("browse-filter-on") : attributes));
        }
        lines.add(new Row(filters, Attributes.NONE.classes(Css.PICK_BUTTONS)));
        if (browse.cards().isEmpty()) {
            lines.add(new Text(texts.get(MatchMsg.BROWSE_EMPTY), Attributes.NONE.classes(Css.PICK_PROMPT)));
        } else {
            var rows = new ArrayList<Widget>();
            for (int from = 0; from < browse.cards().size(); from += PER_ROW) {
                var row = new ArrayList<Widget>();
                for (int index = from; index < Math.min(browse.cards().size(), from + PER_ROW); index++) {
                    var card = browse.cards().get(index);
                    row.add(card(card, portraits.apply(card), inks, () -> inspect.accept(card.instance()), cardId(index)));
                }
                rows.add(new Row(row, Attributes.NONE.classes("browse-row")));
            }
            lines.add(new Scroll(List.of(new Column(rows, Attributes.NONE.classes("browse-rows"))), ScrollAxis.VERTICAL,
                    Attributes.NONE.classes("browse-scroll")));
        }
        // Last, so that it is drawn over the panel's own lines (ADR 0088).
        lines.add(CloseCross.of(CLOSE, close));
        return new HudPanel(List.of(new Column(lines, Attributes.NONE.id(PANEL))), Attributes.NONE.id(SCRIM));
    }

    private static Widget card(PickCard card, Optional<Image> portrait, LabelInks inks, Runnable press, String id) {
        var face = new Canvas(new InspectView.Portrait(portrait, card.stats(), inks), null,
                Attributes.NONE.classes("browse-face"));
        var name = new Text(card.name(), Attributes.NONE.classes("browse-name"));
        return new Pressable(card.name(), press, false, List.of(face, name), Attributes.NONE.id(id).classes("browse-card"));
    }
}
