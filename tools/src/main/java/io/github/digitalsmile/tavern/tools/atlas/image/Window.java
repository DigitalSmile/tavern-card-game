package io.github.digitalsmile.tavern.tools.atlas.image;

import io.github.digitalsmile.tavern.faces.geom.Rect;

import java.util.ArrayList;
import java.util.List;

/// The parts of a rectangle around a window inside it: the full-width strips above and below the
/// window and the strips left and right of it, between those. Empty parts are left out.
public final class Window {

    private Window() {
    }

    public static List<Rect> around(Rect outer, Rect window) {
        if (!outer.contains(window)) {
            throw new IllegalArgumentException(window + " is not inside " + outer);
        }
        var parts = new ArrayList<Rect>(4);
        add(parts, new Rect(outer.x(), outer.y(), outer.width(), window.y() - outer.y()));
        add(parts, new Rect(outer.x(), window.bottom(), outer.width(), outer.bottom() - window.bottom()));
        add(parts, new Rect(outer.x(), window.y(), window.x() - outer.x(), window.height()));
        add(parts, new Rect(window.right(), window.y(), outer.right() - window.right(), window.height()));
        return List.copyOf(parts);
    }

    private static void add(List<Rect> parts, Rect part) {
        if (!part.isEmpty()) {
            parts.add(part);
        }
    }
}
