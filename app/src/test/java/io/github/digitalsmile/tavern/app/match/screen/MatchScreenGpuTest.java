package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.app.match.AiTurn;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.overlay.OverlayInks;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.settings.SettingsStore;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.face.FaceImage;
import io.github.digitalsmile.tavern.render.fixture.GpuTest;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.Optional;
import java.util.function.Consumer;

import static io.github.digitalsmile.tavern.render.fixture.Pixels.blue;
import static io.github.digitalsmile.tavern.render.fixture.Pixels.red;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen in an offscreen session with a GPU under it (ADR 0062; GB-015 fixed): the
/// session's frames show the board the renderer draws, under the overlay, as a window would. Played
/// with the mouse as `MatchScreenTestBase` plays it; skipped where no GPU device can be made.
@GpuTest
class MatchScreenGpuTest {

    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;
    private static final double ASPECT = WIDTH / (double) HEIGHT;

    private final OffscreenGpu gpu;
    private final Deque<Pending> pending = new ArrayDeque<>();
    private Session session;
    private MatchScreen.ScreenState state;

    private record Pending(AiTurn turn, Consumer<Action> answer) {
    }

    /// No composed faces: the procedural ones show.
    private static final CardFaces FACES = new CardFaces() {
        @Override
        public Optional<FaceImage> take(long key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(Collection<Long> keys) {
        }

        @Override
        public boolean hasArtwork() {
            return false;
        }

        @Override
        public void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
            onUi.accept(Optional.empty());
        }
    };

    MatchScreenGpuTest(OffscreenGpu gpu) {
        this.gpu = gpu;
    }

    @BeforeEach
    void open() {
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        AiRunner queued = (turn, answer) -> pending.add(new Pending(turn, answer));
        session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).stylesheets(sheets).session(MatchScreens.of(
                _ -> MatchFixture.controller(MatchFixture.vanilla(61)), queued).inks(LabelInks.of(ColorTokens.bundled()))
                .signs(OverlayInks.of(ColorTokens.bundled())).motion(MotionTokens.bundled())
                .settings(SettingsStore.inMemory(Settings.DEFAULT)).cardNames(_ -> MatchFixture.names()).faces(FACES)
                .quality(Quality.standard()).build());
        session.frame();
        var root = session.byId(MatchScreen.ROOT).orElseThrow();
        state = (MatchScreen.ScreenState) ((Element) root.parent()).state().orElseThrow();
        settle();
    }

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    @Test
    void theFramesShowTheBoardAndAPlayedCardLandsOnItsRow() {
        var match = state.controller().session();
        answerTheAi();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.click(button("Done"));
        settle();
        answerTheAi();
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        var before = pixel(session.frame(), slot);
        assertTrue(red(before) > blue(before), "the board's wood, drawn by the GPU: " + Integer.toHexString(before));

        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        var lane = new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.2f, 0, BoardLayout.laneZ(Lane.PLAYER_MELEE));
        var screen = state.scene().camera().screen(lane, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(card));
        settle();
        var after = pixel(session.frame(), slot);
        assertTrue(after != before, "the card lies where the surface was: " + Integer.toHexString(after) + " against "
                + Integer.toHexString(before));
    }

    private void answerTheAi() {
        for (int i = 0; i < 100 && !pending.isEmpty(); i++) {
            var next = pending.poll();
            next.answer().accept(next.turn().search().get());
            settle();
        }
    }

    private void settle() {
        session.advance(Duration.ofSeconds(8));
        session.frame();
    }

    private Element button(String label) {
        session.frame();
        return session.byRole(Role.BUTTON, label).orElseThrow(() -> new AssertionError("no button " + label));
    }

    private void clickOnCard(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        var screen = state.scene().camera().screen(centre, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    private int pixel(Image frame, Vec3 point) {
        var screen = state.scene().camera().screen(point, ASPECT);
        return frame.argb((int) (screen.x() * WIDTH), (int) (screen.y() * HEIGHT));
    }
}
