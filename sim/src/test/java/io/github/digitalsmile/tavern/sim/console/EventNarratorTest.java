package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.sim.demo.DemoDecks;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventNarratorTest {

    private final EventNarrator narrator = new EventNarrator(DemoDecks::name, 0);
    private final Engine engine = new Engine();

    @Test
    void matchStartMergesDrawsAndHidesTheOpponentsCards() {
        // given
        var match = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 1, DemoDecks.northernRealms(),
                DemoDecks.nilfgaard()));
        // when
        var lines = narrator.narrate(match.events(), match.state());
        // then
        assertTrue(lines.contains("Opponent draws 10 cards."), lines::toString);
        var own = lines.stream().filter(line -> line.startsWith("You draw 10 cards: ")).findFirst().orElseThrow();
        String firstCard = DemoDecks.name(match.state().def(match.state().cardAt(0, Zone.HAND, 0)).id());
        assertTrue(own.contains(firstCard), own);
        assertTrue(lines.getFirst().startsWith("Coin flip: "));
    }

    @Test
    void opponentsMulliganStaysHidden() {
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 1, DemoDecks.northernRealms(),
                DemoDecks.nilfgaard())).state();
        var opponentCard = state.cardAt(1, Zone.HAND, 0);
        var lines = narrator.narrate(List.<Event>of(new MulliganSwapped(1, opponentCard, opponentCard, 0, 1)), state);
        assertEquals(List.of("The opponent swaps a card."), lines);
    }

    @Test
    void roundAndPassLinesUseTheViewersPerspective() {
        var state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 1, DemoDecks.northernRealms(),
                DemoDecks.nilfgaard())).state();
        var viewer1 = new EventNarrator(DemoDecks::name, 1);
        var events = List.<Event>of(new Passed(0, true), new RoundEnded(1, 10, 12, Outcome.PLAYER_1_WINS, 0, 1));
        assertEquals(List.of(
                "The opponent has no cards left and passes.",
                "Round 1 over: you 12, opponent 10. You win the round. Rounds won: you 1, opponent 0."),
                viewer1.narrate(events, state));
    }
}
