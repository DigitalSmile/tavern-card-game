package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.effect.Effect.GraceReached;
import io.github.digitalsmile.tavern.rules.effect.Effect.React;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReactInZone;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactionDispatcherTest {

    private final ReactionDispatcher dispatcher = new ReactionDispatcher(ScriptTable.of(TestScripts.SCRIPTS),
            TestScripts.CATALOG, new CardScript[CardScripts.MAX_INFUSIONS], List.of());
    private final List<Effect> out = new ArrayList<>();

    @Test
    void aBoardCardHearsAnotherUnitsPlayButNotItsOwn() {
        // given
        var state = Given.state().melee(0, TestScripts.CHEERLEADER, TestScripts.STRIKER).build();
        // when
        dispatcher.listen(state, Reaction.UNIT_PLAYED, 0, 0, 0, out);
        dispatcher.listen(state, Reaction.UNIT_PLAYED, 0, 1, 0, out);
        // then
        assertEquals(List.of(new React(0, Reaction.UNIT_PLAYED, 0, 1, 0)), out);
    }

    @Test
    void aLockedBoardCardHearsNothing() {
        // given
        var state = Given.state().melee(0, TestScripts.CHEERLEADER, TestScripts.STRIKER).build();
        state.addStatus(0, Status.LOCK);
        // when
        dispatcher.listen(state, Reaction.UNIT_PLAYED, 0, 1, 0, out);
        // then
        assertTrue(out.isEmpty());
    }

    @Test
    void theRowsAreHeardBeforeTheZonesScriptsReactFrom() {
        // given
        var state = Given.state().melee(0, TestScripts.STRIKER, TestScripts.CHEERLEADER).hand(0, TestScripts.SQUIRE)
                .build();
        // when
        dispatcher.reactions(state, List.of(new CardPlayed(0, 0, TestScripts.STRIKER.id(), Row.MELEE, 0)), out);
        // then
        assertEquals(List.of(new React(1, Reaction.UNIT_PLAYED, 0, 0, 0),
                new ReactInZone(2, Zone.HAND, Reaction.UNIT_PLAYED, 0, 0, 0)), out);
    }

    @Test
    void aGraceIsQueuedOnceWhenThePowerReachesItsThreshold() {
        // given
        var state = Given.state().melee(0, TestScripts.ASPIRANT).build();
        dispatcher.reactions(state, List.of(), out);
        assertTrue(out.isEmpty());
        state.setPower(0, 6);
        // when
        dispatcher.reactions(state, List.of(), out);
        dispatcher.reactions(state, List.of(), out);
        // then
        assertEquals(List.of(new GraceReached(0, 0)), out);
    }
}
