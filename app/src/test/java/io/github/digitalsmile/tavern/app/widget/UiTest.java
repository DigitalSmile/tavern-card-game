package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiTest {

    @Test
    void textsCarryTheirClassAndTheIdGiven() {
        assertText(Ui.title("Tavern"), "Tavern", null, Css.HOME_TITLE);
        assertText(Ui.title("Hub", "hub-title"), "Hub", "hub-title", Css.HOME_TITLE);
        assertText(Ui.label("Saves"), "Saves", null, Css.HOME_LABEL);
        assertText(Ui.label("Score", "score"), "Score", "score", Css.HOME_LABEL);
        assertText(Ui.note("No saves"), "No saves", null, Css.HOME_NOTE);
        assertText(Ui.note("Waiting", "waiting"), "Waiting", "waiting", Css.HOME_NOTE);
        assertText(Ui.warning("Broken"), "Broken", null, Css.HOME_WARNING);
        assertText(Ui.warning("Too few", "too-few"), "Too few", "too-few", Css.HOME_WARNING);
    }

    @Test
    void buttonsAreOfTheirKindWithMoreClassesAndPress() {
        var pressed = new AtomicInteger();
        var play = Ui.primary("Play", pressed::incrementAndGet, "play", Css.HOME_WIDE);
        assertEquals("Play", play.label());
        assertEquals("play", play.id());
        assertEquals(Set.of(Css.PRIMARY, Css.HOME_WIDE), play.classes());
        play.onPress().run();
        assertEquals(1, pressed.get());
        var back = Ui.outlined("Back", () -> {
        }, "back");
        assertEquals(Set.of(Css.OUTLINED), back.classes());
        assertFalse(back.isDisabled());
        assertEquals(Set.of(Css.ARROW), Ui.arrow("◀", () -> {
        }, "previous").classes());
    }

    @Test
    void theChosenButtonOfASetIsPrimaryAndDisabled() {
        Button chosen = Ui.choice("English", () -> {
        }, "en", true, Css.HOME_GROW);
        assertEquals(Set.of(Css.PRIMARY, Css.HOME_GROW), chosen.classes());
        assertTrue(chosen.isDisabled());
        Button other = Ui.choice("Русский", () -> {
        }, "ru", false);
        assertEquals(Set.of(Css.OUTLINED), other.classes());
        assertFalse(other.isDisabled());
    }

    @Test
    void rowsFieldsAndAvatarsHoldTheirParts() {
        var line = Ui.note("line");
        Row row = Ui.row(List.of(line), Css.CUSTOM_PAIR);
        assertEquals(Set.of(Css.HOME_ROW, Css.CUSTOM_PAIR), row.classes());
        assertSame(line, row.children().getFirst());
        Widget control = Ui.note("control");
        Column field = Ui.field("Seed", control);
        assertEquals(Set.of(Css.HOME_FIELD), field.classes());
        assertText((Text) field.children().getFirst(), "Seed", null, Css.HOME_LABEL);
        assertSame(control, field.children().get(1));
        Row withAvatar = Ui.withAvatar(control, List.of(line));
        assertEquals(Set.of(Css.HOME_AVATAR_ROW), withAvatar.classes());
        assertSame(control, withAvatar.children().getFirst());
        var lines = (Column) withAvatar.children().get(1);
        assertEquals(Set.of(Css.HOME_CHARACTER), lines.classes());
        assertEquals(List.of(line), lines.children());
    }

    private static void assertText(Text text, String content, String id, String css) {
        assertEquals(content, text.content());
        if (id == null) {
            assertNull(text.attributes().id());
        } else {
            assertEquals(id, text.attributes().id());
        }
        assertEquals(Set.of(css), text.attributes().classes());
    }
}
