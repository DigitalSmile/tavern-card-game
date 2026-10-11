package io.github.digitalsmile.gwent.app.deck;

import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.widget.Floating;

import java.util.ArrayList;
import java.util.OptionalDouble;

/// The description of the deck builder's card under the pointer (ADR 0192), as the match shows one beside its
/// hovered card: its name, its kind and categories, its provisions and power, its ability with the keywords in
/// gold, and what those keywords mean. It floats beside the card, at the side with room, level with the card's
/// top in the upper half of the page and with its foot in the lower half, and never takes the pointer.
public final class CardTip {

    /// The tip's panel.
    public static final String ID = "builder-tip";
    public static final String NAME = "builder-tip-name";
    /// Its width, as `flow.css` gives it, and its gap from the card.
    static final double WIDTH = 340;
    static final double GAP = 12;

    private CardTip() {
    }

    /// The tip of `details` beside the card painted at `card`, on a page painted at `stage`.
    public static Widget of(CardDetails details, LogicalRect card, LogicalRect stage, Texts texts) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(details.name(), Attributes.NONE.id(NAME).classes("tip-name")));
        lines.add(new Text(details.kind(), Attributes.NONE.classes("tip-kind")));
        if (!details.categories().isEmpty()) {
            lines.add(new Text(details.categories(), Attributes.NONE.classes("tip-categories")));
        }
        var stats = details.stats();
        lines.add(new Text(stats.unit() ? texts.get(Msg.TIP_UNIT_STATS, stats.provision(), stats.basePower())
                : texts.get(Msg.TIP_STATS, stats.provision()), Attributes.NONE.classes("tip-stats")));
        if (!details.ability().isEmpty()) {
            lines.add(InspectView.ability(details, ID + "-ability"));
        }
        for (var keyword : details.keywords()) {
            lines.add(InspectView.explained(keyword));
        }
        var panel = new Column(lines, Attributes.NONE.id(ID).classes("tip"));
        var place = place(card, stage);
        return new Floating(panel, place.left(), place.top(), place.right(), place.bottom(),
                Attributes.NONE.classes(place.right().isPresent() ? "tip-left" : "tip-right",
                        place.bottom().isPresent() ? "tip-up" : "tip-down"));
    }

    /// Where a tip goes for the card at `card` on a page at `stage`, as edges of the page.
    record Place(OptionalDouble left, OptionalDouble top, OptionalDouble right, OptionalDouble bottom) {
    }

    /// Right of the card when the page has room there, else left of it; level with its top in the page's upper
    /// half, with its bottom in the lower half.
    static Place place(LogicalRect card, LogicalRect stage) {
        boolean right = card.right() + GAP + WIDTH <= stage.right();
        boolean upper = card.top() + card.height() / 2 <= stage.top() + stage.height() / 2;
        return new Place(
                right ? OptionalDouble.of(card.right() + GAP - stage.left()) : OptionalDouble.empty(),
                upper ? OptionalDouble.of(card.top() - stage.top()) : OptionalDouble.empty(),
                right ? OptionalDouble.empty() : OptionalDouble.of(stage.right() - card.left() + GAP),
                upper ? OptionalDouble.empty() : OptionalDouble.of(stage.bottom() - card.bottom()));
    }
}
