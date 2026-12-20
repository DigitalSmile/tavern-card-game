package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.eval.Evaluator;
import io.github.digitalsmile.tavern.ai.habit.CardTest;
import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.ai.habit.Lean;
import io.github.digitalsmile.tavern.ai.habit.Move;
import io.github.digitalsmile.tavern.ai.habit.Prior;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;
import io.github.digitalsmile.tavern.ai.policy.PassPolicy;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeSearchTest {

    private final Engine engine = TestScripts.engine();

    private TreeSearch search(Budget budget, ActionFilter filter, Prior prior) {
        return new TreeSearch(engine, new Evaluator(), PassPolicy.DEFAULT, filter, prior, budget, 0);
    }

    private TreeSearch search(Budget budget) {
        return search(budget, ActionFilter.NONE, Prior.NONE);
    }

    private static int played(TreeSearch.Result result) {
        return ((PlayCard) result.action()).instanceId();
    }

    @Test
    void playsTheStrongerUnit() {
        // given: a 2 (id 0) and a 7 (id 1) in hand, the opponent with a 1
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).deck(1, unit(9, 1)).build();
        // when
        var result = search(new Budget(300, 0, 0)).search(state, 0, Pcg32.seeded(1), null);
        // then
        assertEquals(1, played(result));
        assertEquals(300, result.iterations());
        assertEquals(result.action(), result.root().getFirst().action(), "the most visited");
    }

    @Test
    void answersItsOwnChoice() {
        // given: Thunder played (damage a unit by 5): the own 5 (id 1) or the enemy 5 (id 2)
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 5)).melee(1, unit(2, 5))
                .hand(1, unit(9, 1)).build();
        engine.apply(state, new PlaySpecial(0));
        // then
        assertEquals(new Choose(List.of(2)), search(new Budget(100, 0, 0)).search(state, 0, Pcg32.seeded(1), null)
                .action());
    }

    @Test
    void passesAheadOfAPassedOpponent() {
        // given: decks for the next rounds, so that playing the 5 does not end the match at once
        var state = Given.state().melee(0, unit(1, 9)).hand(0, unit(2, 5)).deck(0, unit(4, 3), unit(4, 3), unit(4, 3))
                .melee(1, unit(3, 4)).deck(1, unit(4, 3), unit(4, 3), unit(4, 3)).passed(1).build();
        assertInstanceOf(Pass.class, search(new Budget(200, 0, 0)).search(state, 0, Pcg32.seeded(1), null).action());
    }

    @Test
    void playsOnBehindAPassedOpponentWhenItCanTakeTheLead() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 5)).melee(1, unit(3, 6)).passed(1).build();
        assertEquals(1, played(search(new Budget(200, 0, 0)).search(state, 0, Pcg32.seeded(1), null)));
    }

    @Test
    void keepsToItsFilter() {
        // given: the 7 (id 1) is barred
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).deck(1, unit(9, 1)).build();
        ActionFilter no7 = (position, me, legal) -> legal.stream()
                .filter(action -> !(action instanceof PlayCard(int id, var _, int _) && id == 1)).toList();
        // when
        var result = search(new Budget(300, 0, 0), no7, Prior.NONE).search(state, 0, Pcg32.seeded(1), null);
        // then
        assertEquals(0, played(result));
        assertTrue(result.root().stream().noneMatch(visit -> visit.action() instanceof PlayCard(int id, var _, int _)
                && id == 1));
    }

    @Test
    void aLowBudgetFollowsItsHabits() {
        // given: two 5s that only their keyword tells apart (ids 0, 1)
        var plain = card(41, Set.of());
        var engineCard = card(42, Set.of("cooldown"));
        var state = Given.state().hand(0, plain, engineCard).hand(1, unit(9, 1)).deck(1, unit(9, 1)).build();
        var likesEngines = Prior.of(List.of(new Habit("engines", List.of(new Lean(Move.PLAY,
                new CardTest(Set.of("cooldown"), Set.of(), Optional.empty(), Optional.empty()), 0.5)))));
        var dislikesEngines = Prior.of(List.of(new Habit("no engines", List.of(new Lean(Move.PLAY,
                new CardTest(Set.of("cooldown"), Set.of(), Optional.empty(), Optional.empty()), -0.5)))));
        var budget = new Budget(60, 0, 0.9);
        // then
        for (long seed = 1; seed <= 3; seed++) {
            assertEquals(1, played(search(budget, ActionFilter.NONE, likesEngines)
                    .search(state, 0, Pcg32.seeded(seed), null)));
            assertEquals(0, played(search(budget, ActionFilter.NONE, dislikesEngines)
                    .search(state, 0, Pcg32.seeded(seed), null)));
        }
    }

    @Test
    void sameSeedSameSearch() {
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7), unit(3, 4)).hand(1, unit(9, 1), unit(9, 6))
                .deck(1, unit(9, 3)).build();
        var budget = new Budget(200, 2, 0.5);
        assertEquals(search(budget).search(state, 0, Pcg32.seeded(5), null),
                search(budget).search(state, 0, Pcg32.seeded(5), null));
    }

    @Test
    void doesNotPeekAtHiddenCards() {
        // given: the same position twice, but player 1 holds a different card
        var a = Given.state().hand(0, unit(1, 3), unit(2, 6)).hand(1, unit(3, 9)).deck(1, unit(4, 1)).build();
        var b = a.copy();
        b.moveCard(2, 1, Zone.DECK);
        b.moveCard(3, 1, Zone.HAND);
        var budget = new Budget(200, 1, 0.5);
        // then: same seed, same search
        assertEquals(search(budget).search(a, 0, Pcg32.seeded(7), null),
                search(budget).search(b, 0, Pcg32.seeded(7), null));
    }

    @Test
    void theTimeCapStopsTheSearchWhereAClockIsGiven() {
        // given: a clock that moves a second each time it is read, and a cap of 1.5 s
        var state = Given.state().hand(0, unit(1, 2), unit(2, 7)).hand(1, unit(9, 1)).build();
        var now = new AtomicLong();
        var capped = new Budget(1_000, 0, 0).capped(Duration.ofMillis(1500));
        // when
        var result = search(capped).search(state, 0, Pcg32.seeded(1), () -> now.addAndGet(1_000_000_000L));
        // then: the first look at the clock after the start is past the cap
        assertEquals(TreeSearch.CLOCK_EVERY * 2, result.iterations());
        assertEquals(1_000, search(capped).search(state, 0, Pcg32.seeded(1), null).iterations());
    }

    @Test
    void aSingleActionNeedsNoSearch() {
        var state = Given.state().hand(0, unit(1, 2)).passed(1).build();
        ActionFilter onlyPass = (position, me, legal) -> List.of(new Pass());
        var result = search(new Budget(100, 0, 0), onlyPass, Prior.NONE).search(state, 0, Pcg32.seeded(1), null);
        assertEquals(new Pass(), result.action());
        assertEquals(0, result.iterations());
    }

    @Test
    void searchesOnlyTheActingPlayersDecisionInPlay() {
        GameState state = Given.state().hand(0, unit(1, 2)).build();
        assertThrows(IllegalArgumentException.class,
                () -> search(new Budget(10, 0, 0)).search(state, 1, Pcg32.seeded(1), null));
        var mulligan = Given.state().mulliganOf(0, 1).hand(0, unit(1, 2)).deck(0, unit(2, 3)).build();
        assertThrows(IllegalArgumentException.class,
                () -> search(new Budget(10, 0, 0)).search(mulligan, 0, Pcg32.seeded(1), null));
    }

    private static CardDef card(int id, Set<String> keywords) {
        return new CardDef(id, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 5, 0, 4,
                List.of(), keywords, id, false, true);
    }
}
