package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.MatchEnded;
import io.github.digitalsmile.gwent.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RoundStarted;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventLinesTest {

    private static List<String> lines(Event... events) {
        return EventLines.of(List.of(events), MatchFixture.vanilla(41).state(), 0, id -> "Card " + id);
    }

    @Test
    void theMatchIsToldFromTheHumansSeat() {
        assertEquals(List.of("You go first.", "Round 2.", "The opponent passes.", "You pass."),
                lines(new CoinFlipped(0), new RoundStarted(2, 1), new Passed(1, false), new Passed(0, true)));
        assertEquals(List.of("Round 1: you 30, opponent 25 — You win the round.", "The opponent wins the match!"),
                lines(new RoundEnded(1, 30, 25, Outcome.PLAYER_0_WINS, 1, 0), new MatchEnded(Outcome.PLAYER_1_WINS, 1, 2)));
    }

    @Test
    void hiddenAndMinorEventsSayNothing() {
        assertEquals(List.of("You swap a card."), lines(new MulliganSwapped(0, 1, 2, 0, 1), new MulliganSwapped(1, 3, 4, 0, 1),
                new TurnStarted(0)));
    }

    @Test
    void verdicts() {
        assertEquals("The round is a draw", EventLines.verdict(Outcome.DRAW, 0, "the round"));
        assertEquals("You win the match", EventLines.verdict(Outcome.PLAYER_1_WINS, 1, "the match"));
    }
}
