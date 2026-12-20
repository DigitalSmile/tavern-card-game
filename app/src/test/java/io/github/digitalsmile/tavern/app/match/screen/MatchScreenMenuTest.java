package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.card.face.FaceKey;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.hud.MatchResult;
import io.github.digitalsmile.tavern.app.match.menu.MatchMenu;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen's menu: AI takeover, a concession, and the language, the card style and the premium
/// cards it switches and keeps.
@Tag("data")
class MatchScreenMenuTest extends MatchScreenTestBase {

    @Test
    void aiTakesOverAnOpenMulliganAndPlaysTheMatchToItsResult() {
        answerTheAi();
        var match = state.controller().session();
        long revision = match.revision();
        assertTrue(session.byId(PickView.SCRIM).isPresent());
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        var autoplay = session.byId(MatchMenu.AUTOPLAY).orElseThrow();
        assertEquals("Let AI finish", ((Button) autoplay.widget()).label());

        session.click(autoplay);
        session.frame();
        assertFalse(state.menuOpen());
        assertTrue(session.byId(PickView.SCRIM).isEmpty());
        assertEquals("Watching the match", state.status().prompt());
        assertTrue(state.status().commands().isEmpty());
        assertEquals(revision, match.revision());
        assertEquals(1, pending.size());

        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertTrue(session.byId(MatchMenu.AUTOPLAY).isEmpty(), "both Seats already play themselves");
        session.click(session.byId(MatchMenu.RESUME).orElseThrow());
        answerTheAi();
        assertTrue(match.isOver());
        assertTrue(session.byId(MatchHud.RESULT).isPresent());
        assertEquals(BOOKED, ((Text) session.byId(MatchHud.NOTE + "-0").orElseThrow().widget()).content());
    }

    @Test
    void aConcessionIsAskedOnceMoreThenShowsTheDefeat() {
        var match = state.controller().session();
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertTrue(session.byId(MatchMenu.RESUME).isPresent());
        session.click(session.byId(MatchMenu.CONCEDE).orElseThrow());
        session.frame();
        assertTrue(session.byId(MatchMenu.CONCEDE_QUESTION).isPresent(), "asked once more");
        session.click(session.byId(MatchMenu.CONCEDE_CANCEL).orElseThrow());
        session.frame();
        assertFalse(match.isOver(), "taken back");
        assertTrue(session.byId(MatchMenu.CONCEDE_QUESTION).isEmpty());
        session.click(session.byId(MatchMenu.CONCEDE).orElseThrow());
        session.frame();
        session.click(session.byId(MatchMenu.CONCEDE_CONFIRM).orElseThrow());
        session.frame();
        assertTrue(match.isOver());
        assertTrue(session.byId(MatchMenu.PANEL).isEmpty(), "the menu closes");
        settle();
        assertTrue(session.byId(MatchHud.RESULT).isPresent());
        assertEquals(MatchResult.Verdict.DEFEAT, state.controller().status().result().orElseThrow().verdict());
        assertEquals(BOOKED, ((Text) session.byId(MatchHud.NOTE + "-0").orElseThrow().widget()).content(),
                "what the end booked is said under the result (ADR 0101)");
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertTrue(session.byId(MatchMenu.CONCEDE).isEmpty(), "nothing to concede once it is over");
        assertTrue(session.byId(MatchMenu.AUTOPLAY).isEmpty(), "the match has ended");
    }

    @Test
    void theMenuSwitchesTheLanguageAndKeepsTheChoice() {
        answerTheAi();
        assertTrue(session.byId(MatchMenu.SCRIM).isEmpty(), "the menu starts closed");
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertTrue(state.menuOpen());
        assertTrue(session.byId(MatchMenu.PANEL).isPresent());
        session.click(session.byId(MatchMenu.languageId(Language.RUSSIAN)).orElseThrow());
        session.frame();
        assertEquals(Language.RUSSIAN, state.settings().language());
        assertEquals(Language.RUSSIAN, settings.load().language(), "kept for the next run");
        assertTrue(state.controller().status().prompt().startsWith("Замена карт"), state.controller().status().prompt());
        session.click(session.byId(MatchMenu.CLOSE).orElseThrow());
        session.frame();
        assertFalse(state.menuOpen());
        session.click(button("Готово"));
        settle();
        answerTheAi();
        assertTrue(state.controller().log().stream().anyMatch(line -> line.startsWith("Раунд")), state.controller().log().toString());
    }

    @Test
    void theMenuSwitchesTheCardStyleAndTheFacesAreMadeAhead() {
        answerTheAi();
        assertTrue(state.controller().looks().style().isEmpty(), "the fixture's looks name no faces");
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertTrue(session.byId(MatchMenu.NOTE).isPresent(), "the panel says the art is missing");
        session.click(session.byId(MatchMenu.styleId(CardStyle.SIMPLE)).orElseThrow());
        session.frame();
        assertEquals(CardStyle.SIMPLE, state.settings().cards());
        assertEquals(CardStyle.SIMPLE, settings.load().cards(), "kept for the next run");
        assertEquals(Optional.of(CardStyle.SIMPLE), state.controller().looks().style());
        var hand = state.controller().session().snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var look = state.scene().cards().stream().filter(card -> card.key() == hand).findFirst().orElseThrow().look();
        assertEquals(CardLook.NO_FACE, look.face(), "a simple face is the shader's own");
        session.click(session.byId(MatchMenu.styleId(CardStyle.ARTWORK)).orElseThrow());
        session.frame();
        var art = state.scene().cards().stream().filter(card -> card.key() == hand).findFirst().orElseThrow().look();
        assertEquals(CardStyle.ARTWORK, FaceKey.of(art.face()).style(), "the board shows the new style");
        assertTrue(prefetched.contains(art.face()), "made ahead");
        assertTrue(state.scene().cards().stream().anyMatch(card -> card.look().back() != CardLook.NO_FACE),
                "the opponent's hand shows its faction's back");
    }

    @Test
    void theMenuSwitchesWhichPremiumCardsPlayAndKeepsTheChoice() {
        answerTheAi();
        assertEquals(List.of(Settings.DEFAULT.premium()), policies, "the stored policy, from the start");
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertTrue(session.byId(MatchMenu.PREMIUM_NOTE).isPresent(), "the panel says no card was baked");
        assertEquals(PremiumPolicy.FOCUSED, state.settings().premium(), "in focus by default");
        session.click(session.byId(MatchMenu.premiumId(PremiumPolicy.ALL)).orElseThrow());
        session.frame();
        assertEquals(PremiumPolicy.ALL, state.settings().premium());
        assertEquals(PremiumPolicy.ALL, settings.load().premium(), "kept for the next run");
        assertEquals(PremiumPolicy.ALL, policies.getLast());
        stops = 0;
        session.close();
        session = null;
        assertTrue(stops > 0, "leaving the screen stops the videos");
    }
}
