package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.LogMsg;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Phrase;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.host.view.Question;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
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
    void theQuestionIsSaidInWords() {
        var session = MatchFixture.vanilla(54);
        var state = session.snapshot();
        int card = state.cards(HUMAN, Zone.HAND)[0];
        int cardId = state.def(card).id();
        var target = new Question(HUMAN, ChoiceKind.TARGET, List.of(card), card, 1, false);
        assertEquals("Card " + cardId + ": choose a target.", MatchStatusBuilder.question(state, target, NAMES));
        var rows = new Question(HUMAN, ChoiceKind.ROW, List.of(0), card, 1, false);
        assertEquals("Card " + cardId + ": choose a row.", MatchStatusBuilder.question(state, rows, NAMES));
    }

    @Test
    void skipOfAQuestionOnTheTableIsACommandAndThePickersQuestionsHaveNone() {
        var state = MatchFixture.playedState(55, (_, legal) -> legal.stream().anyMatch(a -> a instanceof PlayCard));
        int card = state.cards(HUMAN, Zone.HAND)[0];
        state.setPendingChoice(new PendingChoice(HUMAN, List.of(card, PendingChoice.DECLINE), card, 0, Zone.HAND, HUMAN));
        var target = MatchStatusBuilder.of(MatchFixture.seen(state), HUMAN, choices(card, PendingChoice.DECLINE), NAMES,
                OptionalInt.empty(), List.of(), Optional.empty(), false);
        assertEquals(List.of(new Command("Skip", new Choose(List.of(PendingChoice.DECLINE)))), target.commands(),
                "the target is clicked on the board, Skip is the coin's");
        assertTrue(target.prompt().endsWith("choose a target."), target.prompt());
        var rowCodes = List.of(new RowRef(0, Row.MELEE).code(), new RowRef(1, Row.RANGED).code(), PendingChoice.DECLINE);
        state.setPendingChoice(new PendingChoice(HUMAN, rowCodes, card, 0, Zone.HAND, HUMAN, 1, List.of(), ChoiceKind.ROW));
        assertEquals(List.of("Skip"), MatchStatusBuilder.of(MatchFixture.seen(state), HUMAN,
                choices(rowCodes.stream().mapToInt(Integer::intValue).toArray()), NAMES, OptionalInt.empty(), List.of(),
                Optional.empty(), false).commands().stream().map(Command::label).toList(), "rows are clicked on the board");
        state.setPendingChoice(new PendingChoice(HUMAN, List.of(77, 78, PendingChoice.DECLINE), card, 0, Zone.HAND, HUMAN,
                1, List.of(), ChoiceKind.CARD));
        assertTrue(MatchStatusBuilder.of(MatchFixture.seen(state), HUMAN, choices(77, 78, PendingChoice.DECLINE), NAMES,
                OptionalInt.empty(), List.of(), Optional.empty(), false).commands().isEmpty(), "offers and their Skip are the picker's");
        state.setPendingChoice(new PendingChoice(HUMAN, List.of(0, 1), card, 0, Zone.HAND, HUMAN, 1, List.of(),
                ChoiceKind.OPTION));
        assertTrue(MatchStatusBuilder.of(MatchFixture.seen(state), HUMAN, choices(0, 1), NAMES, OptionalInt.empty(),
                List.of(), Optional.empty(), false).commands().isEmpty(), "yes/no is asked on the picker");
    }

    private static List<Action> choices(int... options) {
        return Arrays.stream(options).<Action>mapToObj(option -> new Choose(List.of(option))).toList();
    }

    @Test
    void theLogKeepsTheLatestLinesAndTheEndHasAResult() {
        var session = MatchFixture.vanilla(55);
        MatchFixture.advance(session, _ -> false, 55);
        var log = new ArrayList<Phrase>();
        for (int i = 0; i < 20; i++) {
            log.add(Phrase.of(LogMsg.LOG_ROUND, i));
        }
        var status = MatchStatusBuilder.of(session.snapshot(), HUMAN, session.legalActions(), NAMES, OptionalInt.empty(),
                 log, Optional.empty(), false);
        assertEquals(MatchStatusBuilder.LOG_LINES, status.log().size());
        assertEquals("Round 19.", status.log().getLast());
        assertTrue(status.commands().isEmpty());
        var state = session.snapshot();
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
        var status = MatchStatusBuilder.of(session.snapshot(), HUMAN, session.legalActions(), russian, OptionalInt.empty(),
                 List.of(Phrase.of(LogMsg.LOG_YOU_PASS)), Optional.of(Phrase.of(MatchMsg.WAIT_FOR_OPPONENT)), false);
        assertTrue(status.prompt().startsWith("Замена карт"), status.prompt());
        assertEquals(List.of(new Command("Готово", new EndMulligan())), status.commands());
        assertEquals(List.of("Вы пасуете."), status.log());
        assertEquals(Optional.of("Дождитесь хода противника."), status.message());
    }

    private static MatchStatus status(MatchSession session) {
        return MatchStatusBuilder.of(session.snapshot(), HUMAN, session.legalActions(), NAMES, OptionalInt.empty(),
                List.of(), Optional.empty(), session.watching());
    }
}
