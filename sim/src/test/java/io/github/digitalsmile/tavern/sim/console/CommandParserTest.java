package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.sim.console.Command.Help;
import io.github.digitalsmile.tavern.sim.console.Command.Invalid;
import io.github.digitalsmile.tavern.sim.console.Command.Quit;
import io.github.digitalsmile.tavern.sim.console.Command.Show;
import io.github.digitalsmile.tavern.sim.console.Command.Submit;
import io.github.digitalsmile.tavern.sim.demo.DemoDecks;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class CommandParserTest {

    private final GameState state = new Engine()
            .newMatch(new MatchSetup(RuleSet.STANDARD, 1, DemoDecks.northernRealms(), DemoDecks.nilfgaard()))
            .state();

    private int hand(int oneBased) {
        return state.cardAt(0, Zone.HAND, oneBased - 1);
    }

    private Command parse(String line) {
        return CommandParser.parse(line, state, 0);
    }

    @Test
    void metaCommands() {
        assertInstanceOf(Help.class, parse("help"));
        assertInstanceOf(Help.class, parse("  ? "));
        assertInstanceOf(Show.class, parse("board"));
        assertInstanceOf(Quit.class, parse("QUIT"));
    }

    @Test
    void mulliganCommands() {
        assertEquals(new Submit(new Mulligan(hand(3))), parse("mull 3"));
        assertEquals(new Submit(new EndMulligan()), parse("done"));
        assertInstanceOf(Invalid.class, parse("mull 0"));
        assertInstanceOf(Invalid.class, parse("mull 11"));
        assertInstanceOf(Invalid.class, parse("mull x"));
        assertInstanceOf(Invalid.class, parse("mull"));
    }

    @Test
    void playDefaultsToTheRightEndOfTheRow() {
        assertEquals(new Submit(new PlayCard(hand(1), Row.MELEE, 0)), parse("play 1 melee"));
        assertEquals(new Submit(new PlayCard(hand(10), Row.RANGED, 0)), parse("play 10 r"));
    }

    @Test
    void playPositionIsOneBased() {
        assertEquals(new Submit(new PlayCard(hand(2), Row.MELEE, 2)), parse("play 2 m 3"));
    }

    @Test
    void malformedPlays() {
        assertInstanceOf(Invalid.class, parse("play"));
        assertInstanceOf(Invalid.class, parse("play 1"));
        assertInstanceOf(Invalid.class, parse("play 1 left"));
        assertInstanceOf(Invalid.class, parse("play 1 melee x"));
        assertInstanceOf(Invalid.class, parse("play 99 melee"));
        assertInstanceOf(Invalid.class, parse("play 1 melee 1 2"));
    }

    @Test
    void passAndUnknownInput() {
        assertEquals(new Submit(new Pass()), parse("pass"));
        assertInstanceOf(Invalid.class, parse("pass now"));
        assertInstanceOf(Invalid.class, parse(""));
        assertInstanceOf(Invalid.class, parse("dance"));
    }
}
