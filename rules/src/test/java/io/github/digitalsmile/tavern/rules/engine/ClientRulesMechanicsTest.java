package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeCooldown;
import io.github.digitalsmile.tavern.rules.effect.Effect.Damage;
import io.github.digitalsmile.tavern.rules.effect.Effect.PutInDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReturnToHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.ShuffleIntoDeck;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The rules the client research settled from patch notes and tooltips (ADR 0035,
/// docs/rules.md D1–D7): Timers before every other turn-end effect, Patience per turn, Grace-gated
/// Orders, Lock against cooldown reductions, Doomed cards leaving the board, and created plays that
/// wait behind the queue. Ids: player 0's cards in the order added, then player 1's.
class ClientRulesMechanicsTest {

    /// Timer 1: Summon a Sleeper from your deck to your melee row.
    private static final CardDef PORTAL = unit(961, 1);
    /// At the end of your turn, boost self by 1.
    private static final CardDef SLEEPER = unit(962, 2);
    /// Patience. Order: boost self by 1.
    private static final CardDef PATIENT = unit(963, 1);
    /// Patience. Order: boost self by 1. Cooldown: 2.
    private static final CardDef COOLER = unit(964, 1);
    /// Order (Grace 5): boost self by 1.
    private static final CardDef GRACEFUL = unit(965, 3);
    /// Deploy: Spawn and play a Herald, then boost self by 1.
    private static final CardDef SPAWNER = unit(966, 1);
    private static final CardDef HERALD = unit(967, 2);
    private static final CardDef OTHER = unit(968, 3);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            PORTAL.id(), CardScript.builder().timer(1, ctx -> ctx.deck().stream()
                    .filter(id -> ctx.state().def(id).id() == SLEEPER.id()).findFirst()
                    .ifPresent(id -> ctx.summon(id, Row.MELEE))).build(),
            SLEEPER.id(), CardScript.builder().turnEnd(ctx -> ctx.boost(ctx.self(), 1)).build(),
            PATIENT.id(), CardScript.builder().patience()
                    .order(OrderSpec.once(), ctx -> ctx.boost(ctx.self(), 1)).build(),
            COOLER.id(), CardScript.builder().patience()
                    .order(OrderSpec.cooldown(2), ctx -> ctx.boost(ctx.self(), 1)).build(),
            GRACEFUL.id(), CardScript.builder()
                    .graceOrder(5, OrderSpec.once(), ctx -> ctx.boost(ctx.self(), 1)).build(),
            SPAWNER.id(), CardScript.builder().deploy(ctx -> {
                ctx.createAndPlay(HERALD.id());
                ctx.boost(ctx.self(), 1);
            }).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(
            PORTAL, SLEEPER, PATIENT, COOLER, GRACEFUL, SPAWNER, HERALD, OTHER));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CATALOG);

    private static int indexOf(List<Event> events, Predicate<Event> test) {
        for (int i = 0; i < events.size(); i++) {
            if (test.test(events.get(i))) {
                return i;
            }
        }
        throw new AssertionError("no such event in " + events);
    }

    @Test
    void timersFireBeforeEveryOtherTurnEndAndTheirSummonsStillEndTheTurn() {
        // p0: deck 0 sleeper, 1 sleeper melee, 2 portal, 3 | p1: 4
        var state = Given.state().deck(0, SLEEPER).melee(0, SLEEPER).hand(0, PORTAL, OTHER).hand(1, OTHER).build();
        var events = harness.apply(state, new PlayCard(2, Row.MELEE, 1));
        int timer = indexOf(events, e -> e.equals(new AbilityTriggered(2, Trigger.TIMER)));
        int leftUnit = indexOf(events, e -> e.equals(new AbilityTriggered(1, Trigger.TURN_END)));
        assertTrue(timer < leftUnit, "the Timer comes first, though the unit left of it is earlier in board order");
        assertEquals(Zone.MELEE, state.zoneOf(0), "summoned by the Timer");
        assertEquals(List.of(3, 3), List.of(state.power(1), state.power(0)), "the summoned unit ends the turn too");
        assertEquals(1, state.activePlayer(), "turn over");
    }

    @Test
    void patienceGrowsWhenTheOrderWasNotUsedThisTurn() {
        // p0: 0 patient (spent) melee, 1 cooler melee, 2 | p1: 3
        var state = Given.state().melee(0, PATIENT, COOLER).hand(0, OTHER).hand(1, OTHER).build();
        state.setCharges(0, 0);
        state.setCharges(1, -1);
        harness.apply(state, new UseOrder(1));
        harness.apply(state, new PlayCard(2, Row.RANGED, 0));
        assertEquals(1, state.activePlayer(), "turn over");
        assertEquals(1, state.counter(0), "a spent Order is unused this turn: grows");
        assertEquals(0, state.counter(1), "its Order was used this turn: doesn't grow");
    }

    @Test
    void anOrderBehindAGraceStaysUsableOnceTheGraceWasMet() {
        // p0: 0 graceful melee, 1 | p1: 2
        var state = Given.state().melee(0, GRACEFUL).hand(0, OTHER).hand(1, OTHER).build();
        state.setCharges(0, 1);
        state.setPower(0, 6);
        assertFalse(harness.engine().isLegal(state, new UseOrder(0)),
                "power alone doesn't open it: the Grace must trigger");
        harness.resolveUnchecked(state, new Damage(9, 0, 3, false));
        harness.resolveUnchecked(state, new Boost(9, 0, 2));
        assertEquals(5, state.power(0));
        harness.resolveUnchecked(state, new Damage(9, 0, 4, false));
        assertEquals(1, state.power(0));
        assertTrue(harness.engine().isLegal(state, new UseOrder(0)), "met once, it stays usable below the threshold");
        harness.apply(state, new UseOrder(0));
        assertEquals(2, state.power(0));
    }

    @Test
    void aLockedUnitsCooldownIsNotReduced() {
        // p0: 0 cooler melee, 1 | p1: 2
        var state = Given.state().melee(0, COOLER).hand(0, OTHER).hand(1, OTHER).build();
        state.setCooldown(0, 2);
        state.addStatus(0, Status.LOCK);
        harness.resolveUnchecked(state, new ChangeCooldown(9, 0, -1));
        assertEquals(2, state.cooldown(0), "Locked");
        harness.resolveUnchecked(state, new ChangeCooldown(9, 0, 1));
        assertEquals(3, state.cooldown(0), "an increase still applies");
        state.removeStatus(0, Status.LOCK);
        harness.resolveUnchecked(state, new ChangeCooldown(9, 0, -1));
        assertEquals(2, state.cooldown(0));
    }

    @Test
    void aDoomedUnitLeavingTheBoardIsBanished() {
        // p0: 0..3 other melee, 4 | p1: 5
        var state = Given.state().melee(0, OTHER, OTHER, OTHER, OTHER).hand(0, OTHER).hand(1, OTHER).build();
        for (int id = 0; id < 3; id++) {
            state.addStatus(id, Status.DOOMED);
        }
        harness.resolveUnchecked(state, new ReturnToHand(9, 0));
        harness.resolveUnchecked(state, new ShuffleIntoDeck(9, 1));
        harness.resolveUnchecked(state, new PutInDeck(9, 2, true));
        harness.resolveUnchecked(state, new ReturnToHand(9, 3));
        assertEquals(List.of(Zone.BANISHED, Zone.BANISHED, Zone.BANISHED, Zone.HAND),
                Arrays.stream(new int[]{0, 1, 2, 3}).mapToObj(state::zoneOf).toList());
    }

    @Test
    void aCreatedPlayWaitsBehindTheRestOfTheAbility() {
        // p0: 0 spawner, 1 | p1: 2
        var state = Given.state().hand(0, SPAWNER, OTHER).hand(1, OTHER).build();
        var events = harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        int boost = indexOf(events, e -> e instanceof PowerChanged(int id, _, _, _, _) && id == 0);
        int created = indexOf(events, e -> e instanceof CardCreated(_, int cardId, _, _) && cardId == HERALD.id());
        assertTrue(boost < created, "the boost after the Spawn and play resolves first");
        int herald = ((CardCreated) events.get(created)).instanceId();
        harness.apply(state, new Choose(List.of(Row.RANGED.ordinal())));
        assertEquals(Zone.RANGED, state.zoneOf(herald));
    }
}
