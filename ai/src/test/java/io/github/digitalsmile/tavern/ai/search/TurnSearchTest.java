package io.github.digitalsmile.tavern.ai.search;

import io.github.digitalsmile.tavern.ai.eval.Evaluator;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnSearchTest {

    private final Engine engine = TestScripts.engine();
    private final TurnSearch search = new TurnSearch(engine, new Evaluator(), TurnSearch.DEFAULT_BUDGET);

    @Test
    void playsTheStrongerUnitAndKeepsThePassLineApart() {
        // given: a 2 (id 0) and a 7 (id 1) in hand
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).build();
        // when
        var result = search.search(state, 0);
        // then
        var play = result.play().orElseThrow();
        assertInstanceOf(PlayCard.class, play.first());
        assertEquals(1, ((PlayCard) play.first()).instanceId());
        assertEquals(7, play.margin());
        var pass = result.pass().orElseThrow();
        assertEquals(List.of(new Pass()), pass.actions());
        assertEquals(1.0, pass.value() - play.value(), 1e-9, "a kept card (8) is worth more than a 7 this turn");
        assertEquals(play, result.best());
    }

    @Test
    void aFilterHoldsAtEveryOwnDecisionOfTheLine() {
        // given: a Ballista (id 0) with its charge, a 2 (id 1) and a 7 (id 2) in hand, an enemy 1 (id 3);
        // the filter bars the 7 and the order
        var state = Given.state().melee(0, TestScripts.BALLISTA).hand(0, unit(1, 2), unit(2, 7))
                .melee(1, unit(3, 1)).hand(1, unit(9, 1)).build();
        state.setCharges(0, 1);
        ActionFilter filter = (position, me, legal) -> legal.stream()
                .filter(action -> !(action instanceof UseOrder) && !(action instanceof PlayCard(int id, var _, int _)
                        && id == 2)).toList();
        var filtered = new TurnSearch(engine, new Evaluator(), TurnSearch.DEFAULT_BUDGET, filter);
        // when
        var line = filtered.search(state, 0).play().orElseThrow();
        // then
        assertEquals(1, ((PlayCard) line.first()).instanceId());
        assertTrue(line.actions().stream().noneMatch(action -> action instanceof UseOrder), line.actions().toString());
    }

    @Test
    void answersItsOwnChoiceInsideTheLine() {
        // given: Thunder (id 0, damage a unit by 5), an own 5 (id 1) and an enemy 5 (id 2)
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 5))
                .melee(1, unit(2, 5)).hand(1, unit(9, 1)).build();
        // when
        var line = search.search(state, 0).play().orElseThrow();
        // then
        assertEquals(List.of(new PlaySpecial(0), new Choose(List.of(2))), line.actions());
        assertEquals(5, line.margin());
    }

    @Test
    void usesAnOrderWorthMoreThanItsCharge() {
        // given: a Ballista (id 0, order: damage an enemy unit by 1) with its charge, a 1 in hand,
        // and an enemy 1 (id 2)
        var state = Given.state().melee(0, TestScripts.BALLISTA).hand(0, unit(1, 1))
                .melee(1, unit(2, 1)).hand(1, unit(9, 1)).build();
        state.setCharges(0, 1);
        // when
        var line = search.search(state, 0).play().orElseThrow();
        // then
        assertTrue(line.actions().contains(new UseOrder(0)), line.actions().toString());
        assertEquals(3 + 1, line.margin());
    }

    @Test
    void aTinyBudgetStillTriesEveryRootAction() {
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).build();
        var tiny = new TurnSearch(engine, new Evaluator(), 1);
        var result = tiny.search(state, 0);
        assertEquals(5, result.nodes(), "4 plays and a pass");
        assertEquals(1, ((PlayCard) result.play().orElseThrow().first()).instanceId());
    }

    @Test
    void aMemoryAnswersTheNextDecisionOfAFullySearchedLine() {
        // given: Thunder (id 0, damage a unit by 5) against an enemy 5 (id 2), searched completely
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 5))
                .melee(1, unit(2, 5)).hand(1, unit(9, 1)).build();
        var memory = new TurnSearch.Memory();
        var first = search.search(state, 0, memory);
        assertTrue(first.nodes() > 0);
        // when: the special is played and its target is asked for
        var next = state.copy();
        engine.apply(next, first.best().first());
        var second = search.search(next, 0, memory);
        // then: the answer comes from the memory, without a node
        assertEquals(0, second.nodes());
        assertEquals(first.best().actions().subList(1, 2), second.best().actions());
        assertTrue(memory.size() >= 2);
    }

    @Test
    void aPositionTheBudgetCutShortIsSearchedAgain() {
        // given: Thunder's target choice lies beyond a budget of one action
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 5))
                .melee(1, unit(2, 5)).hand(1, unit(9, 1)).build();
        var tiny = new TurnSearch(engine, new Evaluator(), 1);
        var memory = new TurnSearch.Memory();
        // then
        assertEquals(2, tiny.search(state, 0, memory).nodes(), "the special and a pass");
        assertEquals(2, tiny.search(state, 0, memory).nodes(), "an incomplete position is not reused");
        assertTrue(search.search(state, 0, memory).nodes() > 2, "a larger budget searches the choice");
        assertEquals(0, search.search(state, 0, memory).nodes(), "a complete position is reused");
    }

    @Test
    void withoutAMemorySearchesStartAfresh() {
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).build();
        int nodes = search.search(state, 0).nodes();
        assertTrue(nodes > 0);
        assertEquals(nodes, search.search(state, 0).nodes());
    }

    @Test
    void theSearchedStateIsNotChanged() {
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(1, unit(2, 5)).hand(1, unit(9, 1)).build();
        long before = state.hash();
        search.search(state, 0);
        assertEquals(before, state.hash());
    }

    @Test
    void onlyTheActivePlayerCanBeSearched() {
        var state = Given.state().hand(0, unit(1, 2)).build();
        assertThrows(IllegalArgumentException.class, () -> search.search(state, 1));
        assertThrows(IllegalArgumentException.class, () -> new TurnSearch(engine, new Evaluator(), 0));
    }

    @Test
    void anOpponentChoiceInsideTheTurnIsAssumedToBeTheirBest() {
        // given: Thunder (id 0) can kill the enemy Avenger (id 3, Deathwish: its controller damages
        // an enemy unit by 2); player 0 has a 1 (id 1) and a 9 (id 2) on the board
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 1), unit(3, 9))
                .melee(1, TestScripts.AVENGER).hand(1, unit(9, 1)).build();
        // when
        var line = search.search(state, 0).play().orElseThrow();
        // then: player 1 answers by damaging the 9 (costs 2 points), not by killing the 1
        assertEquals(List.of(new PlaySpecial(0), new Choose(List.of(3)), new Choose(List.of(2))), line.actions());
        assertEquals(1 + 7, line.margin());
    }
}
