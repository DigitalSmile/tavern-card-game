package io.github.digitalsmile.gwent.cards.script.infusion;

import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InfusionsTest {

    @Test
    void everyInfusionConstantHasAScriptWithinTheMaskWidth() throws Exception {
        var ids = new TreeSet<Integer>();
        for (var field : Infusions.class.getFields()) {
            if (field.getType() == int.class && Modifier.isStatic(field.getModifiers())) {
                ids.add(field.getInt(null));
            }
        }
        assertEquals(ids, new TreeSet<>(Infusions.all().keySet()));
        assertTrue(ids.last() < CardScripts.MAX_INFUSIONS);
        assertEquals(ids.size(), ids.last() + 1, "dense ids, appended in order");
    }

    @Test
    void theRegistryHandsThemToTheEngine() {
        assertEquals(Infusions.all().keySet(), ScriptRegistry.standard().infusions().keySet());
    }
}
