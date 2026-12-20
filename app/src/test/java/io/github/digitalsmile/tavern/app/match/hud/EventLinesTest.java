package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.LogMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventLinesTest {

    private static List<String> lines(Event... events) {
        return EventLines.of(List.of(events), MatchFixture.seen(MatchFixture.vanillaState(41)), 0).stream()
                .map(line -> Texts.english().say(line, id -> "Card " + id)).toList();
    }

    @Test
    void theMatchIsToldFromTheHumansSeat() {
        assertEquals(List.of("You go first.", "Round 2.", "The opponent passes.", "You pass."),
                lines(new CoinFlipped(0), new RoundStarted(2, 1), new Passed(1, false), new Passed(0, true)));
        assertEquals(List.of("Round 1: you 30, opponent 25 — You win the round.", "The opponent wins the match!"),
                lines(new RoundEnded(1, 30, 25, Outcome.PLAYER_0_WINS, 1, 0), new MatchEnded(Outcome.PLAYER_1_WINS, 1, 2)));
    }

    @Test
    void hiddenAndMinorEventsSayNothing() {
        assertEquals(List.of("You swap a card."), lines(new MulliganSwapped(0, 1, 2, 0, 1), new MulliganSwapped(1, 3, 4, 0, 1),
                new TurnStarted(0)));
    }

    @Test
    void verdicts() {
        assertEquals(LogMsg.VERDICT_ROUND_DRAW, EventLines.roundVerdict(Outcome.DRAW, 0));
        assertEquals(LogMsg.VERDICT_YOU_WIN_MATCH, EventLines.matchVerdict(Outcome.PLAYER_1_WINS, 1));
        assertEquals(LogMsg.VERDICT_OPPONENT_WINS_ROUND, EventLines.roundVerdict(Outcome.PLAYER_1_WINS, 0));
    }

    @Test
    void aLineKeepsCardIdsAndIsSaidInAnyLanguage() {
        var state = MatchFixture.vanillaState(41);
        var line = EventLines.line(new Passed(1, false), MatchFixture.seen(state), 0).orElseThrow();
        assertEquals("Противник пасует.", Texts.of(Language.RUSSIAN).say(line, id -> "?"));
        var played = EventLines.of(List.of(new RoundEnded(2, 10, 12, Outcome.PLAYER_1_WINS, 0, 1)), MatchFixture.seen(state), 0).getFirst();
        assertEquals("Раунд 2: вы 10, противник 12 — Противник выиграл раунд.",
                Texts.of(Language.RUSSIAN).say(played, id -> "?"));
    }

    @Test
    void aFaceDownPlayHidesTheCardFromTheOpponentAndAFlipNamesIt() {
        assertEquals(List.of("You set Card 7 face down on your melee row.", "The opponent sets a card face down on their ranged row.",
                        "Card 9 flips face up."),
                lines(new FacedDown(3), new CardPlayed(0, 3, 7, Row.MELEE, 0), new FacedDown(4),
                        new CardPlayed(1, 4, View.HIDDEN, Row.RANGED, 0), new CardFlipped(4, 9)));
    }
}
