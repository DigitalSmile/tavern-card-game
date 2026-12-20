package io.github.digitalsmile.tavern.app.fixture;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.option.Option;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.controls.slider.Slider;
import dev.goldberry.widgets.controls.toggle.Toggle;
import dev.goldberry.widgets.panel.carousel.Carousel;
import io.github.digitalsmile.tavern.app.control.CrestPicker;
import io.github.digitalsmile.tavern.app.theme.TavernStyle;
import io.github.digitalsmile.tavern.app.theme.font.GameFace;

import java.util.NoSuchElementException;

/// The game's widgets in a Goldberry offscreen session, as the tests open them: the game's own cascade, its
/// theme included (ADR 0088), and its fonts. Also what the pages' tests read off the game's controls
/// (ADR 0189), and how they drive the ones a click by id cannot: a carousel's slides, a slider's value.
public final class UiSession {

    /// How many steps [#bring] takes before it gives up.
    private static final int MOST_SLIDES = 64;

    private UiSession() {
    }

    /// A session of `root` in an offscreen window of `width` by `height` pixels, with the game's stylesheets
    /// and fonts.
    public static Session open(int width, int height, Widget root) {
        return Offscreen.of(width, height).stylesheets(TavernStyle.stylesheets()).fonts(GameFace.sources())
                .session(root);
    }

    /// Whether the control `id` stands chosen: a bar's segment selected, a crest lit, a switch on, or a
    /// button pressed (the pages disable a chosen button).
    public static boolean chosen(Session session, String id) {
        var element = element(session, id);
        return switch (element.widget()) {
            case Option option -> option.selected();
            case Pressable _ -> element.classes().contains(CrestPicker.ON);
            case Toggle toggle -> toggle.on();
            case Button button -> button.disabled();
            default -> throw new AssertionError(id + " is no choice: " + element.widget());
        };
    }

    /// Whether the control `id` cannot be chosen now: a segment or a button disabled.
    public static boolean unavailable(Session session, String id) {
        var element = element(session, id);
        return switch (element.widget()) {
            case Option option -> option.disabled();
            case Button button -> button.disabled();
            case Pressable pressable -> pressable.disabled();
            default -> throw new AssertionError(id + " is no control: " + element.widget());
        };
    }

    /// Shows slide `index` of the carousel `id`, as its dot would.
    public static void show(Session session, String id, int index) {
        carousel(session, id).onChange().accept(index);
        session.frame();
    }

    /// Steps the carousel `id` on until its slide `slide` is shown, as its arrow would.
    public static void bring(Session session, String id, String slide) {
        for (int step = 0; step < MOST_SLIDES && session.byId(slide).isEmpty(); step++) {
            var carousel = carousel(session, id);
            carousel.onChange().accept(carousel.index() + 1);
            session.frame();
        }
        if (session.byId(slide).isEmpty()) {
            throw new AssertionError("the carousel " + id + " has no slide " + slide);
        }
    }

    /// Sets the slider `id` to `value`, as a drag would.
    public static void slide(Session session, String id, double value) {
        var element = element(session, id);
        var slider = element.widget() instanceof Slider found ? found
                : element.findAncestor(Slider.class).orElseThrow(() -> new AssertionError(id + " is no slider"));
        slider.onChange().accept(value);
        session.frame();
    }

    /// Turns the wheel over the scroll `scroll` until the element `id` inside it can be clicked.
    public static void reveal(Session session, String id, String scroll) {
        for (float notch : new float[]{-3, 3}) {
            for (int turn = 0; turn < 30; turn++) {
                if (clickable(session, id)) {
                    return;
                }
                var region = session.regions().stream()
                        .filter(found -> found.owner() instanceof Element element && scroll.equals(element.id()))
                        .findFirst().orElseThrow(() -> new AssertionError("no scroll " + scroll));
                session.wheel(region.left() + region.width() / 2, region.top() + region.height() / 2, 0, notch);
                session.frame();
            }
        }
        throw new AssertionError(id + " is never shown in " + scroll);
    }

    /// Presses and releases the secondary button on the middle of the element `id`, as a right click does.
    public static void rightClick(Session session, String id) {
        var element = element(session, id);
        var region = session.regions().stream().filter(found -> found.owner() == element).findFirst()
                .orElseThrow(() -> new AssertionError(id + " is not drawn"));
        float x = region.left() + region.width() / 2;
        float y = region.top() + region.height() / 2;
        session.router().pointerMoved(x, y);
        session.router().pointerPressed(x, y, PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(x, y, PointerEvent.Button.SECONDARY, 1);
        session.frame();
    }

    /// Whether some of the element `id` is on the screen, so that a click can reach it.
    public static boolean clickable(Session session, String id) {
        try {
            session.hover(element(session, id));
            return true;
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private static Carousel carousel(Session session, String id) {
        var element = element(session, id);
        return element.widget() instanceof Carousel found ? found
                : element.findAncestor(Carousel.class).orElseThrow(() -> new AssertionError(id + " is no carousel"));
    }

    private static Element element(Session session, String id) {
        return session.byId(id).orElseThrow(() -> new AssertionError("no " + id));
    }
}
