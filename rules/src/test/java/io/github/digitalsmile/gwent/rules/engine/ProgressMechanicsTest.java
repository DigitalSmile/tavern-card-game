package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeCounter;
import io.github.digitalsmile.gwent.rules.effect.Effect.CreateRandom;
import io.github.digitalsmile.gwent.rules.effect.Effect.ResetOrder;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.ChargesChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CounterChanged;
import io.github.digitalsmile.gwent.rules.event.Event.PatienceTriggered;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Patience, card counters, order resets, random creation and the Patience/Grace reactions
/// (M2 slice 8, ADR 0018). Ids: player 0's cards in the order added, then player 1's.
class ProgressMechanicsTest {

    /// Patience. Order: damage an enemy unit by its Patience value.
    private static final CardDef PATIENT = unit(701, 2);
    /// Patience (Melee). Order: boost self by 1.
    private static final CardDef MELEE_PATIENT = unit(702, 2);
    /// Whenever a unit's Patience triggers, or a unit triggers Grace, boost self by 1.
    private static final CardDef LISTENER = unit(703, 1);
    /// Grace 3: boost self by 1.
    private static final CardDef GRACEFUL = unit(704, 2);
    /// Cooldown 2 order: boost self by 1.
    private static final CardDef DRILL = unit(705, 2);
    /// Deploy: spawn a random candidate (a unit whose power equals the memo, 3) on this row.
    private static final CardDef CONJURER = unit(706, 1);
    private static final CardDef THREE_A = unit(707, 3);
    private static final CardDef THREE_B = unit(708, 3);
    private static final CardDef FOUR = unit(709, 4);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            PATIENT.id(), CardScript.builder()
                    .patience()
                    .order(OrderSpec.once(), ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.enemyUnits(), (ctx, target) -> ctx.damage(target, ctx.counter()))
                    .build(),
            MELEE_PATIENT.id(), CardScript.builder()
                    .patience((state, self) -> state.zoneOf(self) == Zone.MELEE)
                    .order(OrderSpec.once(), ctx -> ctx.boost(ctx.self(), 1))
                    .build(),
            LISTENER.id(), CardScript.builder()
                    .whenever(Reaction.PATIENCE_TRIGGERED, (ctx, _, _, _) -> ctx.boost(ctx.self(), 1))
                    .whenever(Reaction.GRACE_TRIGGERED, (ctx, _, _, _) -> ctx.boost(ctx.self(), 1))
                    .build(),
            GRACEFUL.id(), CardScript.builder()
                    .grace(3, ctx -> ctx.boost(ctx.self(), 1))
                    .build(),
            DRILL.id(), CardScript.builder()
                    .order(OrderSpec.cooldown(2), ctx -> ctx.boost(ctx.self(), 1))
                    .build(),
            CONJURER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.createRandom(1, 3))
                    .creation(1, (ctx, catalog) -> List.of(THREE_A, FOUR, THREE_B).stream()
                                    .filter(def -> def.power() == ctx.memo()).toList(),
                            (ctx, cardId) -> ctx.spawn(cardId, ctx.side(), ctx.row().orElseThrow()))
                    .build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(PATIENT, MELEE_PATIENT, LISTENER, GRACEFUL,
            DRILL, CONJURER, THREE_A, THREE_B, FOUR));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        resolver.resolve(state, effect, 0, new ArrayList<>(), events);
        return events;
    }

    @Test
    void patienceGrowsAtTheEndOfEachTurnWhileTheOrderIsUnused() {
        // p0: 0 patient (melee), 1, 2, 3 | p1: 4 (9) melee, 5, 6, 7
        var state = Given.state().melee(0, PATIENT).hand(0, unit(1, 1), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1), unit(7, 1)).build();
        state.setCharges(0, 1);
        apply(state, new PlayCard(1, Row.RANGED, 0));
        var events = apply(state, new EndTurn());
        assertTrue(events.contains(new PatienceTriggered(0, 0, 1)));
        apply(state, new PlayCard(5, Row.RANGED, 0));
        assertEquals(0, state.activePlayer());
        apply(state, new PlayCard(2, Row.RANGED, 0));
        apply(state, new EndTurn());
        assertEquals(2, state.counter(0));

        apply(state, new PlayCard(6, Row.RANGED, 0));
        apply(state, new UseOrder(0));
        apply(state, new Choose(List.of(4)));
        assertEquals(7, state.power(4), "damage by the Patience value");
        apply(state, new PlayCard(3, Row.RANGED, 0));
        assertEquals(2, state.counter(0), "a used Order stops the Patience");
    }

    @Test
    void conditionalPatienceAndLockStopIt() {
        // p0: 0 melee patient (ranged), 1 patient (melee, locked), 2 | p1: 3
        var state = Given.state().ranged(0, MELEE_PATIENT).melee(0, PATIENT).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        state.addStatus(1, Status.LOCK);
        apply(state, new PlayCard(2, Row.MELEE, 0));
        apply(state, new EndTurn());
        assertEquals(List.of(0, 0), List.of(state.counter(0), state.counter(1)));
    }

    @Test
    void patienceAndGraceTriggerReactions() {
        // p0: 0 patient, 1 listener, 2 graceful (melee), 3 | p1: 4
        var state = Given.state().melee(0, PATIENT, LISTENER, GRACEFUL).hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        apply(state, new PlayCard(3, Row.RANGED, 0));
        apply(state, new EndTurn());
        assertEquals(2, state.power(1), "Patience triggered once");

        var graced = Given.state().melee(0, LISTENER).hand(0, GRACEFUL).hand(1, unit(4, 1)).build();
        graced.setPower(1, 3);
        apply(graced, new PlayCard(1, Row.MELEE, 1));
        assertEquals(4, graced.power(1), "Grace 3 ran");
        assertEquals(2, graced.power(0), "the listener heard the Grace");
    }

    @Test
    void countersChangeAnywhereAndStayOffTheBoard() {
        var state = Given.state().graveyard(0, PATIENT).deck(0, unit(1, 1)).build();
        assertEquals(List.of(new CounterChanged(0, 0, 3)), resolve(state, new ChangeCounter(9, 0, 3)));
        assertEquals(List.of(new CounterChanged(1, 0, 2)), resolve(state, new ChangeCounter(9, 1, 2)));
        assertEquals(List.of(new CounterChanged(0, 3, 0)), resolve(state, new ChangeCounter(9, 0, -5)), "not below 0");
        assertEquals(List.of(), resolve(state, new ChangeCounter(9, 0, -1)));
        var copy = state.copy();
        assertEquals(state.hash(), copy.hash());
        copy.setCounter(1, 3);
        assertNotEquals(state.hash(), copy.hash());
    }

    @Test
    void anOrderResetGivesTheChargesBackAndEndsTheCooldown() {
        // p0: 0 patient (spent), 1 drill (cooldown 2), 2 | p1: 3
        var state = Given.state().melee(0, PATIENT, DRILL).hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setCharges(0, 0);
        state.setCharges(1, -1);
        state.setCooldown(1, 2);
        assertEquals(List.of(new ChargesChanged(0, 0, 1)), resolve(state, new ResetOrder(9, 0)));
        assertEquals(List.of(new CooldownChanged(1, 2, 0)), resolve(state, new ResetOrder(9, 1)));
        assertEquals(List.of(), resolve(state, new ResetOrder(9, 2)), "not on the board");
    }

    @Test
    void createRandomPicksOneCandidateWithTheMatchPrng() {
        var picked = new ArrayList<Integer>();
        for (long seed = 1; seed <= 20; seed++) {
            // p0: 0 conjurer | p1: 1
            var state = Given.state().seed(seed).hand(0, CONJURER).hand(1, unit(1, 1)).build();
            var replay = state.copy();
            apply(state, new PlayCard(0, Row.MELEE, 0));
            apply(replay, new PlayCard(0, Row.MELEE, 0));
            assertEquals(state.hash(), replay.hash(), "deterministic");
            int spawned = state.cardAt(0, Zone.MELEE, 1);
            assertEquals(3, state.def(spawned).power(), "a candidate for the memo");
            picked.add(state.def(spawned).id());
        }
        assertTrue(picked.contains(THREE_A.id()) && picked.contains(THREE_B.id()), "both candidates come up");
    }

    @Test
    void aTransformResetsTheCounter() {
        var state = Given.state().hand(0, PATIENT).build();
        state.setCounter(0, 4);
        resolve(state, new Transform(9, 0, MELEE_PATIENT.id()));
        assertEquals(0, state.counter(0));
    }
}
