package io.github.digitalsmile.gwent.app.control;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widgets.controls.option.Option;
import dev.goldberry.widgets.controls.segmented.Segmented;
import io.github.digitalsmile.gwent.app.control.ChoiceBar.Choice;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A row of buttons become one bar (ADR 0189).
class ChoiceBarTest {

    private enum Speed { SLOW, FAST, FASTEST }

    private final List<Speed> chosen = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private static List<Choice<Speed>> choices() {
        return List.of(new Choice<>(Speed.SLOW, "speed-slow", "Slow"), new Choice<>(Speed.FAST, "speed-fast", "Fast"),
                new Choice<>(Speed.FASTEST, "speed-fastest", "Fastest", false));
    }

    @Test
    void theBarIsASegmentedControlWhoseSegmentsKeepTheButtonsIds() {
        var bar = ChoiceBar.of("speed", choices(), Speed.FAST, chosen::add, "choice-mode");
        assertEquals("speed", bar.id());
        assertEquals("speed-fast", bar.resolved(), "the current value is selected");
        assertTrue(bar.attributes().classes().containsAll(List.of(ChoiceBar.CLASS, "choice-mode")));
        session = Offscreen.of(600, 120).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources()).session(bar);
        session.frame();
        for (var id : List.of("speed-slow", "speed-fast", "speed-fastest")) {
            assertTrue(session.byId(id).orElseThrow().widget() instanceof Option, id);
        }
        assertTrue(ControlProbe.unavailable(session, "speed-fastest"), "a value that may not be chosen now");
        assertTrue(ControlProbe.chosen(session, "speed-fast"));
    }

    @Test
    void aSegmentPressedHandsItsValueOverButNotOneThatMayNotBeChosen() {
        session = Offscreen.of(600, 120).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources())
                .session(ChoiceBar.of("speed", choices(), Speed.SLOW, chosen::add));
        session.frame();
        session.click(session.byId("speed-fast").orElseThrow());
        session.frame();
        assertEquals(List.of(Speed.FAST), chosen);
        var bar = (Segmented) session.byId("speed").orElseThrow().widget();
        bar.onChange().accept("speed-fastest");
        bar.onChange().accept("no-such-segment");
        assertEquals(List.of(Speed.FAST), chosen, "a disabled or unknown segment does nothing");
        assertTrue(ControlProbe.chosen(session, "speed-slow"), "the bar shows the value it was given");
        assertFalse(ControlProbe.chosen(session, "speed-fast"));
        assertTrue(ControlProbe.unavailable(session, "speed-fastest"));
    }

    @Test
    void choicesNameEveryValue() {
        var made = ChoiceBar.choices(List.of(Speed.values()), speed -> "s-" + speed.ordinal(), Speed::name);
        assertEquals(List.of("s-0", "s-1", "s-2"), made.stream().map(Choice::id).toList());
        assertEquals("FASTEST", made.get(2).label());
        assertTrue(made.stream().allMatch(Choice::enabled));
    }
}
