package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;

import java.util.ArrayList;
import java.util.List;

/// The widgets the menu pages build again and again, each with its [Css] classes: a page's title, its
/// captions, notes and warnings, its primary and outlined buttons, the ◀ ▶ arrows, a row of controls, a
/// captioned control and an avatar beside its Character's lines.
public final class Ui {

    private Ui() {
    }

    /// A page's title ([Css#HOME_TITLE]).
    public static Text title(String text) {
        return new Text(text, Attributes.NONE.classes(Css.HOME_TITLE));
    }

    public static Text title(String text, String id) {
        return new Text(text, Attributes.NONE.id(id).classes(Css.HOME_TITLE));
    }

    /// A caption, or a line that is the player's own ([Css#HOME_LABEL]).
    public static Text label(String text) {
        return new Text(text, Attributes.NONE.classes(Css.HOME_LABEL));
    }

    public static Text label(String text, String id) {
        return new Text(text, Attributes.NONE.id(id).classes(Css.HOME_LABEL));
    }

    /// A line of text ([Css#HOME_NOTE]).
    public static Text note(String text) {
        return new Text(text, Attributes.NONE.classes(Css.HOME_NOTE));
    }

    public static Text note(String text, String id) {
        return new Text(text, Attributes.NONE.id(id).classes(Css.HOME_NOTE));
    }

    /// A line that says what is in the way ([Css#HOME_WARNING]).
    public static Text warning(String text) {
        return new Text(text, Attributes.NONE.classes(Css.HOME_WARNING));
    }

    public static Text warning(String text, String id) {
        return new Text(text, Attributes.NONE.id(id).classes(Css.HOME_WARNING));
    }

    /// The button of a page's main step ([Css#PRIMARY]), with `more` classes.
    public static Button primary(String label, Runnable press, String id, String... more) {
        return button(label, press, id, Css.PRIMARY, more);
    }

    /// A secondary button ([Css#OUTLINED]), with `more` classes.
    public static Button outlined(String label, Runnable press, String id, String... more) {
        return button(label, press, id, Css.OUTLINED, more);
    }

    /// A button of a set of which one is chosen: [Css#PRIMARY] and disabled while `chosen`,
    /// [Css#OUTLINED] otherwise.
    public static Button choice(String label, Runnable press, String id, boolean chosen, String... more) {
        return button(label, press, id, chosen ? Css.PRIMARY : Css.OUTLINED, more).disabled(chosen);
    }

    /// A ◀ or ▶ stepper button ([Css#ARROW]).
    public static Button arrow(String glyph, Runnable press, String id) {
        return new Button(glyph, press).withAttributes(Attributes.NONE.id(id).classes(Css.ARROW));
    }

    /// A row of controls, or of a line and its buttons ([Css#HOME_ROW]), with `more` classes.
    public static Row row(List<Widget> children, String... more) {
        return new Row(children, Attributes.NONE.classes(classes(Css.HOME_ROW, more)));
    }

    /// `control` under its caption `label` ([Css#HOME_FIELD]), with `more` classes.
    public static Column field(String label, Widget control, String... more) {
        return new Column(List.of(label(label), control), Attributes.NONE.classes(classes(Css.HOME_FIELD, more)));
    }

    /// `avatar` beside its Character's `lines` ([Css#HOME_AVATAR_ROW], [Css#HOME_CHARACTER]).
    public static Row withAvatar(Widget avatar, List<Widget> lines) {
        return new Row(List.of(avatar, new Column(lines, Attributes.NONE.classes(Css.HOME_CHARACTER))),
                Attributes.NONE.classes(Css.HOME_AVATAR_ROW));
    }

    private static Button button(String label, Runnable press, String id, String kind, String... more) {
        return new Button(label, press).withAttributes(Attributes.NONE.id(id).classes(classes(kind, more)));
    }

    private static String[] classes(String first, String... more) {
        var all = new ArrayList<String>(1 + more.length);
        all.add(first);
        all.addAll(List.of(more));
        return all.toArray(String[]::new);
    }
}
