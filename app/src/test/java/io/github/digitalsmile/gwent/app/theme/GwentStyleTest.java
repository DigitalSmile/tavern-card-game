package io.github.digitalsmile.gwent.app.theme;

import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/// The game's look over Goldberry's controls (ADR 0079), seen in pixels.
class GwentStyleTest {

    @Test
    void buttonsAreLeatherAndThePrimaryOneIsGold() {
        var buttons = new Column(List.of(
                new Button("Plain", () -> {
                }).withAttributes(Attributes.NONE.id("plain")),
                new Button("Primary", () -> {
                }).withAttributes(Attributes.NONE.id("primary").classes("primary"))), Attributes.NONE);
        try (var session = Offscreen.of(400, 200).stylesheets(GwentStyle.stylesheets()).session(buttons)) {
            var picture = session.frame();
            int plain = edgePixel(session, picture, "plain");
            int primary = edgePixel(session, picture, "primary");
            assertTrue(red(plain) < 90 && red(plain) > blue(plain), "a dark warm plate: " + Integer.toHexString(plain));
            assertTrue(red(primary) > 160 && red(primary) > blue(primary) + 60, "gold: " + Integer.toHexString(primary));
        }
    }

    /// A pixel of the button's plate, left of its label.
    private static int edgePixel(Session session, Image picture, String id) {
        var element = session.byId(id).orElseThrow();
        var region = session.regions().stream().filter(r -> r.owner() == element).findFirst().orElseThrow();
        return picture.argb((int) (region.left() + 5), (int) (region.top() + region.height() / 2));
    }

    private static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }
}
