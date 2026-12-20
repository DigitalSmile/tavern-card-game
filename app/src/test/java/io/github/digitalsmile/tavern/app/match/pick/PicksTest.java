package io.github.digitalsmile.tavern.app.match.pick;

import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// When the card picker is up and what it shows: the viewer's mulligan, and choices of cards the
/// table does not let them click; never the opponent's moves, nor row, yes/no or on-table choices.
class PicksTest {

    private static final int VIEWER = 0;
    private static final Lexicon LEXICON = new Lexicon(Texts.of(Language.ENGLISH), new CardNames(id -> "Card " + id, _ -> ""));
    private static final CardCatalog CATALOG = CardCatalog.of(List.of(TestCards.unit(50, 7), TestCards.special(51)));

    @Test
    void theMulliganShowsTheHandEachCardSwappedByAPressAndDone() {
        // p0: hand 0, 1; deck 2, 3 (replacements) | p1: hand 4
        var state = Given.state().hand(0, TestCards.unit(10, 3), TestCards.unit(11, 5))
                .deck(0, TestCards.unit(12, 1), TestCards.unit(13, 2)).hand(1, TestCards.unit(14, 1))
                .mulliganOf(VIEWER, 2).build();
        var legal = new Engine().legalActions(state);
        var pick = Picks.of(Snapshot.of(state, Viewer.FIRST), VIEWER, legal, LEXICON, CATALOG).orElseThrow();
        assertEquals(Pick.Kind.MULLIGAN, pick.kind());
        assertEquals("Mulligan", pick.title());
        assertTrue(pick.prompt().contains("2 left"), pick.prompt());
        assertEquals(List.of(10, 11), pick.cards().stream().map(PickCard::cardId).toList());
        assertEquals(Optional.of(new Mulligan(0)), pick.cards().getFirst().action());
        assertEquals("Card 10", pick.cards().getFirst().name());
        assertEquals(new CardDetails.Stats(true, 3, 3, 0, pick.cards().getFirst().stats().provision(), false),
                pick.cards().getFirst().stats());
        // What the pane reads out (ADR 0151): the inspect view's details of the card in the hand.
        var details = pick.cards().getFirst().details().orElseThrow();
        assertEquals(0, details.instanceId());
        assertEquals("Card 10", details.name());
        assertEquals(pick.cards().getFirst().stats(), details.stats());
        assertTrue(pick.cards().stream().allMatch(card -> card.details().isPresent()));
        assertEquals(List.of(new EndMulligan()), pick.commands().stream().map(command -> command.action()).toList());
        assertEquals("Done", pick.commands().getFirst().label());
    }

    @Test
    void aCardThatCannotBeSwappedIsShownButNotPressable() {
        var state = Given.state().hand(0, TestCards.unit(10, 3), TestCards.unit(11, 5))
                .deck(0, TestCards.unit(12, 1)).hand(1, TestCards.unit(14, 1)).mulliganOf(VIEWER, 0).build();
        var legal = new Engine().legalActions(state);
        var pick = Picks.of(Snapshot.of(state, Viewer.FIRST), VIEWER, legal, LEXICON, CATALOG).orElseThrow();
        assertTrue(pick.cards().stream().allMatch(card -> card.action().isEmpty()), "no swaps left");
        assertEquals(1, pick.commands().size(), "Done still");
    }

    @Test
    void theOpponentsMovesHaveNoPicker() {
        var state = Given.state().hand(0, TestCards.unit(10, 3)).hand(1, TestCards.unit(14, 1)).deck(1, TestCards.unit(12, 1))
                .mulliganOf(1, 2).build();
        assertTrue(Picks.of(Snapshot.of(state, Viewer.FIRST), VIEWER, new Engine().legalActions(state), LEXICON, CATALOG).isEmpty());
        assertTrue(Picks.of(Snapshot.of(state, Viewer.FIRST), VIEWER, List.of(), LEXICON, CATALOG).isEmpty(), "nothing legal");
    }

    @Test
    void aTargetInTheGraveyardIsPickedAsACardWithSkipForAnOptionalOne() {
        // p0: 0 source in melee, 1 in the graveyard, 2 in hand | p1: 3 on a row
        var state = Given.state().melee(0, TestCards.unit(10, 3)).graveyard(0, TestCards.unit(11, 4))
                .hand(0, TestCards.unit(12, 1)).melee(1, TestCards.unit(13, 6)).build();
        state.setPendingChoice(new PendingChoice(VIEWER, List.of(1, 3, PendingChoice.DECLINE), 0, 0, Zone.MELEE, VIEWER));
        var pick = pick(state).orElseThrow();
        assertEquals(Pick.Kind.CHOICE, pick.kind());
        assertEquals(List.of(1, 3), pick.cards().stream().map(PickCard::instance).toList(), "every option is a card");
        assertEquals(Optional.of(new Choose(List.of(1))), pick.cards().getFirst().action());
        assertEquals(List.of(new Choose(List.of(PendingChoice.DECLINE))),
                pick.commands().stream().map(command -> command.action()).toList());
        assertEquals("Skip", pick.commands().getFirst().label());
        assertTrue(pick.title().contains("Card 10"), "the source asks: " + pick.title());
    }

    @Test
    void aChoiceOnTheTableIsAnsweredOnTheBoard() {
        var state = Given.state().melee(0, TestCards.unit(10, 3)).hand(0, TestCards.unit(12, 1))
                .melee(1, TestCards.unit(13, 6)).build();
        state.setPendingChoice(new PendingChoice(VIEWER, List.of(1, 2), 0, 0, Zone.MELEE, VIEWER));
        assertTrue(pick(state).isEmpty(), "a card in the viewer's hand and one on a row");
        state.setPendingChoice(new PendingChoice(VIEWER, List.of(0, 1), 0, 0, Zone.MELEE, VIEWER, 1, List.of(),
                ChoiceKind.ROW));
        assertTrue(pick(state).isEmpty(), "rows are clicked on the board");
    }

    @Test
    void aYesNoQuestionIsAskedOnThePickerWithNoCards() {
        var state = Given.state().melee(0, TestCards.unit(10, 3)).hand(1, TestCards.unit(13, 6)).build();
        state.setPendingChoice(new PendingChoice(VIEWER, List.of(1, 0), 0, 0, Zone.MELEE, VIEWER, 1, List.of(),
                ChoiceKind.OPTION));
        var pick = pick(state).orElseThrow();
        assertEquals(Pick.Kind.CHOICE, pick.kind());
        assertTrue(pick.cards().isEmpty());
        assertEquals(List.of("Yes", "No"), pick.commands().stream().map(command -> command.label()).toList());
        assertEquals(List.of(new Choose(List.of(1)), new Choose(List.of(0))),
                pick.commands().stream().map(command -> command.action()).toList());
        assertEquals("yes or no?", pick.prompt());
    }

    @Test
    void aCreateEffectsOffersAreCardsAsPrinted() {
        var state = Given.state().melee(0, TestCards.unit(10, 3)).hand(1, TestCards.unit(13, 6)).build();
        state.setPendingChoice(new PendingChoice(VIEWER, List.of(50, 51), 0, 0, Zone.MELEE, VIEWER, 1, List.of(),
                ChoiceKind.CARD));
        var pick = pick(state).orElseThrow();
        assertEquals(List.of(50, 51), pick.cards().stream().map(PickCard::cardId).toList());
        assertTrue(pick.cards().stream().allMatch(card -> card.instance() == PickCard.OFFER));
        assertEquals(7, pick.cards().getFirst().stats().power(), "the printed power");
        assertTrue(!pick.cards().getLast().stats().unit(), "a special has none");
        var offer = pick.cards().getFirst().details().orElseThrow();
        assertEquals(PickCard.OFFER, offer.instanceId());
        assertEquals("", offer.where(), "an offer is nowhere yet");
        assertTrue(offer.effects().isEmpty());
        assertEquals(pick.cards().getFirst().stats(), offer.stats());
    }

    @Test
    void severalPicksSayHowManyAreLeft() {
        var state = Given.state().melee(0, TestCards.unit(10, 3)).graveyard(0, TestCards.unit(11, 4), TestCards.unit(12, 2))
                .hand(1, TestCards.unit(13, 6)).build();
        state.setPendingChoice(new PendingChoice(VIEWER, List.of(1, 2), 0, 0, Zone.MELEE, VIEWER, 2, List.of()));
        assertTrue(pick(state).orElseThrow().prompt().contains("2 to choose"));
    }

    private static Optional<Pick> pick(GameState state) {
        List<Action> legal = state.pendingChoice().orElseThrow().options().stream()
                .<Action>map(option -> new Choose(List.of(option))).toList();
        return Picks.of(Snapshot.of(state, Viewer.FIRST), VIEWER, legal, LEXICON, CATALOG);
    }
}
