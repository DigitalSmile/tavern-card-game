package io.github.digitalsmile.tavern.ai.policy;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ActionFilterTest {

    private static final List<Action> LEGAL = List.of(new UseLeader(), new EndTurn(), new Pass());

    private static ActionFilter dropping(Action dropped) {
        return (state, me, legal) -> legal.stream().filter(action -> !action.equals(dropped)).toList();
    }

    @Test
    void noneLetsEverythingThrough() {
        assertEquals(LEGAL, ActionFilter.NONE.apply(Given.state().build(), 0, LEGAL));
    }

    @Test
    void aFilterNeverLeavesAPlayerWithoutAnAction() {
        ActionFilter nothing = (state, me, legal) -> List.of();
        assertEquals(LEGAL, nothing.apply(Given.state().build(), 0, LEGAL));
    }

    @Test
    void filtersRunInTurnAndEachStepKeepsAnAction() {
        var state = Given.state().build();
        var both = ActionFilter.all(List.of(dropping(new UseLeader()), dropping(new Pass())));
        assertEquals(List.of(new EndTurn()), both.apply(state, 0, LEGAL));
        var last = List.<Action>of(new Pass());
        assertEquals(last, both.apply(state, 0, last));
        assertEquals(LEGAL, ActionFilter.all(List.of()).apply(state, 0, LEGAL));
    }
}
