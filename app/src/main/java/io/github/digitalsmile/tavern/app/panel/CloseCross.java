package io.github.digitalsmile.tavern.app.panel;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;

import java.util.Objects;

/// The cross in a panel's upper right corner that closes it (ADR 0088), as Esc does (ADR 0087).
/// The theme places it: absolute in its panel, which is positioned for it (`tavern.css`).
public final class CloseCross {

    /// The cross's class, shared by every panel's.
    public static final String CLASS = "panel-close";
    /// What it shows: the multiplication sign, which every font of the game has.
    public static final String GLYPH = "×";

    private CloseCross() {
    }

    /// A cross with `id` doing `close`.
    public static Widget of(String id, Runnable close) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(close, "close");
        return new Button(GLYPH, close).withAttributes(Attributes.NONE.id(id).classes(CLASS));
    }
}
