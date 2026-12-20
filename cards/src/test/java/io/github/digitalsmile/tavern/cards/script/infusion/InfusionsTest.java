package io.github.digitalsmile.tavern.cards.script.infusion;

import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Test
    void everyBlessingHasItsOwnInfusionWhichOnlyReactsFromTheCommandZone() {
        var blessings = Infusions.blessings();
        assertEquals(7, blessings.size());
        var infusions = blessings.stream().map(Infusions::blessing).collect(Collectors.toSet());
        assertEquals(blessings.size(), infusions.size());
        for (int infusion : infusions) {
            var script = Infusions.all().get(infusion);
            assertTrue(script.reactions().isEmpty(), "a leader ability is never on the board");
            assertTrue(Set.of(Zone.COMMAND).containsAll(script.zoneReactions().keySet()));
        }
        assertThrows(IllegalArgumentException.class, () -> Infusions.blessing(NeutralLeaderCards.RENFRI));
    }
}
