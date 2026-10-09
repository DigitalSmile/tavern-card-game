package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import io.github.digitalsmile.gwent.ai.agent.RandomAgent;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.menu.MatchMenu;
import io.github.digitalsmile.gwent.app.match.overlay.OverlayInks;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.quality.Tier;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Save and exit in the pause menu, and a match resumed from its replay (ADR 0102).
class SaveAndExitTest {

    private final List<Replay> saved = new ArrayList<>();
    private final AtomicInteger left = new AtomicInteger();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private MatchController open(Function<Settings, MatchController> matches, boolean savable) {
        var screen = new MatchScreen(matches, AiRunner.immediate(), LabelInks.of(ColorTokens.bundled()),
                OverlayInks.of(ColorTokens.bundled()), MotionTokens.bundled(), SettingsStore.inMemory(Settings.DEFAULT),
                _ -> MatchFixture.names(), CardFaces.NONE, Quality.of(Tier.LOW), PremiumCards.NONE,
                Optional.of(left::incrementAndGet), Optional.empty(),
                savable ? Optional.of(saved::add) : Optional.empty());
        session = Offscreen.of(1280, 720).stylesheets(GwentStyle.stylesheets())
                .fonts(GameFace.sources()).session(screen);
        session.frame();
        session.advance(Duration.ofSeconds(8));
        session.frame();
        var root = session.byId(MatchScreen.ROOT).orElseThrow();
        var state = (MatchScreen.ScreenState) ((Element) root.parent()).state().orElseThrow();
        return state.controller();
    }

    private void click(String id) {
        session.click(session.byId(id).orElseThrow(() -> new AssertionError("no " + id)));
        session.frame();
    }

    @Test
    void saveAndExitKeepsTheMatchAndLeavesIt() {
        var controller = open(_ -> MatchFixture.controller(MatchFixture.vanilla(31)), true);
        click(MatchMenu.BUTTON);
        click(MatchMenu.SAVE);
        assertEquals(List.of(controller.session().replay()), saved);
        assertEquals(1, left.get());
        assertFalse(controller.session().isOver(), "kept, not given up");
    }

    @Test
    void aMatchThatCannotBeKeptOffersNoSave() {
        open(_ -> MatchFixture.controller(MatchFixture.vanilla(32)), false);
        click(MatchMenu.BUTTON);
        assertTrue(session.byId(MatchMenu.SAVE).isEmpty());
        assertTrue(session.byId(MatchMenu.RESUME).isPresent());
    }

    @Test
    void aResumedMatchOpensOnItsTableAsItStands() {
        // given: the first 25 actions of a vanilla match
        var engine = new Engine();
        var setup = new MatchSetup(RuleSet.STANDARD, 33, TestCards.standardDeck0(), TestCards.standardDeck1());
        var whole = new MatchSession(engine, setup, new RandomAgent(1), Optional.of(new RandomAgent(2)));
        for (int i = 0; i < 25; i++) {
            var turn = whole.aiTurn();
            whole.answer(turn.revision(), turn.search().get());
        }
        var actions = whole.replay().actions();
        // when
        var controller = open(_ -> MatchFixture.controller(new MatchSession(engine, setup, new RandomAgent(1),
                Optional.empty(), 5, actions)), true);
        // then
        assertTrue(controller.session().resumed());
        assertEquals(List.of(), controller.opening().events(), "the history is not played again");
        assertEquals(actions, controller.session().replay().actions());
        assertEquals(whole.hash(), controller.session().hash());
    }
}
