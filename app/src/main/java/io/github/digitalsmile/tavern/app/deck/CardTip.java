package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Spacer;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.BuilderMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.screen.InspectView;
import io.github.digitalsmile.tavern.app.widget.Floating;
import io.github.digitalsmile.tavern.app.widget.Give;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/// The description of the deck builder's card under the pointer (ADR 0192), as the match shows one beside its
/// hovered card: its name, its kind and categories, its provisions and power, its ability with the keywords in
/// gold, and what those keywords mean. It floats beside the card, at the side with room, level with the card's
/// top in the upper half of the page and with its foot in the lower half, held within the page (ADR 0194), and
/// never takes the pointer.
public final class CardTip {

    /// The tip's panel.
    public static final String ID = "builder-tip";
    public static final String NAME = "builder-tip-name";
    /// Its width, as `flow.css` gives it, and its gap from the card.
    static final double WIDTH = 460;
    static final double GAP = 12;
    /// How near the page's top or foot it may come.
    static final double MARGIN = 8;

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
        lines.add(new Text(stats.unit() ? texts.get(BuilderMsg.TIP_UNIT_STATS, stats.provision(), stats.basePower())
                : texts.get(BuilderMsg.TIP_STATS, stats.provision()), Attributes.NONE.classes("tip-stats")));
        if (!details.ability().isEmpty()) {
            lines.add(InspectView.ability(details, ID + "-ability"));
        }
        for (var keyword : details.keywords()) {
            lines.add(InspectView.explained(keyword));
        }
        var panel = new Column(lines, Attributes.NONE.id(ID).classes("tip"));
        var place = place(card, stage);
        // the room from the page's top to its foot: a give before the description keeps it level with the card,
        // and gives way when the description would leave the page (ADR 0194)
        var lead = new Give(place.lead(), Attributes.NONE.classes("tip-give"));
        var rest = new Spacer();
        var room = new Column(place.down() ? List.of(lead, panel, rest) : List.of(rest, panel, lead),
                Attributes.NONE.classes("tip-room"));
        return new Floating(room, place.left(), OptionalDouble.of(MARGIN), place.right(), OptionalDouble.of(MARGIN),
                Attributes.NONE.classes(place.right().isPresent() ? "tip-left" : "tip-right"));
    }

    /// Where a tip goes for the card at `card` on a page at `stage`.
    ///
    /// @param left  its distance from the page's left edge, when it is right of the card
    /// @param right its distance from the page's right edge, when it is left of the card
    /// @param lead  the space it keeps from the page's top (hanging down) or foot (standing up) to the card's edge
    /// @param down  whether it hangs from the card's top, rather than standing on the card's foot
    record Place(OptionalDouble left, OptionalDouble right, double lead, boolean down) {
    }

    /// Right of the card when the page has room there, else left of it; level with the card's top in the page's
    /// upper half, with the card's foot in the lower half.
    static Place place(LogicalRect card, LogicalRect stage) {
        boolean right = card.right() + GAP + WIDTH <= stage.right();
        boolean upper = card.top() + card.height() / 2 <= stage.top() + stage.height() / 2;
        double lead = upper ? card.top() - stage.top() - MARGIN : stage.bottom() - card.bottom() - MARGIN;
        return new Place(
                right ? OptionalDouble.of(card.right() + GAP - stage.left()) : OptionalDouble.empty(),
                right ? OptionalDouble.empty() : OptionalDouble.of(stage.right() - card.left() + GAP),
                Math.max(0, lead), upper);
    }
}
