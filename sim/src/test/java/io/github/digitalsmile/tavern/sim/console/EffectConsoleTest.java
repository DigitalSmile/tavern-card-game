package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardKept;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CardsSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.Chosen;
import io.github.digitalsmile.tavern.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.tavern.rules.event.Event.CreateRequested;
import io.github.digitalsmile.tavern.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.PlacementRequested;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TimerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import io.github.digitalsmile.tavern.sim.console.Command.Invalid;
import io.github.digitalsmile.tavern.sim.console.Command.Submit;
import io.github.digitalsmile.tavern.sim.demo.DeckSet;
import io.github.digitalsmile.tavern.sim.demo.ScriptedDecks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ALZURS_THUNDER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_SERGEANT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Console parsing, narration and board rendering of orders, specials and choices.
@Tag("data")
class EffectConsoleTest {

    // p0: 0 thunder (hand), 1 ballista (melee), 2 sergeant (melee) | p1: 3 ballista (melee)
    private final GameState state = Given.state()
            .hand(0, ScriptedDecks.catalog().require(ALZURS_THUNDER))
            .melee(0, ScriptedDecks.catalog().require(BALLISTA), ScriptedDecks.catalog().require(KAEDWENI_SERGEANT))
            .melee(1, ScriptedDecks.catalog().require(BALLISTA)).build();
    private final EventNarrator narrator = new EventNarrator(DeckSet.SCRIPTED::name, 0);
    private final BoardView view = new BoardView(DeckSet.SCRIPTED::name, List.of("You", "Opponent"));

    private Command parse(String line) {
        return CommandParser.parse(line, state, 0);
    }

    @Test
    void specialsOrdersEndAndChoices() {
        assertEquals(new Submit(new PlaySpecial(0)), parse("play 1"));
        assertInstanceOf(Invalid.class, parse("play 1 melee"));
        assertEquals(new Submit(new UseOrder(2)), parse("order melee 2"));
        assertEquals(new Submit(new UseOrder(1)), parse("o m 1"));
        assertInstanceOf(Invalid.class, parse("order ranged 1"));
        assertInstanceOf(Invalid.class, parse("order melee"));
        assertEquals(new Submit(new EndTurn()), parse("end"));
        assertInstanceOf(Invalid.class, parse("choose 1"), "nothing pending");

        state.setPendingChoice(new PendingChoice(0, List.of(3, 1), 0, 1, Zone.GRAVEYARD, 0));
        assertEquals(new Submit(new Choose(List.of(1))), parse("choose 2"));
        assertInstanceOf(Invalid.class, parse("choose 3"));
        assertInstanceOf(Invalid.class, parse("choose"));
    }

    @Test
    void effectEventsAreNarrated() {
        var lines = narrator.narrate(List.of(
                new SpecialPlayed(0, 0, ALZURS_THUNDER),
                new ChoiceRequested(0, 0, List.of(3)),
                new Chosen(0, 0, 3),
                new PowerChanged(3, 4, 1, PowerChangeCause.DAMAGE),
                new PowerChanged(1, 4, 6, PowerChangeCause.BOOST),
                new StatusChanged(2, Status.SHIELD, true),
                new OrderUsed(0, 1, 0),
                new CardDestroyed(3, 1, Zone.MELEE),
                new CardMoved(3, 1, Zone.MELEE, 1, Zone.GRAVEYARD, 0),
                new CardMoved(2, 0, Zone.MELEE, 0, Zone.BANISHED, 0),
                new CardSpawned(3, BALLISTA, 1, Row.RANGED, 0)), state);
        assertEquals(List.of(
                "You play Alzur's Thunder.",
                "Choose a target with 'choose <n>': 1) Ballista 4.",
                "Alzur's Thunder targets Ballista.",
                "Ballista takes 3 damage (1).",
                "Ballista is boosted by 2 (6).",
                "Kaedweni Sergeant gains Shield.",
                "You use the order of Ballista.",
                "Ballista is destroyed.",
                "Kaedweni Sergeant is banished.",
                "Ballista appears on the opponent's Ranged row."), lines);
        assertEquals(List.of("The opponent is choosing a target."),
                narrator.narrate(List.of(new ChoiceRequested(1, 3, List.of(1))), state));
    }

    @Test
    void batchTwoEventsAreNarrated() {
        var lines = narrator.narrate(List.of(
                new VitalityChanged(3, 0, -2),
                new VitalityChanged(3, -2, -1),
                new VitalityChanged(1, 0, 3),
                new PowerChanged(1, 1, 4, PowerChangeCause.HEAL),
                new CardSummoned(2, KAEDWENI_SERGEANT, 0, Row.MELEE, 1),
                new CardKept(1, 0, Zone.MELEE)), state);
        assertEquals(List.of(
                "Ballista bleeds (2).",
                "Ballista gains Vitality (3).",
                "Ballista is healed (4).",
                "Kaedweni Sergeant is summoned to your Melee row.",
                "Ballista stays on the board (Resilience)."), lines);
    }

    @Test
    void leaderCommandPlacementAndShuffleNarration() {
        assertEquals(new Submit(new UseLeader()), parse("leader"));
        assertInstanceOf(Invalid.class, parse("leader now"));
        var lines = narrator.narrate(List.of(
                new PlacementRequested(0, 1, List.of(Row.MELEE, Row.RANGED)),
                new ShuffledIntoDeck(2, 0)), state);
        assertEquals(List.of(
                "Choose a row for Ballista: 'choose 1' Melee, 'choose 2' Ranged.",
                "Kaedweni Sergeant is shuffled into your deck."), lines);
        state.setPendingChoice(new PendingChoice(0, List.of(0, 1), 1, PendingChoice.PLACE_ROW, Zone.DECK, 0, 1,
                List.of(), ChoiceKind.ROW));
        assertEquals(new Submit(new Choose(List.of(1))), parse("choose 2"));
        var board = view.render(state, 0);
        assertTrue(board.contains("Choose a row for Ballista 4:  1) Melee  2) Ranged"), board);
    }

    @Test
    void createOffersAreNamedByCardId() {
        var lines = narrator.narrate(List.of(new CreateRequested(0, 1, List.of(122301, 122214)),
                new CardCreated(3, 122301, 1, Zone.BANISHED), new CardCreated(0, ALZURS_THUNDER, 1, Zone.HAND)), state);
        assertEquals(List.of(
                "Ballista creates a card; pick one with 'choose <n>': 1) Ballista, 2) Kaedweni Sergeant.",
                "The opponent creates Ballista.", "The opponent creates a card."), lines);
        state.setPendingChoice(new PendingChoice(0, List.of(122301, 122214), 1, 1, Zone.GRAVEYARD, 0, 1, List.of(),
                ChoiceKind.CARD));
        assertEquals(new Submit(new Choose(List.of(122214))), parse("choose 2"));
        var board = view.render(state, 0);
        assertTrue(board.contains("Create one:  1) Ballista  2) Kaedweni Sergeant"), board);
    }

    @Test
    void rowEffectsDeckMovesAndRevealsAreNarratedWithoutLeakingHiddenCards() {
        var lines = narrator.narrate(List.of(
                new RowEffectSpawned(1, Row.MELEE, RowEffect.FROST, 3),
                new RowEffectTriggered(1, Row.MELEE, RowEffect.FROST, 2),
                new RowEffectEnded(0, Row.RANGED, RowEffect.DRAGONS_DREAM),
                new CardsSwapped(1, 2),
                new CardPutInDeck(0, 0, Zone.HAND, true),
                new CardPutInDeck(3, 1, Zone.HAND, false),
                new CardRevealed(3, BALLISTA, 1),
                new TimerChanged(2, 3, 1),
                new MarkedDoomed(1),
                new CooldownTicked(1, 2, 1)), state);
        assertEquals(List.of(
                "Frost covers the opponent's Melee row for 3 turn(s).",
                "Frost strikes the opponent's Melee row (2 turn(s) left).",
                "Dragon's Dream on your Ranged row ends.",
                "Ballista and Kaedweni Sergeant swap places.",
                "Alzur's Thunder goes to the top of your deck.",
                "A card goes to the bottom of the opponent's deck.",
                "Revealed from the opponent's cards: Ballista.",
                "Kaedweni Sergeant's timer is now 1.",
                "Ballista becomes Doomed."), lines);
    }

    @Test
    void theBoardShowsRowEffects() {
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        var board = view.render(state, 0);
        assertTrue(board.contains("1:Ballista 4   {Frost 2}"), board);
    }

    @Test
    void theBoardShowsTheLeaderAndItsCharges() {
        var board = view.render(state, 0);
        assertTrue(board.contains("leader #100"), board);
    }

    @Test
    void theBoardShowsBleedingVitalityAndTimers() {
        state.setVitality(1, -2);
        state.setVitality(2, 3);
        state.setTimer(2, 4);
        var board = view.render(state, 0);
        assertTrue(board.contains("1:Ballista 4 [Bleeding 2]"), board);
        assertTrue(board.contains("2:Kaedweni Sergeant 5 [Vitality 3,Timer 4]"), board);
    }

    @Test
    void theBoardShowsArmorStatusesAndThePendingChoice() {
        state.setArmor(1, 2);
        state.addStatus(1, Status.SHIELD);
        state.addStatus(1, Status.LOCK);
        state.setPendingChoice(new PendingChoice(0, List.of(3), 0, 1, Zone.GRAVEYARD, 0));
        var board = view.render(state, 0);
        assertTrue(board.contains("1:Ballista 4 +2a [Shield,Lock]"), board);
        assertTrue(board.contains("Choose:  1) Ballista 4"), board);
    }
}
