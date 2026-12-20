package io.github.digitalsmile.tavern.host.clock;

import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.state.Phase;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SeatClocksTest {

    private static final Duration TURN = Duration.ofSeconds(60);
    private static final Instant T0 = Instant.parse("2026-10-11T12:00:00Z");

    private final SeatClocks clocks = new SeatClocks(TimerRules.multiplayer(Optional.of(TURN)));

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    @Test
    void theMulliganHasItsOwnTime() {
        clocks.observe(List.of(new MulliganStarted(0, 3)));
        assertEquals(Optional.of(at(45)), clocks.asked(Seat.FIRST, Phase.MULLIGAN, at(0)));
        // every swap of the same mulligan counts against the same time
        assertEquals(Optional.of(at(45)), clocks.asked(Seat.FIRST, Phase.MULLIGAN, at(10)));
    }

    @Test
    void aTurnsPromptsShareOneClock() {
        clocks.observe(List.of(new TurnStarted(0)));
        assertEquals(Optional.of(at(60)), clocks.asked(Seat.FIRST, Phase.PLAYING, at(0)));
        // a card's choice, then an order, then ending the turn
        assertEquals(Optional.of(at(60)), clocks.asked(Seat.FIRST, Phase.PLAYING, at(20)));
        assertEquals(Optional.of(at(60)), clocks.asked(Seat.FIRST, Phase.PLAYING, at(30)));
    }

    @Test
    void theNextTurnStartsTheClockAgain() {
        clocks.observe(List.of(new TurnStarted(0)));
        clocks.asked(Seat.FIRST, Phase.PLAYING, at(0));
        clocks.observe(List.of(new Passed(0, false), new TurnStarted(1)));
        assertEquals(Optional.of(at(70)), clocks.asked(Seat.SECOND, Phase.PLAYING, at(10)));
        clocks.observe(List.of(new TurnStarted(0)));
        assertEquals(Optional.of(at(80)), clocks.asked(Seat.FIRST, Phase.PLAYING, at(20)));
    }

    @Test
    void aChoiceInTheOtherPlayersTurnHasAFreshClock() {
        clocks.observe(List.of(new TurnStarted(0)));
        clocks.asked(Seat.FIRST, Phase.PLAYING, at(0));
        assertEquals(Optional.of(at(70)), clocks.asked(Seat.SECOND, Phase.PLAYING, at(10)));
        // and back to the first player, who is asked anew
        assertEquals(Optional.of(at(80)), clocks.asked(Seat.FIRST, Phase.PLAYING, at(20)));
    }

    @Test
    void noTimerNoDeadline() {
        var none = new SeatClocks(TimerRules.NONE);
        none.observe(List.of(new TurnStarted(0)));
        assertEquals(Optional.empty(), none.asked(Seat.FIRST, Phase.PLAYING, at(0)));
        var mulliganOnly = new SeatClocks(TimerRules.multiplayer(Optional.empty()));
        mulliganOnly.observe(List.of(new MulliganStarted(1, 3)));
        assertEquals(Optional.of(at(45)), mulliganOnly.asked(Seat.SECOND, Phase.MULLIGAN, at(0)));
        mulliganOnly.observe(List.of(new TurnStarted(1)));
        assertEquals(Optional.empty(), mulliganOnly.asked(Seat.SECOND, Phase.PLAYING, at(50)));
    }
}
