package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The engine-level rule variants of ADR 0036 (docs/rules.md D10, D11, D12, D14, D17), each with
/// the variant off (the standard rules) and on. Ids: player 0's cards in the order added, then
/// player 1's.
class RuleVariantMechanicsTest {

    /// At the end of your turn, boost self by 1.
    private static final CardDef SLEEPER = unit(971, 2);
    /// Order (Charge 1): boost self by 1.
    private static final CardDef CHARGER = unit(972, 2);
    /// Deploy: damage every enemy unit by 1, one after the other in board order.
    private static final CardDef BLASTER = unit(973, 1);
    /// The first time another unit is damaged, its counter records its own power.
    private static final CardDef WATCHER = unit(974, 5);
    /// At the end of the round, return self to your hand.
    private static final CardDef ENDER = unit(975, 1);
    private static final CardDef OTHER = unit(976, 3);
    /// No script: never playable.
    private static final CardDef DUD = special(977);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            SLEEPER.id(), CardScript.builder().turnEnd(ctx -> ctx.boost(ctx.self(), 1)).build(),
            CHARGER.id(), CardScript.builder().order(OrderSpec.charges(1), ctx -> ctx.boost(ctx.self(), 1)).build(),
            BLASTER.id(), CardScript.builder().deploy(ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1))).build(),
            WATCHER.id(), CardScript.builder().whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                if (unit != ctx.self() && ctx.counter() == 0) {
                    ctx.addCounter(ctx.self(), ctx.state().power(ctx.self()));
                }
            }).build(),
            ENDER.id(), CardScript.builder().roundEnd(ctx -> ctx.returnToHand(ctx.self())).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(
            SLEEPER, CHARGER, BLASTER, WATCHER, ENDER, OTHER, DUD));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private static Given given(boolean on, RuleVariant variant) {
        return Given.state().rules(on ? RuleSet.STANDARD.with(variant) : RuleSet.STANDARD);
    }

    private static int indexOf(List<Event> events, Predicate<Event> test) {
        for (int i = 0; i < events.size(); i++) {
            if (test.test(events.get(i))) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void aPassedPlayerGetsAutomaticTurnsOnlyWithTheVariant() {
        for (boolean on : new boolean[]{false, true}) {
            // p0 (passed): 0 sleeper melee, 1 | p1: 2, 3
            var state = given(on, RuleVariant.PASSED_PLAYER_TURNS).melee(0, SLEEPER).hand(0, OTHER)
                    .hand(1, OTHER, OTHER).passed(0).turnOf(1).build();
            var events = apply(state, new PlayCard(2, Row.MELEE, 0));
            assertEquals(on, events.contains(new TurnStarted(0)), "variant " + on);
            assertEquals(on ? 3 : 2, state.power(0), "the passed player's turn end");
            assertEquals(1, state.activePlayer());

            var last = apply(state, new Pass());
            int passed = indexOf(last, e -> e instanceof Passed);
            int roundEnded = indexOf(last, e -> e instanceof RoundEnded);
            assertTrue(passed >= 0 && roundEnded > passed);
            assertFalse(last.subList(passed, roundEnded).contains(new TurnStarted(0)), "no turn after the second pass");
        }
    }

    @Test
    void noPassAfterAnOrderOnlyWithTheVariantAndOnlyWhileACardCanBePlayed() {
        for (boolean on : new boolean[]{false, true}) {
            // p0: 0 charger melee, 1 | p1: 2
            var state = given(on, RuleVariant.NO_PASS_AFTER_ACTION).melee(0, CHARGER).hand(0, OTHER)
                    .hand(1, OTHER).build();
            state.setCharges(0, 1);
            assertTrue(engine.isLegal(state, new Pass()), "before the Order");
            apply(state, new UseOrder(0));
            assertEquals(!on, engine.isLegal(state, new Pass()), "variant " + on);
            assertEquals(!on, engine.legalActions(state).contains(new Pass()));
        }
        // p0: 0 charger melee, 1 unplayable special | p1: 2
        var stuck = given(true, RuleVariant.NO_PASS_AFTER_ACTION).melee(0, CHARGER).hand(0, DUD).hand(1, OTHER).build();
        stuck.setCharges(0, 1);
        apply(stuck, new UseOrder(0));
        assertTrue(engine.isLegal(stuck, new Pass()), "nothing can be played: the pass stays");
    }

    @Test
    void reactionsWaitForTheWholeAbilityOnlyWithTheVariant() {
        for (boolean on : new boolean[]{false, true}) {
            // p0: 0 blaster, 1 | p1: 2 (3) melee, 3 watcher (5) melee, 4
            var state = given(on, RuleVariant.REACTIONS_AFTER_ABILITY).hand(0, BLASTER, OTHER)
                    .melee(1, OTHER, WATCHER).hand(1, OTHER).build();
            apply(state, new PlayCard(0, Row.MELEE, 0));
            assertEquals(List.of(2, 4), List.of(state.power(2), state.power(3)));
            assertEquals(on ? 4 : 5, state.counter(3), "the watcher reacted after the whole Deploy: variant " + on);
        }
    }

    @Test
    void tiesAreBrokenAtRandomOnlyWithTheVariant() {
        var standard = Given.state().hand(0, OTHER).hand(1, OTHER).build();
        long hash = standard.hash();
        for (int i = 0; i < 20; i++) {
            assertEquals(10, Board.pickTied(standard, List.of(10, 20)).orElseThrow());
        }
        assertEquals(hash, standard.hash(), "no random draw without the variant");

        var picks = new HashSet<Integer>();
        var random = given(true, RuleVariant.RANDOM_TIES).hand(0, OTHER).hand(1, OTHER).seed(5).build();
        for (int i = 0; i < 40; i++) {
            picks.add(Board.pickTied(random, List.of(10, 20)).orElseThrow());
        }
        assertEquals(Set.of(10, 20), picks);
        assertEquals(30, Board.pickTied(random, List.of(30)).orElseThrow(), "no tie, no draw");
        assertTrue(Board.pickTied(random, List.of()).isEmpty());
    }

    @Test
    void lockedUnitsRunTheirRoundEndOnlyWithTheVariant() {
        for (boolean on : new boolean[]{false, true}) {
            // p0: 0 ender (Locked) melee, 1 | p1: 2
            var state = given(on, RuleVariant.LOCKED_ROUND_END).melee(0, ENDER).hand(0, OTHER).hand(1, OTHER).build();
            state.addStatus(0, Status.LOCK);
            apply(state, new Pass());
            apply(state, new Pass());
            assertEquals(on ? Zone.HAND : Zone.GRAVEYARD, state.zoneOf(0), "variant " + on);
        }
    }
}
