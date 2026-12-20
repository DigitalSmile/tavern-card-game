package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.key.Key;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.character.SeatedCharacter;
import io.github.digitalsmile.tavern.app.character.banter.Banter;
import io.github.digitalsmile.tavern.app.character.banter.BanterBook;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The seated Character's lines over the match (ADR 0158, ADR 0162).
@Tag("data")
class MatchScreenBanterTest extends MatchScreenTestBase {

    @Test
    void theCharacterGreetsOnceTheMulliganIsOverAndItsLineGoesAfterAWhile() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        open(() -> MatchFixture.vanilla(61), controller -> controller.seated(new SeatedCharacter(zyvik, Optional.empty())));
        answerTheAi();
        assertTrue(session.byId(MatchHud.SPEECH).isEmpty(), "not over the mulligan's picker");
        session.key(Key.ENTER);
        // The clock in short steps, the AI answered as it asks, so the line is caught while shown.
        for (int step = 0; step < 200 && session.byId(MatchHud.SPEECH).isEmpty(); step++) {
            var next = pending.poll();
            if (next != null) {
                next.answer().accept(next.turn().search().get());
            }
            session.advance(Duration.ofMillis(200));
            session.frame();
        }
        var line = ((Text) session.byId(MatchHud.SPEECH_LINE).orElseThrow().widget()).content();
        assertEquals(BanterBook.standard().greeting("zyvik", Language.ENGLISH).orElseThrow(), line,
                "its own greeting first (ADR 0158)");
        var bubble = region(MatchHud.SPEECH);
        var avatar = region(MatchHud.OPPONENT);
        assertTrue(bubble.left() + bubble.width() <= avatar.left() + 1, "beside the Character, at its left");
        session.advance(Duration.ofMillis(Math.round(Banter.SHOWN * 1000) + 200));
        session.frame();
        assertTrue(session.byId(MatchHud.SPEECH).isEmpty(), "gone after a while");
    }

    @Test
    void theCharacterTalksThroughTheMatch() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        open(() -> MatchFixture.vanilla(61), controller -> controller.seated(new SeatedCharacter(zyvik, Optional.empty())));
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        var said = new LinkedHashSet<String>();
        var router = session.router();
        int plays = 0;
        int frames = 0;
        int speaking = 0;
        // Five of the player's turns at 200 ms steps, each card dragged onto the melee row, the AI
        // answered as it asks; every line shown is noted.
        for (int step = 0; step < 900 && plays < 5 && !match.isOver(); step++) {
            var next = pending.poll();
            if (next != null) {
                next.answer().accept(next.turn().search().get());
            }
            if (!state.busy() && match.humanToAct() && match.snapshot().phase() == Phase.PLAYING
                    && match.legalActions().stream().anyMatch(PlayCard.class::isInstance)) {
                int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
                var from = cardScreen(card);
                var melee = laneScreen(Lane.PLAYER_MELEE);
                router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
                router.pointerMoved(melee[0], melee[1]);
                router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
                plays++;
            }
            session.advance(Duration.ofMillis(200));
            session.frame();
            var line = session.byId(MatchHud.SPEECH_LINE);
            line.ifPresent(found -> said.add(((Text) found.widget()).content()));
            if (!said.isEmpty()) {
                frames++;
                speaking += line.isPresent() ? 1 : 0;
            }
        }
        assertTrue(plays >= 3, "turns played: " + plays);
        assertTrue(said.size() >= 3, "more than the greeting: " + said);
        assertTrue(speaking >= frames * 0.6, "it talks through the match (ADR 0162): a line shown in " + speaking
                + " of " + frames + " frames");
    }
}
