package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.Boost;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.gwent.rules.effect.Effect.Continue;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.effect.Effect.Forget;
import io.github.digitalsmile.gwent.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.gwent.rules.effect.Effect.GainCharges;
import io.github.digitalsmile.gwent.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveToHand;
import io.github.digitalsmile.gwent.rules.effect.Effect.Remember;
import io.github.digitalsmile.gwent.rules.effect.Effect.RemoveStatus;
import io.github.digitalsmile.gwent.rules.effect.Effect.SendToGraveyard;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetPower;
import io.github.digitalsmile.gwent.rules.effect.Effect.ShuffleDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.Summon;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.gwent.rules.event.Event.OptionRequested;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The primitives of M2 slice 22 (the last in-scope cards, ADR 0034): banked charges, the targeted
/// reaction, optional and yes/no questions, deck shuffles, remembered cards, fixed power and power that
/// follows armor, moves into either player's graveyard and hand, the Spying and Order histories, and
/// statuses that wait off the board. Ids: player 0's cards in the order added, then player 1's.
class LastCardsMechanicsTest {

    /// Order (Charge 1): boost self by 1.
    private static final CardDef CHARGER = unit(941, 2);
    /// Order: choose a unit; "you may" (optional) up to 2 picks, each boosted by 1. Whenever targeted,
    /// its counter grows.
    private static final CardDef PICKER = unit(942, 3);
    /// Deploy: ask yes/no; yes boosts self by 5. Its power can't be changed by other abilities.
    private static final CardDef STUBBORN = unit(943, 4);
    /// Power always equals armor.
    private static final CardDef SHELL = unit(944, 1);
    /// Deploy: boost self by 1 (to see a Locked play skip it).
    private static final CardDef GREETER = unit(945, 2);
    private static final CardDef OTHER = unit(946, 3);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            CHARGER.id(), CardScript.builder().order(OrderSpec.charges(1), ctx -> ctx.boost(ctx.self(), 1)).build(),
            PICKER.id(), CardScript.builder()
                    .order(OrderSpec.once(), ctx -> ctx.chooseUpToOptional(1, 2))
                    .choice(1, EffectContext::otherUnits, (ctx, unit) -> ctx.boost(unit, 1))
                    .whenever(Reaction.TARGETED, (ctx, _, unit, _) -> {
                        if (unit == ctx.self()) {
                            ctx.addCounter(ctx.self(), 1);
                        }
                    })
                    .build(),
            STUBBORN.id(), CardScript.builder()
                    .fixedPower()
                    .deploy(ctx -> ctx.ask(1))
                    .choice(1, _ -> EffectContext.YES_NO, (ctx, yes) -> {
                        if (yes == 1) {
                            ctx.boost(ctx.self(), 5);
                        }
                    })
                    .build(),
            SHELL.id(), CardScript.builder().powerIsArmor().build(),
            GREETER.id(), CardScript.builder().deploy(ctx -> ctx.boost(ctx.self(), 1)).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(CHARGER, PICKER, STUBBORN, SHELL, GREETER, OTHER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// Resolves `effect` and everything it causes, reactions included.
    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        var queue = new ArrayList<Effect>(List.of(effect));
        while (!queue.isEmpty()) {
            var produced = new ArrayList<Effect>();
            var happened = new ArrayList<Event>();
            resolver.resolve(state, queue.removeFirst(), 0, produced, happened);
            resolver.reactions(state, happened, produced);
            events.addAll(happened);
            queue.addAll(0, produced);
        }
        return events;
    }

    @Test
    void chargesGivenOffTheBoardWaitForIt() {
        // p0: deck 0 charger, 1 other | p1: 2
        var state = Given.state().deck(0, CHARGER, OTHER).hand(0, OTHER).hand(1, OTHER).build();
        resolve(state, new GainCharges(9, 0, 2));
        resolve(state, new GainCharges(9, 1, 2));
        assertEquals(List.of(2, 0), List.of(state.bankedCharges(0), state.bankedCharges(1)), "only a charged Order banks");
        resolve(state, new Summon(9, 0, 0, Row.MELEE));
        assertEquals(List.of(1 + 2, 0), List.of(state.charges(0), state.bankedCharges(0)));
        InvariantChecker.requireValid(state);
    }

    @Test
    void anOptionalQuestionCanBeDeclinedAndChosenTargetsAreReactedTo() {
        // p0: 0 picker melee, 1 other melee, 2 | p1: 3 picker melee, 4
        var state = Given.state().melee(0, PICKER, OTHER).hand(0, OTHER).melee(1, PICKER).hand(1, OTHER).build();
        state.setCharges(0, 1);
        apply(state, new UseOrder(0));
        var choice = state.pendingChoice().orElseThrow();
        assertEquals(List.of(1, 3, PendingChoice.DECLINE), choice.options());
        apply(state, new Choose(List.of(3)));
        assertEquals(List.of(4, 1), List.of(state.power(3), state.counter(3)), "boosted and targeted");
        assertTrue(state.pendingChoice().orElseThrow().options().contains(PendingChoice.DECLINE));
        apply(state, new Choose(List.of(PendingChoice.DECLINE)));
        assertTrue(state.pendingChoice().isEmpty(), "declined: no second pick");
        assertEquals(3, state.power(1));
    }

    @Test
    void aYesNoQuestionAndAPowerThatOtherAbilitiesCannotChange() {
        // p0: 0 stubborn, 1 | p1: 2
        var state = Given.state().hand(0, STUBBORN, OTHER).hand(1, OTHER).build();
        var events = apply(state, new PlayCard(0, Row.MELEE, 0));
        var choice = state.pendingChoice().orElseThrow();
        assertEquals(List.of(ChoiceKind.OPTION, EffectContext.YES_NO), List.of(choice.kind(), choice.options()));
        assertTrue(events.contains(new OptionRequested(0, 0, EffectContext.YES_NO)));
        apply(state, new Choose(List.of(1)));
        assertEquals(4 + 5, state.power(0), "its own boost changes it");
        resolve(state, new Boost(9, 0, 3));
        resolve(state, new Damage(9, 0, 4, false));
        resolve(state, new SetPower(9, 0, 1));
        resolve(state, new ChangeVitality(9, 0, -2));
        state.setArmor(0, 2);
        resolve(state, new Damage(9, 0, 1, false));
        assertEquals(List.of(9, 1), List.of(state.power(0), state.armor(0)), "armor still takes damage");
    }

    @Test
    void aPowerThatFollowsTheArmor() {
        // p0: 0 shell (armor 6), 1 | p1: 2
        var state = Given.state().hand(0, SHELL, OTHER).hand(1, OTHER).build();
        state.setArmor(0, 6);
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(6, state.power(0));
        resolve(state, new Boost(9, 0, 3));
        assertEquals(6, state.power(0), "a boost doesn't hold");
        resolve(state, new Damage(9, 0, 2, false));
        assertEquals(List.of(4, 4), List.of(state.armor(0), state.power(0)));
        resolve(state, new GainArmor(9, 0, 3));
        assertEquals(7, state.power(0));
        resolve(state, new Damage(9, 0, 7, false));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "no armor, no power");
    }

    @Test
    void decksShuffleAndCardsRememberOthers() {
        // p0: deck 0..5, 6 | p1: 7
        var state = Given.state().deck(0, OTHER, OTHER, OTHER, OTHER, OTHER, OTHER).hand(0, OTHER).hand(1, OTHER)
                .seed(3).build();
        var before = state.cards(0, Zone.DECK);
        var events = resolve(state, new ShuffleDeck(9, 0));
        assertTrue(events.contains(new DeckShuffled(0)));
        assertFalse(Arrays.equals(before, state.cards(0, Zone.DECK)));
        resolve(state, new Remember(6, 6, 2));
        resolve(state, new Remember(6, 6, 4));
        resolve(state, new Remember(6, 6, 2));
        assertEquals(List.of(2, 4), state.remembered(6));
        resolve(state, new Forget(6, 6, 2));
        assertEquals(List.of(4), state.remembered(6));
        assertEquals(List.of(4), state.copy().remembered(6));
    }

    @Test
    void cardsMoveIntoEitherPlayersGraveyardAndBackToAHand() {
        // p0: 0 other melee, 1 hand | p1: 2
        var state = Given.state().melee(0, OTHER).hand(0, OTHER).hand(1, OTHER).build();
        state.setPower(0, 7);
        resolve(state, new SendToGraveyard(9, 0, 1));
        resolve(state, new SendToGraveyard(9, 1, 1));
        assertEquals(List.of(Zone.GRAVEYARD, 1, 1, 3), List.of(state.zoneOf(0), state.sideOf(0), state.owner(0),
                state.power(0)));
        assertEquals(List.of(Zone.GRAVEYARD, 1), List.of(state.zoneOf(1), state.owner(1)));
        resolve(state, new MoveToHand(9, 0, 0));
        assertEquals(List.of(Zone.HAND, 0), List.of(state.zoneOf(0), state.owner(0)));
        InvariantChecker.requireValid(state);
    }

    @Test
    void theSpyingAndOrderHistoriesAreRecorded() {
        // p0: 0 charger melee, 1 | p1: 2 other melee, 3
        var state = Given.state().melee(0, CHARGER).hand(0, OTHER).melee(1, OTHER).hand(1, OTHER).build();
        state.setCharges(0, 1);
        resolve(state, new GiveStatus(0, 2, Status.SPYING));
        assertArrayEquals(new int[]{2}, state.spiedBy(0));
        apply(state, new UseOrder(0));
        assertArrayEquals(new int[]{0}, state.ordersThisTurn());
        apply(state, new PlayCard(1, Row.RANGED, 0));
        assertArrayEquals(new int[0], state.ordersThisTurn(), "a new turn");
    }

    @Test
    void aStatusGivenInTheHandWaitsForTheBoardAndALockStopsTheDeploy() {
        // p0: 0 greeter, 1 greeter, 2 | p1: 3
        var state = Given.state().hand(0, GREETER, GREETER, OTHER).hand(1, OTHER).build();
        resolve(state, new GiveStatus(9, 0, Status.LOCK));
        resolve(state, new GiveStatus(9, 1, Status.LOCK));
        resolve(state, new RemoveStatus(9, 1, Status.LOCK));
        assertEquals(List.of(Status.LOCK.bit(), 0), List.of(state.pendingStatuses(0), state.pendingStatuses(1)));
        InvariantChecker.requireValid(state);
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertTrue(state.hasStatus(0, Status.LOCK));
        assertEquals(2, state.power(0), "no Deploy");
        assertEquals(0, state.pendingStatuses(0));
    }

    @Test
    void aLockGivenInTheHandEndsWithTheRound() {
        // p0: 0 greeter, 1 | p1: 2 (passed)
        var state = Given.state().hand(0, GREETER, OTHER).hand(1, OTHER).passed(1).build();
        resolve(state, new GiveStatus(9, 0, Status.LOCK));
        resolve(state, new GiveStatus(9, 0, Status.SPYING));
        apply(state, new Pass());
        assertEquals(Status.SPYING.bit(), state.pendingStatuses(0));
    }

    @Test
    void theQueuedStepsOfATransformedCardFizzle() {
        // p0: 0 picker melee, 1 | p1: 2
        var state = Given.state().melee(0, PICKER).hand(0, OTHER).hand(1, OTHER).build();
        var queued = List.<Effect>of(new Transform(9, 0, OTHER.id()), new Continue(0, 7, 0, Zone.MELEE, 0),
                new Effect.Choose(0, 1, 0, Zone.MELEE));
        for (var effect : queued) {
            resolve(state, effect);
        }
        assertEquals(OTHER.id(), state.def(0).id());
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void aSummonCanLandOnTheOtherSide() {
        // p0: 0 other graveyard, 1 | p1: 2
        var state = Given.state().graveyard(0, OTHER).hand(0, OTHER).hand(1, OTHER).build();
        resolve(state, new Summon(9, 0, 1, Row.RANGED, -1, Zone.GRAVEYARD));
        assertEquals(List.of(1, Zone.RANGED), List.of(state.sideOf(0), state.zoneOf(0)));
    }
}
