package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.CreateInto;
import io.github.digitalsmile.gwent.rules.effect.Effect.Fire;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetTimer;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.gwent.rules.event.Event.CardRevealed;
import io.github.digitalsmile.gwent.rules.event.Event.CardSummoned;
import io.github.digitalsmile.gwent.rules.event.Event.CardsSwapped;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Two-step choices (memo), continuations, swaps, moving cards to the top or bottom of a deck,
/// hand reactions, Flanking, triggered turn ends, timers and spawning with power or statuses
/// (M2 batch 7). Ids: player 0's cards in the order added, then player 1's.
class ChoiceMemoAndDeckTest {

    private final Engine engine = TestScripts.engine();

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> choose(GameState state, int option) {
        return apply(state, new Choose(List.of(option)));
    }

    private List<Event> play(GameState state, int id, Row row) {
        return apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
    }

    private List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    @Test
    void theSecondQuestionSeesTheFirstAnswer() {
        // p0: 0 shuffler, 1, 2 (melee), 3 (ranged), 4 | p1: 5, 6
        var state = Given.state().hand(0, TestScripts.SHUFFLER).melee(0, unit(1, 1), unit(2, 2)).ranged(0, unit(3, 3))
                .hand(0, unit(4, 1)).hand(1, unit(5, 1), unit(6, 1)).build();
        apply(state, new PlaySpecial(0));
        choose(state, 1);
        var choice = state.pendingChoice().orElseThrow();
        assertEquals(List.of(2, 3), choice.options());
        assertEquals(1, choice.memo());
        long withMemo = state.hash();
        var events = choose(state, 3);
        assertTrue(events.contains(new CardsSwapped(1, 3)));
        assertEquals(List.of(3, 2), row(state, 0, Row.MELEE));
        assertEquals(List.of(1), row(state, 0, Row.RANGED));
        assertTrue(withMemo != 0);
    }

    @Test
    void redHazeDamagesANeighbourByThePowerOfTheChosenUnit() {
        // p0: 0 red haze, 1 | p1: 2 (5), 3 (3), 4 (7) melee, 5
        var state = Given.state().hand(0, TestScripts.REDHAZE, unit(1, 1)).melee(1, unit(2, 5), unit(3, 3), unit(4, 7))
                .hand(1, unit(5, 1)).build();
        apply(state, new PlaySpecial(0));
        choose(state, 4);
        assertEquals(List.of(3), state.pendingChoice().orElseThrow().options());
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void aContinuationRunsAfterTheEffectsBeforeIt() {
        // p0: 0 hunter, 1 | p1: 2 (3), 3 (9) melee, 4
        var state = Given.state().hand(0, TestScripts.HUNTER, unit(1, 1)).melee(1, unit(2, 3), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        var melee = row(state, 0, Row.MELEE);
        assertEquals(2, melee.size(), "the target was left at 1: a copy appears right of the hunter");
        int copy = melee.get(1);
        assertEquals(2, state.def(copy).id());
        assertEquals(1, state.power(copy));
        assertTrue(state.hasStatus(copy, Status.LOCK));
        var strong = Given.state().hand(0, TestScripts.HUNTER, unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(strong, 0, Row.MELEE);
        assertEquals(1, strong.zoneSize(0, Zone.MELEE), "9 - 2 is not 1: no copy");
    }

    @Test
    void movingACardToTheTopFiresItsAbility() {
        // p0: 0 stacker, 1 lookout, 2; deck 3 | p1: 4
        var state = Given.state().hand(0, TestScripts.STACKER, TestScripts.LOOKOUT, unit(2, 1)).deck(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlaySpecial(0));
        var events = choose(state, 1);
        assertTrue(events.contains(new CardPutInDeck(1, 0, Zone.HAND, true)));
        assertEquals(1, state.cardAt(0, Zone.DECK, 1));
        assertEquals(5, state.power(1));
    }

    @Test
    void createdCardsCanGoToTheTopOrBottomOfADeck() {
        var resolver = new EffectResolver(TestScripts.SCRIPTS, TestScripts.CATALOG);
        var state = Given.state().deck(0, unit(0, 1), unit(1, 1)).build();
        var produced = new ArrayList<Effect>();
        var events = new ArrayList<Event>();
        resolver.resolve(state, new CreateInto(-1, TestScripts.TOKEN.id(), 0, Zone.DECK, DeckPosition.BOTTOM), 0,
                produced, events);
        resolver.resolve(state, new CreateInto(-1, TestScripts.GUARD.id(), 0, Zone.DECK, DeckPosition.TOP), 0,
                produced, events);
        assertEquals(TestScripts.TOKEN.id(), state.def(state.cardAt(0, Zone.DECK, 0)).id());
        assertEquals(TestScripts.GUARD.id(), state.def(state.cardAt(0, Zone.DECK, 3)).id());
    }

    @Test
    void theTopCardOfADeckCanBeRevealedAndBanished() {
        // p0: 0 banisher, 1 | p1: deck 2, 3; 4
        var state = Given.state().hand(0, TestScripts.BANISHER, unit(1, 1)).deck(1, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        var events = apply(state, new PlaySpecial(0));
        assertTrue(events.contains(new CardRevealed(3, 3, 1)));
        assertEquals(Zone.BANISHED, state.zoneOf(3));
        assertEquals(Zone.DECK, state.zoneOf(2));
    }

    @Test
    void aHandCardReactsToAPlayAndIsSummonedLeftOfIt() {
        // p0: 0 squire, 1 (hand), 2 (melee) | p1: 3
        var state = Given.state().hand(0, TestScripts.SQUIRE, unit(1, 4)).melee(0, unit(2, 2)).hand(1, unit(3, 1)).build();
        var events = play(state, 1, Row.MELEE);
        assertTrue(events.contains(new CardSummoned(0, TestScripts.SQUIRE.id(), 0, Row.MELEE, 1)));
        assertEquals(List.of(2, 0, 1), row(state, 0, Row.MELEE));
    }

    @Test
    void flankingDoublesTheTurnEndOnMeleeAndArmorsOnRanged() {
        // p0: 0 flanker, 1 (melee); 2 flanker, 3 (ranged); 4 | p1: 5
        var state = Given.state().melee(0, TestScripts.FLANKER, unit(1, 1)).ranged(0, TestScripts.FLANKER, unit(3, 1))
                .hand(0, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 4, Row.MELEE);
        assertEquals(5, state.power(0), "next to one card on melee: its turn end runs twice");
        assertEquals(List.of(4, 1), List.of(state.power(2), state.armor(2)), "on ranged: once, plus 1 armor");
        var crowded = Given.state().melee(0, unit(0, 1), TestScripts.FLANKER, unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(crowded, 3, Row.RANGED);
        assertEquals(4, crowded.power(1), "two neighbours: no Flanking");
    }

    @Test
    void triggeringATurnEndRunsTheAbilityOnceUnlessLocked() {
        // p0: 0 prompter, 1 grower, 2 grower (melee), 3 | p1: 4
        var state = Given.state().hand(0, TestScripts.PROMPTER).melee(0, TestScripts.GROWER, TestScripts.GROWER)
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.addStatus(2, Status.LOCK);
        apply(state, new PlaySpecial(0));
        choose(state, 1);
        assertEquals(5, state.power(1), "triggered once, then its own turn end");
        var locked = Given.state().hand(0, TestScripts.PROMPTER).melee(0, TestScripts.GROWER).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        locked.addStatus(1, Status.LOCK);
        apply(locked, new PlaySpecial(0));
        choose(locked, 1);
        assertEquals(3, locked.power(1));
    }

    @Test
    void settingATimerToZeroFiresIt() {
        // p0: 0 ticker, 1 | p1: 2
        var state = Given.state().hand(0, TestScripts.TICKER, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0), "Deploy sets the timer to 1; it ran out at this turn's end");
        var resolver = new EffectResolver(TestScripts.SCRIPTS, TestScripts.CATALOG);
        var direct = Given.state().melee(0, TestScripts.TICKER).build();
        direct.setTimer(0, 3);
        var produced = new ArrayList<Effect>();
        resolver.resolve(direct, new SetTimer(-1, 0, 0), 0, produced, new ArrayList<>());
        assertEquals(List.of(new Fire(0, Trigger.TIMER, 0, Zone.MELEE)), produced);
    }

    @Test
    void aCreatedCardGetsItsStatusOnceOnTheBoard() {
        // p0: 0 shieldsmith, 1 | p1: 2
        var state = Given.state().hand(0, TestScripts.SHIELDSMITH, unit(1, 1)).hand(1, unit(2, 1)).build();
        apply(state, new PlaySpecial(0));
        choose(state, Row.RANGED.ordinal());
        int grower = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(TestScripts.GROWER.id(), state.def(grower).id());
        assertTrue(state.hasStatus(grower, Status.SHIELD));
    }

    @Test
    void splitDamageHitsRandomEnemiesPointByPoint() {
        var state = Given.state().hand(0, TestScripts.SPLITTER, unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlaySpecial(0));
        assertEquals(7, state.score(1));
    }

    @Test
    void choicesWithoutAMemoKeepTheOldShape() {
        var choice = new PendingChoice(0, List.of(1), 0, 1, Zone.MELEE, 0);
        assertEquals(PendingChoice.NO_MEMO, choice.memo());
        assertEquals(new Effect.Choose(0, 1, 0, Zone.MELEE).stableHash(),
                new Effect.Choose(0, 1, 0, Zone.MELEE, 1, List.of(), PendingChoice.NO_MEMO).stableHash());
    }
}
