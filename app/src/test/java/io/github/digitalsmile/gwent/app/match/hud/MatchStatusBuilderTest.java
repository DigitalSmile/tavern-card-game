package io.github.digitalsmile.gwent.app.match.hud;

import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Phrase;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchStatusBuilderTest {

    private static final Lexicon NAMES = MatchFixture.lexicon();
    private static final int HUMAN = MatchSession.HUMAN;

    @Test
    void theMulliganOffersDone() {
        var session = MatchFixture.vanilla(51);
        MatchFixture.advance(session, legal -> legal.contains(new EndMulligan()), 51);
        var status = status(session);
        assertTrue(status.prompt().startsWith("Mulligan: click a card to swap it ("), status.prompt());
        assertEquals(List.of(new Command("Done", new EndMulligan())), status.commands());
        assertEquals(1, status.round());
    }

    @Test
    void aTurnOffersPass() {
        var session = MatchFixture.vanilla(52);
        MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlayCard), 52);
        var status = status(session);
        assertTrue(status.commands().contains(new Command("Pass", new Pass())));
        assertTrue(status.prompt().startsWith("Your turn"), status.prompt());
        assertTrue(status.question().isEmpty());
    }

    @Test
    void theOpponentsMoveHasNoButtons() {
        var session = MatchFixture.vanilla(53);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var status = status(session);
        assertTrue(status.commands().isEmpty());
        assertTrue(status.prompt().startsWith("The opponent"), status.prompt());
    }

    @Test
    void optionsAreLabelledByKind() {
        var session = MatchFixture.vanilla(54);
        var state = session.state();
        int card = state.cards(HUMAN, Zone.HAND)[0];
        int cardId = state.def(card).id();
        var target = new PendingChoice(HUMAN, List.of(card), card, 0, Zone.HAND, HUMAN);
        assertEquals("Card " + cardId + " (your hand)", MatchStatusBuilder.option(state, HUMAN, target, card, NAMES));
        assertEquals("Skip", MatchStatusBuilder.option(state, HUMAN, target, PendingChoice.DECLINE, NAMES));
        var placement = new PendingChoice(HUMAN, List.of(0, 1), card, PendingChoice.PLACE_ROW, Zone.HAND, HUMAN, 1, List.of(),
                ChoiceKind.ROW);
        assertEquals("Ranged", MatchStatusBuilder.option(state, HUMAN, placement, Row.RANGED.ordinal(), NAMES));
        var rows = new PendingChoice(HUMAN, List.of(0), card, 3, Zone.HAND, HUMAN, 1, List.of(), ChoiceKind.ROW);
        assertEquals("Enemy melee", MatchStatusBuilder.option(state, HUMAN, rows, new RowRef(1, Row.MELEE).code(), NAMES));
        var create = new PendingChoice(HUMAN, List.of(77), card, 0, Zone.HAND, HUMAN, 1, List.of(), ChoiceKind.CARD);
        assertEquals("Card 77", MatchStatusBuilder.option(state, HUMAN, create, 77, NAMES));
        var ask = new PendingChoice(HUMAN, List.of(0, 1), card, 0, Zone.HAND, HUMAN, 1, List.of(), ChoiceKind.OPTION);
        assertEquals("Yes", MatchStatusBuilder.option(state, HUMAN, ask, 1, NAMES));
        assertEquals("No", MatchStatusBuilder.option(state, HUMAN, ask, 0, NAMES));
        assertEquals("Card " + cardId + ": choose a target.", MatchStatusBuilder.question(state, target, NAMES));
    }

    @Test
    void targetsAndOffersAreNotPanelButtonsButRowsQuestionsAndSkipAre() {
        var session = MatchFixture.vanilla(55);
        MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlayCard), 55);
        var state = session.state().copy();
        int card = state.cards(HUMAN, Zone.HAND)[0];
        state.setPendingChoice(new PendingChoice(HUMAN, List.of(card, PendingChoice.DECLINE), card, 0, Zone.HAND, HUMAN));
        var target = MatchStatusBuilder.of(state, HUMAN, choices(card, PendingChoice.DECLINE), NAMES, OptionalInt.empty(),
                Optional.empty(), List.of(), Optional.empty());
        assertEquals(List.of("Skip"), target.options().stream().map(Command::label).toList(),
                "the target is clicked on the board");
        assertTrue(target.question().isPresent());
        state.setPendingChoice(new PendingChoice(HUMAN, List.of(77, 78), card, 0, Zone.HAND, HUMAN, 1, List.of(),
                ChoiceKind.CARD));
        assertTrue(MatchStatusBuilder.of(state, HUMAN, choices(77, 78), NAMES, OptionalInt.empty(), Optional.empty(),
                List.of(), Optional.empty()).options().isEmpty(), "offers are pressed on the picker");
        state.setPendingChoice(new PendingChoice(HUMAN, List.of(0, 1), card, 0, Zone.HAND, HUMAN, 1, List.of(),
                ChoiceKind.OPTION));
        assertEquals(List.of("No", "Yes"), MatchStatusBuilder.of(state, HUMAN, choices(0, 1), NAMES, OptionalInt.empty(),
                Optional.empty(), List.of(), Optional.empty()).options().stream().map(Command::label).toList());
    }

    private static List<Action> choices(int... options) {
        return Arrays.stream(options).<Action>mapToObj(option -> new Choose(List.of(option))).toList();
    }

    @Test
    void aHoveredCardShowsItsNumbersAndText() {
        var def = TestCards.unit(5, 4);
        var view = new CardView(9, HUMAN, Zone.MELEE, Optional.of(new CardView.Known("Card 5", def, 6, 2, List.of(Status.LOCK),
                "Deploy: boost self by 2.")));
        assertEquals(List.of("Card 5", "unit · power 6 (base 4) · armor 2 · provision 4", "Status: lock",
                "Deploy: boost self by 2."), MatchStatusBuilder.describe(view, NAMES));
        assertEquals(List.of("A card in the opponent's hand"),
                MatchStatusBuilder.describe(new CardView(3, 1, Zone.HAND, Optional.empty()), NAMES));
    }

    @Test
    void aLeaderShowsItsChargesAndCooldown() {
        var def = TestCards.unit(6, 0);
        var view = new CardView(40, HUMAN, Zone.COMMAND, Optional.of(new CardView.Known("Leader", def, 0, 0, List.of(),
                "", 2, 1)));
        assertTrue(MatchStatusBuilder.describe(view, NAMES).get(1).contains("· charges 2 · cooldown 1"));
    }

    @Test
    void theLogKeepsTheLatestLinesAndTheEndHasAResult() {
        var session = MatchFixture.vanilla(55);
        MatchFixture.advance(session, _ -> false, 55);
        var log = new ArrayList<Phrase>();
        for (int i = 0; i < 20; i++) {
            log.add(Phrase.of(Msg.LOG_ROUND, i));
        }
        var status = MatchStatusBuilder.of(session.state(), HUMAN, session.legalActions(), NAMES, OptionalInt.empty(),
                Optional.empty(), log, Optional.empty());
        assertEquals(MatchStatusBuilder.LOG_LINES, status.log().size());
        assertEquals("Round 19.", status.log().getLast());
        assertTrue(status.commands().isEmpty());
        var state = session.state();
        var result = status.result().orElseThrow();
        assertEquals(state.round(), result.rounds().size(), "every round played");
        assertEquals(new MatchResult.RoundScore(1, state.roundScore(1, HUMAN), state.roundScore(1, 1 - HUMAN)),
                result.rounds().getFirst());
        assertEquals(state.roundWins(HUMAN), result.playerWins());
        var outcome = state.result().orElseThrow();
        assertEquals(outcome.isDraw() ? MatchResult.Verdict.DRAW : outcome.winner() == HUMAN
                ? MatchResult.Verdict.VICTORY : MatchResult.Verdict.DEFEAT, result.verdict());
        assertEquals(NAMES.get(EventLines.matchVerdict(outcome, HUMAN)), result.summary());
    }

    @Test
    void theVerdictsHaveTheirTitles() {
        assertEquals("Victory", NAMES.get(MatchResult.Verdict.VICTORY.title()));
        assertEquals("Defeat", NAMES.get(MatchResult.Verdict.DEFEAT.title()));
        assertEquals("Draw", NAMES.get(MatchResult.Verdict.DRAW.title()));
    }

    @Test
    void theStatusSpeaksRussianWithTheSameShape() {
        var russian = new Lexicon(Texts.of(Language.RUSSIAN), MatchFixture.names());
        var session = MatchFixture.vanilla(51);
        MatchFixture.advance(session, legal -> legal.contains(new EndMulligan()), 51);
        var status = MatchStatusBuilder.of(session.state(), HUMAN, session.legalActions(), russian, OptionalInt.empty(),
                Optional.empty(), List.of(Phrase.of(Msg.LOG_YOU_PASS)), Optional.of(Phrase.of(Msg.WAIT_FOR_OPPONENT)));
        assertTrue(status.prompt().startsWith("Замена карт"), status.prompt());
        assertEquals(List.of(new Command("Готово", new EndMulligan())), status.commands());
        assertEquals(List.of("Вы пасуете."), status.log());
        assertEquals(Optional.of("Дождитесь хода противника."), status.message());
        var def = TestCards.unit(5, 4);
        var view = new CardView(9, HUMAN, Zone.MELEE, Optional.of(new CardView.Known("Card 5", def, 6, 2,
                List.of(Status.LOCK, Status.SHIELD), "")));
        assertEquals(List.of("Card 5", "отряд · сила 6 (базовая 4) · броня 2 · провизия 4", "Статус: блокировка, щит"),
                MatchStatusBuilder.describe(view, russian));
    }

    private static MatchStatus status(MatchSession session) {
        return MatchStatusBuilder.of(session.state(), HUMAN, session.legalActions(), NAMES, OptionalInt.empty(),
                Optional.empty(), List.of(), Optional.empty());
    }
}
