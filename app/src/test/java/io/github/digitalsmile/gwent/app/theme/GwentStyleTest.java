package io.github.digitalsmile.gwent.app.theme;

import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import io.github.digitalsmile.gwent.app.theme.kit.UiKit;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The game's look over Goldberry's controls (ADR 0079), and the owner's UI kit over it (ADR 0127),
/// seen in pixels.
class GwentStyleTest {

    @Test
    void buttonsAreLeatherAndThePrimaryOneIsGold() {
        try (var session = Offscreen.of(400, 200).stylesheets(GwentStyle.base()).session(buttons())) {
            var picture = session.frame();
            int plain = edgePixel(session, picture, "plain");
            int primary = edgePixel(session, picture, "primary");
            assertTrue(red(plain) < 90 && red(plain) > blue(plain), "a dark warm plate: " + Integer.toHexString(plain));
            assertTrue(red(primary) > 160 && red(primary) > blue(primary) + 60, "gold: " + Integer.toHexString(primary));
        }
    }

    @Test
    void withTheKitTheButtonsWearItsLeatherAndGoldPlates() {
        assumeTrue(UiKit.locate().isPresent(), "no art set with the UI kit");
        try (var session = Offscreen.of(400, 200).stylesheets(GwentStyle.stylesheets()).session(buttons())) {
            session.frame();
            // The sprites are decoded off the frame and drawn from a frame after they arrive.
            session.advance(Duration.ofSeconds(1));
            var picture = session.frame();
            int plain = plate(session, picture, "plain");
            int primary = plate(session, picture, "primary");
            assertTrue(red(plain) < 70 && red(plain) >= blue(plain), "the dark leather: " + Integer.toHexString(plain));
            assertTrue(red(primary) > 100 && red(primary) > blue(primary) + 50, "the gold plate: "
                    + Integer.toHexString(primary));
        }
    }

    private static Column buttons() {
        return new Column(List.of(
                new Button("Plain", () -> {
                }).withAttributes(Attributes.NONE.id("plain")),
                new Button("Primary", () -> {
                }).withAttributes(Attributes.NONE.id("primary").classes("primary"))), Attributes.NONE);
    }

    /// A pixel of a kit button's plate, inside its frame left of its label.
    private static int plate(Session session, Image picture, String id) {
        var element = session.byId(id).orElseThrow();
        var region = session.regions().stream().filter(r -> r.owner() == element).findFirst().orElseThrow();
        return picture.argb((int) (region.left() + 14), (int) (region.top() + region.height() / 2));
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
