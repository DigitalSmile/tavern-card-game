package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The special card being placed, at the left of the screen (ADR 0154): while the player holds a
/// special, or answers its question (its targets, its row), its face, name, kind and ability stay in
/// view, as the original shows a special beside the board while it is aimed. A plate that stops the
/// pointer, so a click on it never reaches the board under it. Placed by `match.css`.
public final class FocusView {

    public static final String FOCUS = "match-focus";
    public static final String NAME = "match-focus-name";
    public static final String ABILITY = "match-focus-ability";

    private FocusView() {
    }

    /// The plate of `details`, its face once `portrait` has arrived.
    public static Widget of(CardDetails details, Optional<Image> portrait, LabelInks inks) {
        var lines = new ArrayList<Widget>();
        lines.add(new Canvas(new InspectView.Portrait(portrait, details.stats(), inks), null,
                Attributes.NONE.classes("match-focus-face")));
        lines.add(new Text(details.name(), Attributes.NONE.id(NAME).classes("match-focus-name")));
        lines.add(new Text(details.kind(), Attributes.NONE.classes("match-focus-kind")));
        if (!details.ability().isEmpty()) {
            lines.add(InspectView.ability(details, ABILITY));
        }
        return new HudPanel(List.of(new Column(lines, Attributes.NONE.classes("match-focus-plate"))),
                Attributes.NONE.id(FOCUS));
    }
}
