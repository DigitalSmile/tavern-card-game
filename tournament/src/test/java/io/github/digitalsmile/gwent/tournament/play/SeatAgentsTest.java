package io.github.digitalsmile.gwent.tournament.play;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.match.HeadlessMatch;
import io.github.digitalsmile.gwent.ai.match.HeadlessMatch.Options;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Who plays a Character's Seat in a Series: in the game, the Character itself.
@Tag("data")
class SeatAgentsTest {

    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());

    private static Replay match(Agent first, Agent second) {
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var setup = new MatchSetup(RuleSet.STANDARD, 9, velerad.deck().deck(DATA.pool()), zyvik.deck().deck(DATA.pool()));
        return HeadlessMatch.play(ENGINE, setup, first, second, Options.onCopies(5_000)).replay();
    }

    @Test
    void eachCharacterPlaysItselfWithoutADossier() {
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var agents = SeatAgents.characters(ENGINE, 0.02, null);
        var given = match(agents.agent(velerad, 5, Seat.FIRST), agents.agent(zyvik, 6, Seat.SECOND));
        var own = match(velerad.agent(ENGINE, 5, Dossier.EMPTY, 0.02, null),
                zyvik.agent(ENGINE, 6, Dossier.EMPTY, 0.02, null));
        assertEquals(own, given);
    }

    @Test
    void theEffortIsPositive() {
        assertThrows(IllegalArgumentException.class, () -> SeatAgents.characters(ENGINE, 0, null));
        assertThrows(IllegalArgumentException.class, () -> SeatAgents.characters(ENGINE, Double.NaN, null));
    }
}
