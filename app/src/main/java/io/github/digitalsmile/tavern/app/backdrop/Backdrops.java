package io.github.digitalsmile.tavern.app.backdrop;

import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;

import java.util.List;
import java.util.Optional;

/// The menus' animated backdrop under a screen's page (ADR 0130): the GPU canvas filling the window,
/// the page over it. Without a backdrop the page is shown as it is, on its own dark colour.
public final class Backdrops {

    /// The stage holding both, and the canvas.
    public static final String STAGE = "backdrop-stage";
    public static final String CANVAS = "backdrop";
    /// The class a page over the backdrop wears: its own background goes.
    public static final String OVER = "over-backdrop";

    private Backdrops() {
    }

    /// `page` over `backdrop`, when there is one. The page should wear [#OVER].
    public static Widget under(Optional<Canvas3dRenderer> backdrop, Widget page) {
        return backdrop.<Widget>map(renderer -> new Stack(List.of(
                        new Canvas3d(renderer).continuous(true).withAttributes(Attributes.NONE.id(CANVAS)), page),
                Attributes.NONE.id(STAGE))).orElse(page);
    }

    /// The classes of a page: `classes` and, over a backdrop, [#OVER].
    public static String[] classes(Optional<Canvas3dRenderer> backdrop, String... classes) {
        if (backdrop.isEmpty()) {
            return classes;
        }
        var all = new String[classes.length + 1];
        System.arraycopy(classes, 0, all, 0, classes.length);
        all[classes.length] = OVER;
        return all;
    }
}
