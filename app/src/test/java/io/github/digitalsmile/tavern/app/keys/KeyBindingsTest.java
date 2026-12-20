package io.github.digitalsmile.tavern.app.keys;

import dev.goldberry.input.key.Key;
import dev.goldberry.input.key.Mod;
import dev.goldberry.input.key.Shortcut;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyBindingsTest {

    private final Map<Shortcut, Runnable> window = new HashMap<>();
    private final List<Shortcut> bindings = new ArrayList<>();
    private final KeyBindings keys = new KeyBindings((shortcut, action) -> {
        bindings.add(shortcut);
        window.put(shortcut, action);
    });

    @Test
    void everyKeyIsBoundOnceWhenTheFirstScreenAnswers() {
        assertTrue(bindings.isEmpty(), "nothing bound before a screen answers");
        keys.push(_ -> false);
        keys.push(_ -> false);
        assertEquals(Arrays.stream(Control.values()).map(Control::shortcut).toList(), bindings);
    }

    @Test
    void theNewestScreenAnswersFirstAndTheOneUnderItGetsWhatItLeaves() {
        var heard = new ArrayList<String>();
        keys.push(control -> heard.add("menu " + control) && control == Control.BACK);
        keys.push(control -> heard.add("match " + control) && control == Control.LEADER);
        window.get(Shortcut.of(Key.L)).run();
        window.get(Shortcut.of(Key.ESCAPE)).run();
        assertEquals(List.of("match LEADER", "match BACK", "menu BACK"), heard);
    }

    @Test
    void aClosedBindingNoLongerAnswers() {
        var heard = new ArrayList<Control>();
        keys.push(control -> heard.add(control) && false);
        var match = keys.push(_ -> true);
        assertTrue(keys.press(Control.BACK));
        assertTrue(heard.isEmpty(), "the match took it");
        match.close();
        assertFalse(keys.press(Control.BACK), "the menu did nothing with it");
        assertEquals(List.of(Control.BACK), heard);
    }

    @Test
    void shiftGIsTheEnemyGraveyardAndGTheOwn() {
        assertEquals(Mod.SHIFT.and(Key.G), Control.ENEMY_GRAVEYARD.shortcut());
        assertEquals(Shortcut.of(Key.G), Control.YOUR_GRAVEYARD.shortcut());
    }
}
