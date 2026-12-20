package io.github.digitalsmile.tavern.host.clock;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimerRulesTest {

    @Test
    void multiplayerHasTheMulliganTimerAndAChosenTurnTimer() {
        var rules = TimerRules.multiplayer(Optional.of(Duration.ofSeconds(90)));
        assertEquals(Optional.of(Duration.ofSeconds(45)), rules.mulligan());
        assertEquals(Optional.of(Duration.ofSeconds(90)), rules.turn());
        assertEquals(List.of(Duration.ofSeconds(60), Duration.ofSeconds(90)), TimerRules.TURN_CHOICES);
        assertEquals(Optional.empty(), TimerRules.multiplayer(Optional.empty()).turn());
    }

    @Test
    void aTimerTakesSomeTime() {
        assertThrows(IllegalArgumentException.class, () -> new TimerRules(Optional.of(Duration.ZERO), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> new TimerRules(Optional.empty(), Optional.of(Duration.ofSeconds(-1))));
    }
}
