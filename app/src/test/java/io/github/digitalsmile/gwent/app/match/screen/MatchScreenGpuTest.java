package io.github.digitalsmile.gwent.app.match.screen;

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
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.card.face.PortraitMarks;
import io.github.digitalsmile.gwent.app.match.AiTurn;
import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.overlay.OverlayInks;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The match screen in an offscreen session with a GPU under it (ADR 0062; GB-015 fixed): the
/// session's frames show the board the renderer draws, under the overlay, as a window would. Played
/// with the mouse as `MatchScreenTest` plays it; skipped where no GPU device can be made.
@Tag("gpu")
class MatchScreenGpuTest {

    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;
    private static final double ASPECT = WIDTH / (double) HEIGHT;
    private static OffscreenGpu gpu;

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

    @BeforeAll
    static void openGpu() {
        try {
            gpu = OffscreenGpu.open();
        } catch (IllegalStateException | UnsatisfiedLinkError e) {
            gpu = null;
        }
    }

    @AfterAll
    static void closeGpu() {
        if (gpu != null) {
            gpu.close();
        }
    }

    @BeforeEach
    void open() {
        assumeTrue(gpu != null, "no GPU device");
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        AiRunner queued = (turn, answer) -> pending.add(new Pending(turn, answer));
        session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).stylesheets(sheets).session(new MatchScreen(
                _ -> MatchFixture.controller(MatchFixture.vanilla(61)), queued, LabelInks.of(ColorTokens.bundled()),
                OverlayInks.of(ColorTokens.bundled()), MotionTokens.bundled(), SettingsStore.inMemory(Settings.DEFAULT),
                _ -> MatchFixture.names(), FACES, Quality.standard()));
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

    private static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }
}
