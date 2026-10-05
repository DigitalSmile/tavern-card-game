package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.Heal;
import io.github.digitalsmile.gwent.rules.effect.Effect.LoseArmor;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveAcross;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveToDeck;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The primitives of M2 slice 13 (the faction base sets, ADR 0023): moving a unit to the opposite
/// row, moving a card into the other player's deck, healing by an amount, losing armor and the
/// "at the end of the round" trigger. Ids: player 0's cards in the order added, then player 1's.
class FactionBaseSetMechanicsTest {

    /// "At the end of the round, move self into the opponent's deck".
    private static final CardDef DESERTER = unit(911, 4);
    /// "At the end of the round, boost self by 1" (to see the trigger and Lock).
    private static final CardDef COUNTER = unit(912, 1);
    private static final CardDef OTHER = unit(913, 2);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            DESERTER.id(), CardScript.builder()
                    .roundEnd(ctx -> ctx.moveToDeck(ctx.self(), ctx.enemy(), DeckPosition.RANDOM)).build(),
            COUNTER.id(), CardScript.builder().roundEnd(ctx -> ctx.boost(ctx.self(), 1)).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(DESERTER, COUNTER, OTHER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        var produced = new ArrayList<Effect>();
        resolver.resolve(state, effect, 0, produced, events);
        InvariantChecker.requireValid(state);
        return events;
    }

    // ---------------------------------------------------------------- opposite row

    @Test
    void moveAcrossKeepsTheRowAndTheStatuses() {
        // p0: 0 (2) ranged, 1 | p1: 2
        var state = Given.state().ranged(0, OTHER).hand(0, unit(8, 1)).hand(1, unit(1, 1)).build();
        state.addStatus(0, Status.SPYING);
        resolve(state, new MoveAcross(9, 0));
        assertEquals(1, state.sideOf(0));
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertTrue(state.hasStatus(0, Status.SPYING), "unlike Seize, Spying stays");
        assertEquals(0, state.owner(0), "the owner does not change");
    }

    @Test
    void moveAcrossFizzlesOnAFullRow() {
        var given = Given.state().melee(0, OTHER).hand(0, unit(8, 1));
        var full = new CardDef[9];
        for (int i = 0; i < full.length; i++) {
            full[i] = unit(100 + i, 1);
        }
        var state = given.melee(1, full).build();
        resolve(state, new MoveAcross(9, 0));
        assertEquals(0, state.sideOf(0));
    }

    // ---------------------------------------------------------------- into another deck

    @Test
    void moveToDeckHandsTheCardToTheOtherPlayer() {
        // p0: 0 (2) melee boosted, 1 | p1: deck 2, 3
        var state = Given.state().melee(0, OTHER).hand(0, unit(1, 1)).deck(1, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setPower(0, 7);
        var events = resolve(state, new MoveToDeck(9, 0, 1, DeckPosition.TOP));
        assertEquals(Zone.DECK, state.zoneOf(0));
        assertEquals(1, state.sideOf(0));
        assertEquals(1, state.owner(0));
        assertEquals(0, state.cardAt(1, Zone.DECK, 1), "on top");
        assertEquals(2, state.power(0), "reset");
        assertTrue(events.contains(new CardPutInDeck(0, 1, Zone.MELEE, true)));

        resolve(state, new MoveToDeck(9, 0, 0, DeckPosition.BOTTOM));
        assertEquals(0, state.owner(0));
        assertEquals(0, state.cardAt(0, Zone.DECK, 0), "at the bottom of its first owner's deck");
    }

    @Test
    void aRoundEndAbilityRunsBeforeTheBoardIsCleared() {
        // p0: 0 deserter melee, 1 counter melee, 2 counter melee Locked, 3 | p1: 4 (9) melee, 5
        var state = Given.state().melee(0, DESERTER, COUNTER, COUNTER).hand(0, unit(3, 1)).melee(1, unit(4, 9))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.LOCK);
        apply(state, new Pass());
        var events = apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(1, state.owner(0), "shuffled into the opponent's deck, not the graveyard");
        assertEquals(1, state.sideOf(0));
        assertTrue(state.zoneOf(0) == Zone.DECK || state.zoneOf(0) == Zone.HAND, "maybe drawn for round 2");
        assertTrue(events.contains(new ShuffledIntoDeck(0, 1)));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(List.of(6, 9), List.of(state.roundScore(1, 0), state.roundScore(1, 1)),
                "the scores are recorded first");
        assertTrue(events.stream().anyMatch(e -> e instanceof PowerChanged(int id, int before, int after, var _, _)
                && id == 1 && before == 1 && after == 2), "the unlocked counter grew");
        assertTrue(events.stream().noneMatch(e -> e instanceof PowerChanged(int id, int before, int after, var _, _)
                && id == 2 && after > before), "a Locked card does not");
    }

    // ---------------------------------------------------------------- heal and armor

    @Test
    void healByAnAmountStopsAtTheBasePower() {
        // p0: 0 (2) melee, 1 | p1: 2
        var state = Given.state().melee(0, OTHER).hand(0, unit(8, 1)).hand(1, unit(1, 1)).build();
        state.setPower(0, 1);
        resolve(state, new Heal(9, 0, 4));
        assertEquals(2, state.power(0));
        state.setPower(0, 1);
        resolve(state, new Heal(9, 0, 0));
        assertEquals(1, state.power(0), "nothing healed");
        resolve(state, new Heal(9, 0));
        assertEquals(2, state.power(0), "a full heal");
    }

    @Test
    void loseArmorRemovesUpToTheAmount() {
        // p0: 0 (2) melee, 1 | p1: 2
        var state = Given.state().melee(0, OTHER).hand(0, unit(8, 1)).hand(1, unit(1, 1)).build();
        state.setArmor(0, 5);
        resolve(state, new LoseArmor(9, 0, 3));
        assertEquals(2, state.armor(0));
        resolve(state, new LoseArmor(9, 0, 9));
        assertEquals(0, state.armor(0));
        assertEquals(2, state.power(0), "power untouched");
    }

    @Test
    void healOfAnUndamagedUnitDoesNothing() {
        var state = Given.state().melee(0, OTHER).hand(0, unit(8, 1)).hand(1, unit(1, 1)).build();
        assertEquals(List.of(), resolve(state, new Heal(9, 0, 3)));
        assertEquals(Row.MELEE.zone(), state.zoneOf(0));
    }
}
