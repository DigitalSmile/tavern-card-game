package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.host.view.Fact.Happened;
import io.github.digitalsmile.tavern.host.view.Fact.Identified;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.CreateRequested;
import io.github.digitalsmile.tavern.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.host.view.View.HIDDEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedactorTest {

    /// Player 1's sixth card: instances 0–24 are player 0's deck, 25–49 player 1's.
    private static final int THEIRS = 30;
    private static final int MINE = 3;

    private final Deck deck0 = TestCards.standardDeck0();
    private final Deck deck1 = TestCards.standardDeck1();
    private final Redactor redactor = new Redactor(new MatchSetup(RuleSet.STANDARD, 7, deck0, deck1), 42);
    /// The state the snapshots are made of; the events here are made up, so it does not follow them.
    private final GameState state = GameState.create(RuleSet.STANDARD, 7, deck0, deck1);

    private Map<Viewer, View> open(List<Event> events) {
        return redactor.open(events, state);
    }

    private Map<Viewer, View> redact(List<Event> events) {
        return redactor.redact(events, state);
    }

    private int card(int id) {
        return id < 25 ? deck0.cards().get(id).id() : deck1.cards().get(id - 25).id();
    }

    private static List<Event> events(View view) {
        return view.events();
    }

    private static List<Identified> identities(View view) {
        return view.facts().stream().filter(Identified.class::isInstance).map(Identified.class::cast).toList();
    }

    @Test
    void theOpeningIdentifiesTheLeadersAndStratagemsForEveryone() {
        // when
        var views = open(List.of());
        // then
        for (var viewer : Viewer.values()) {
            var view = views.get(viewer);
            assertEquals(0, view.sequence());
            assertEquals(List.of(TestCards.LEADER.id(), TestCards.STRATAGEM.id(), TestCards.LEADER_NG.id(),
                    TestCards.STRATAGEM.id()), identities(view).stream().map(Identified::cardId).toList());
        }
    }

    @Test
    void aDrawIsShownToItsHolderOnly() {
        // when
        var views = open(List.of(new CardDrawn(1, THEIRS, card(THEIRS))));
        // then
        var holder = views.get(Viewer.SECOND);
        var drawn = (CardDrawn) events(holder).getFirst();
        assertEquals(card(THEIRS), drawn.cardId());
        assertEquals(new Identified(drawn.instanceId(), card(THEIRS)), identities(holder).getLast());
        for (var viewer : List.of(Viewer.FIRST, Viewer.SPECTATOR)) {
            var view = views.get(viewer);
            assertEquals(List.of(new CardDrawn(1, drawn.instanceId(), HIDDEN)), events(view));
            assertEquals(4, identities(view).size());
        }
        assertNotEquals(THEIRS, drawn.instanceId());
    }

    @Test
    void theAliasesOfDrawnCardsSayNothingAboutTheDeckList() {
        // when
        var draws = IntStream.range(0, 10).<Event>mapToObj(id -> new CardDrawn(0, id, card(id))).toList();
        var view = open(draws).get(Viewer.SECOND);
        // then
        var aliases = events(view).stream().map(event -> ((CardDrawn) event).instanceId()).toList();
        assertNotEquals(aliases.stream().sorted().toList(), aliases);
        assertNotEquals(IntStream.range(0, 10).boxed().toList(), aliases);
    }

    @Test
    void aCardGoingIntoADeckLosesItsPositionAndGetsANewAlias() {
        // given
        var opening = open(List.of(new CardDrawn(0, MINE, card(MINE)))).get(Viewer.FIRST);
        int before = ((CardDrawn) events(opening).getFirst()).instanceId();
        // when
        var view = redact(List.of(new CardMoved(MINE, 0, Zone.HAND, 0, Zone.DECK, 7),
                new CardDrawn(0, MINE, card(MINE)))).get(Viewer.FIRST);
        // then
        var moved = (CardMoved) events(view).getFirst();
        var drawn = (CardDrawn) events(view).getLast();
        assertEquals(new CardMoved(before, 0, Zone.HAND, 0, Zone.DECK, HIDDEN), moved);
        assertNotEquals(before, drawn.instanceId());
        assertEquals(List.of(new Identified(drawn.instanceId(), card(MINE))), identities(view));
    }

    @Test
    void aShuffledDeckGetsNewAliases() {
        // given
        var opening = open(List.of(new CardRevealed(THEIRS, card(THEIRS), 1))).get(Viewer.FIRST);
        int revealed = ((CardRevealed) events(opening).getFirst()).instanceId();
        // when
        var view = redact(List.of(new DeckShuffled(1), new CardDrawn(1, THEIRS, card(THEIRS))))
                .get(Viewer.FIRST);
        // then
        var drawn = (CardDrawn) events(view).getLast();
        assertNotEquals(revealed, drawn.instanceId());
        assertEquals(HIDDEN, drawn.cardId());
    }

    @Test
    void aHiddenCardsNumbersAndStatusesAreLeftOut() {
        // given
        open(List.of(new CardDrawn(1, THEIRS, card(THEIRS))));
        // when
        var views = redact(List.of(new PowerChanged(THEIRS, 5, 7, PowerChangeCause.BOOST),
                new StatusChanged(THEIRS, Status.LOCK, true), new CardTransformed(THEIRS, card(THEIRS), 4242)));
        // then
        var holder = events(views.get(Viewer.SECOND));
        assertEquals(3, holder.size());
        assertEquals(4242, ((CardTransformed) holder.getLast()).newCardId());
        var other = events(views.get(Viewer.FIRST));
        assertEquals(1, other.size());
        var transformed = (CardTransformed) other.getFirst();
        assertEquals(HIDDEN, transformed.oldCardId());
        assertEquals(HIDDEN, transformed.newCardId());
    }

    @Test
    void aRevealedCardIsSeenUntilItMoves() {
        // given
        open(List.of(new CardDrawn(1, THEIRS, card(THEIRS))));
        // when
        var revealed = redact(List.of(new CardRevealed(THEIRS, card(THEIRS), 1),
                new PowerChanged(THEIRS, 5, 6, PowerChangeCause.BOOST))).get(Viewer.FIRST);
        var moved = redact(List.of(new CardMoved(THEIRS, 1, Zone.HAND, 1, Zone.DECK, 0),
                new CardDrawn(1, THEIRS, card(THEIRS)))).get(Viewer.FIRST);
        // then
        assertEquals(2, events(revealed).size());
        assertEquals(card(THEIRS), identities(revealed).getFirst().cardId());
        assertEquals(HIDDEN, ((CardDrawn) events(moved).getLast()).cardId());
        assertTrue(identities(moved).isEmpty());
    }

    @Test
    void aCardPlayedFromTheOtherHandIsIdentifiedBeforeItLands() {
        // given
        open(List.of(new CardDrawn(1, THEIRS, card(THEIRS))));
        // when
        var view = redact(List.of(new CardPlayed(1, THEIRS, card(THEIRS), Row.MELEE, 0))).get(Viewer.FIRST);
        // then
        assertTrue(view.facts().getFirst() instanceof Identified(int alias, int cardId)
                && cardId == card(THEIRS) && view.facts().getLast() instanceof Happened(CardPlayed played)
                && played.instanceId() == alias);
    }

    @Test
    void theChooserAloneSeesHiddenOptionsAndOffers() {
        // given
        open(List.of());
        // when
        var views = redact(List.of(new ChoiceRequested(0, 50, List.of(1, 2, PendingChoice.DECLINE)),
                new CreateRequested(0, 50, List.of(4001, 4002))));
        // then
        var chooser = views.get(Viewer.FIRST);
        var options = ((ChoiceRequested) events(chooser).getFirst()).options();
        assertEquals(3, options.size());
        assertEquals(PendingChoice.DECLINE, options.getLast());
        assertEquals(List.of(new Identified(options.get(0), card(1)), new Identified(options.get(1), card(2))),
                identities(chooser));
        assertEquals(List.of(4001, 4002), ((CreateRequested) events(chooser).getLast()).cardIds());
        var other = views.get(Viewer.SECOND);
        assertEquals(List.of(PendingChoice.DECLINE), ((ChoiceRequested) events(other).getFirst()).options());
        assertEquals(List.of(), ((CreateRequested) events(other).getLast()).cardIds());
        assertTrue(identities(other).isEmpty());
    }

    @Test
    void aCardCreatedIntoAHandIsShownToItsHolderOnly() {
        // given
        open(List.of());
        // when
        var views = redact(List.of(new CardCreated(54, 4001, 1, Zone.HAND)));
        // then
        assertEquals(4001, ((CardCreated) events(views.get(Viewer.SECOND)).getFirst()).cardId());
        assertEquals(HIDDEN, ((CardCreated) events(views.get(Viewer.FIRST)).getFirst()).cardId());
    }

    @Test
    void actionsTranslateBothWays() {
        // given
        var opening = open(List.of(new CardDrawn(0, MINE, card(MINE)))).get(Viewer.FIRST);
        int alias = ((CardDrawn) events(opening).getFirst()).instanceId();
        // then
        assertEquals(new Mulligan(alias), redactor.toView(new Mulligan(MINE), Optional.empty()));
        assertEquals(Optional.of(new PlayCard(MINE, Row.RANGED, 2)),
                redactor.toReal(new PlayCard(alias, Row.RANGED, 2), Optional.empty()));
        assertEquals(new Choose(List.of(alias)), redactor.toView(new Choose(List.of(MINE)), Optional.of(ChoiceKind.TARGET)));
        assertEquals(Optional.of(new Choose(List.of(MINE))),
                redactor.toReal(new Choose(List.of(alias)), Optional.of(ChoiceKind.TARGET)));
        assertEquals(Optional.of(new Choose(List.of(1))), redactor.toReal(new Choose(List.of(1)), Optional.of(ChoiceKind.ROW)));
        assertEquals(Optional.of(new Pass()), redactor.toReal(new Pass(), Optional.empty()));
        assertEquals(Optional.empty(), redactor.toReal(new Mulligan(Aliases.BOUND), Optional.empty()));
    }

    @Test
    void theRedactorMustBeOpenedFirstAndOnce() {
        var events = List.<Event>of();
        assertThrows(IllegalStateException.class, () -> redact(events));
        Map<Viewer, View> opened = open(events);
        assertEquals(3, opened.size());
        var served = new Redactor(new MatchSetup(RuleSet.STANDARD, 7, deck0, deck1), 42, Set.of(Viewer.SECOND));
        assertEquals(Set.of(Viewer.SECOND), served.open(events, state).keySet());
        assertThrows(IllegalStateException.class, () -> open(events));
        assertEquals(1, redact(events).get(Viewer.SPECTATOR).sequence());
    }

    @Test
    void aFaceDownCardIsKnownToItsHolderOnlyUntilItFlips() {
        // given: player 1 drew the card and sets it face down
        open(List.of(new CardDrawn(1, THEIRS, card(THEIRS))));
        // when
        var set = redact(List.of(new FacedDown(THEIRS), new CardPlayed(1, THEIRS, card(THEIRS), Row.MELEE, 0)));
        // then
        var holder = set.get(Viewer.SECOND);
        assertEquals(card(THEIRS), ((CardPlayed) events(holder).getLast()).cardId());
        for (var viewer : List.of(Viewer.FIRST, Viewer.SPECTATOR)) {
            var view = set.get(viewer);
            var played = (CardPlayed) events(view).getLast();
            assertEquals(HIDDEN, played.cardId(), viewer + " sees a face-down card");
            assertTrue(events(view).getFirst() instanceof FacedDown, "and that it lies face down");
            assertTrue(identities(view).isEmpty(), viewer + " learns nothing");
        }
        // when
        var flipped = redact(List.of(new CardFlipped(THEIRS, card(THEIRS))));
        // then
        for (var viewer : List.of(Viewer.FIRST, Viewer.SPECTATOR)) {
            var view = flipped.get(viewer);
            assertEquals(card(THEIRS), identities(view).getFirst().cardId(), viewer + " sees it once it flips");
            assertEquals(card(THEIRS), ((CardFlipped) events(view).getFirst()).cardId());
        }
    }

    @Test
    void aFaceDownCardIsShownWhenItGoesToTheGraveyardButNotWhenItGoesBackToTheHand() {
        // given
        open(List.of(new CardDrawn(1, THEIRS, card(THEIRS)), new CardDrawn(1, THEIRS + 1, card(THEIRS + 1))));
        redact(List.of(new FacedDown(THEIRS), new CardPlayed(1, THEIRS, card(THEIRS), Row.MELEE, 0),
                new FacedDown(THEIRS + 1), new CardPlayed(1, THEIRS + 1, card(THEIRS + 1), Row.MELEE, 1)));
        // when
        var moved = redact(List.of(new CardMoved(THEIRS, 1, Zone.MELEE, 1, Zone.GRAVEYARD, 0),
                new CardMoved(THEIRS + 1, 1, Zone.MELEE, 1, Zone.HAND, 0)));
        // then
        var view = moved.get(Viewer.FIRST);
        assertEquals(List.of(card(THEIRS)), identities(view).stream().map(Identified::cardId).toList(),
                "the graveyard shows it, the hand does not");
    }
}
