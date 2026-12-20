package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StatusesTest {

    @Test
    void bleedingIsANegativeVitalityCounter() {
        // p0: 0 Bleeding (3), 1 Vitality (2), 2 neither
        var state = Given.state().melee(0, unit(1, 5), unit(2, 5), unit(3, 5)).build();
        state.setVitality(0, -3);
        state.setVitality(1, 2);
        assertEquals(List.of(true, false, false),
                List.of(Statuses.bleeding(state, 0), Statuses.bleeding(state, 1), Statuses.bleeding(state, 2)));
        assertEquals(List.of(3, 0, 0), List.of(Statuses.bleedingTurns(state, 0), Statuses.bleedingTurns(state, 1),
                Statuses.bleedingTurns(state, 2)));
    }

    @Test
    void frostTurnsCountOnlyFrost() {
        var state = Given.state().melee(0, unit(1, 5)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 3);
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FOG), 2);
        assertEquals(3, Statuses.frostTurns(state, 1, Row.MELEE));
        assertEquals(0, Statuses.frostTurns(state, 1, Row.RANGED), "another row effect");
        assertEquals(0, Statuses.frostTurns(state, 0, Row.MELEE), "no row effect");
    }
}
