package io.github.digitalsmile.gwent.app.control;

import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.option.Option;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.controls.slider.Slider;
import dev.goldberry.widgets.controls.toggle.Toggle;
import dev.goldberry.widgets.panel.carousel.Carousel;

/// What the pages' tests read off the game's controls (ADR 0189), and how they drive the ones a click by id
/// cannot: a carousel's slides, a slider's value.
public final class ControlProbe {

    /// How many steps [#bring] takes before it gives up.
    private static final int MOST_SLIDES = 64;

    private ControlProbe() {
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

    private static Carousel carousel(Session session, String id) {
        var element = element(session, id);
        return element.widget() instanceof Carousel found ? found
                : element.findAncestor(Carousel.class).orElseThrow(() -> new AssertionError(id + " is no carousel"));
    }

    private static Element element(Session session, String id) {
        return session.byId(id).orElseThrow(() -> new AssertionError("no " + id));
    }
}
