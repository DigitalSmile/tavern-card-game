package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.EngineHarness;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `Status.RUPTURE` (slice 3d): at the end of its controller's turn the unit takes damage equal to its base
/// power (armor first, a Shield blocks it), then loses the status; a Locked unit ruptures too, a Veiled one
/// never gains it. Ids: player 0's cards in the order added, then player 1's.
class RuptureTest {

    /// "Deploy: Give the units opposite Rupture."
    private static final CardDef BREACHER = unit(981, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            BREACHER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.give(id, Status.RUPTURE))).build()));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CardCatalog.of(List.of(BREACHER)));

    @Test
    void theOwnersTurnEndDamagesByTheBasePowerThenTheStatusGoes() {
        // p0: 0 breacher, 1, 2 | p1: 3 (4) melee, 4, 5, 6
        var state = Given.state().hand(0, BREACHER, unit(1, 1), unit(2, 1)).melee(1, unit(3, 4))
                .hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        state.setPower(3, 9);
        harness.play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(3, Status.RUPTURE));
        assertEquals(9, state.power(3), "not at the end of the giver's turn");
        harness.play(state, 4, Row.MELEE);
        assertEquals(5, state.power(3), "9 less the base power 4");
        assertFalse(state.hasStatus(3, Status.RUPTURE));
        harness.play(state, 1, Row.MELEE);
        harness.play(state, 5, Row.MELEE);
        assertEquals(5, state.power(3), "once");
    }

    @Test
    void armorAbsorbsFirstAndALockedUnitRupturesToo() {
        // p0: 0 breacher, 1 | p1: 2 (4) melee, 3 (4) melee, 4
        var state = Given.state().hand(0, BREACHER, unit(1, 1)).melee(1, unit(2, 4), unit(3, 4)).hand(1, unit(4, 1))
                .build();
        state.setArmor(2, 3);
        state.addStatus(3, Status.LOCK);
        harness.play(state, 0, Row.MELEE);
        harness.play(state, 4, Row.MELEE);
        assertEquals(List.of(0, 3), List.of(state.armor(2), state.power(2)));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "4 damage to a 4-power unit");
    }

    @Test
    void aVeiledUnitDoesNotGainIt() {
        // p0: 0 breacher, 1 | p1: 2 (4) melee, 3
        var state = Given.state().hand(0, BREACHER, unit(1, 1)).melee(1, unit(2, 4)).hand(1, unit(3, 1)).build();
        state.addStatus(2, Status.VEIL);
        harness.play(state, 0, Row.MELEE);
        assertFalse(state.hasStatus(2, Status.RUPTURE));
        harness.play(state, 3, Row.MELEE);
        assertEquals(4, state.power(2));
    }
}
