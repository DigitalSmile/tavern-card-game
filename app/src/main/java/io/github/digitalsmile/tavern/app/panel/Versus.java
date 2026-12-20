package io.github.digitalsmile.tavern.app.panel;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.FreePlayMsg;
import io.github.digitalsmile.tavern.app.i18n.Msg;
import io.github.digitalsmile.tavern.app.i18n.Texts;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// The two sides of a game before it starts (ADR 0137), side by side: the player's at the left in the
/// player's blue, the opponent's at the right in the opponent's red, each under its own heading, with
/// "VS" between them. Free play and the Random game build their choices into them, so it is plain
/// which choices are whose. `flow.css` draws them.
public final class Versus {

    /// The row of the two sides.
    public static final String CLASS = "home-versus";
    /// Every side; with [Side#css()] its colours.
    public static final String SIDE = "home-side";
    public static final String TITLE = "home-side-title";
    public static final String MARK = "home-versus-mark";

    /// Whose side it is.
    public enum Side {
        YOURS(FreePlayMsg.SIDE_YOU, "home-side-yours"),
        THEIRS(FreePlayMsg.SIDE_OPPONENT, "home-side-theirs");

        private final Msg title;
        private final String css;

        Side(Msg title, String css) {
            this.title = title;
            this.css = css;
        }

        /// Its class, which colours it.
        public String css() {
            return css;
        }
    }

    private Versus() {
    }

    /// The side `side` with the id `id`: its heading, then `lines`.
    public static Widget side(Side side, String id, Texts texts, List<Widget> lines) {
        Objects.requireNonNull(side, "side");
        var all = new ArrayList<Widget>();
        all.add(new Text(texts.get(side.title), Attributes.NONE.classes(TITLE)));
        all.addAll(lines);
        return new Column(all, Attributes.NONE.id(id).classes(SIDE, side.css));
    }

    /// The player's side and the opponent's, "VS" between them.
    public static Widget of(Widget yours, Widget theirs, Texts texts) {
        var versus = new Text(texts.get(FreePlayMsg.SIDE_VERSUS), Attributes.NONE.classes(MARK));
        return new Row(List.of(yours, versus, theirs), Attributes.NONE.classes(CLASS));
    }
}
