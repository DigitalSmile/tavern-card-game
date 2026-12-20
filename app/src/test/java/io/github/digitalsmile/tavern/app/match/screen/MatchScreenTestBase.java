package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.hit.HitTest;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.audio.SilentAudioSink;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.app.fixture.UiSession;
import io.github.digitalsmile.tavern.app.match.AiTurn;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.hold.PassHold;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.settings.SettingsStore;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.face.FaceImage;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.sign.SignArrangement;
import io.github.digitalsmile.tavern.render.video.VideoWish;
import io.github.digitalsmile.tavern.rules.action.Action;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen in a Goldberry offscreen session (ADR 0043, ADR 0044): the real widget tree, the
/// pointer routed as in a window, the session's virtual clock driving the timelines. No GPU here, so
/// the 3D canvas paints Goldberry's notice; the overlay, the routing and the playback are what is
/// tested. The AI's moves wait in a queue until the test answers them.
abstract class MatchScreenTestBase {

    static final int WIDTH = 1600;
    static final int HEIGHT = 900;
    static final double ASPECT = WIDTH / (double) HEIGHT;

    final Deque<Pending> pending = new ArrayDeque<>();
    final SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    final List<Long> prefetched = new ArrayList<>();
    /// The policies the screen set, how often it stopped the table's videos, the cards it played whole
    /// and how often it ended that.
    final List<PremiumPolicy> policies = new ArrayList<>();
    int stops;
    final List<Integer> inspected = new ArrayList<>();
    int inspectsEnded;
    MediaPlayer player;
    final PremiumCards premium = new PremiumCards() {
        @Override
        public Map<Long, Picture> pictures(List<VideoWish> wishes, int slots, double seconds) {
            return Map.of();
        }

        @Override
        public boolean baked() {
            return false;
        }

        @Override
        public boolean has(int cardId) {
            return false;
        }

        @Override
        public void policy(PremiumPolicy value) {
            policies.add(value);
        }

        @Override
        public void stop() {
            stops++;
        }

        @Override
        public Optional<MediaPlayer> inspect(int cardId, Runnable onPlaying) {
            inspected.add(cardId);
            if (player == null) {
                player = MediaPlayer.builder().sink(SilentAudioSink::new).build();
            }
            onPlaying.run();
            return Optional.of(player);
        }

        @Override
        public void endInspect() {
            inspectsEnded++;
        }
    };
    final CardFaces faces = new CardFaces() {
        @Override
        public Optional<FaceImage> take(long key) {
            return Optional.empty();
        }

        @Override
        public void prefetch(Collection<Long> keys) {
            prefetched.addAll(keys);
        }

        @Override
        public boolean hasArtwork() {
            return false;
        }

        @Override
        public void portrait(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
            portraits.add(cardId);
            portraitMarks.add(marks);
            onUi.accept(Optional.empty());
        }

        @Override
        public void portraitOverlay(int cardId, PortraitMarks marks, Consumer<Optional<Image>> onUi) {
            onUi.accept(Optional.of(Image.ofArgb(1, 1, new int[]{0})));
        }
    };
    final List<Integer> portraits = new ArrayList<>();
    final List<PortraitMarks> portraitMarks = new ArrayList<>();
    Session session;
    MatchScreen.ScreenState state;

    record Pending(AiTurn turn, Consumer<Action> answer) {
    }

    /// What the matches' end books, said on the result banner.
    static final String BOOKED = "Score: 40 points against Zyvik (T2)";

    @BeforeEach
    void open() {
        open(() -> MatchFixture.vanilla(61));
    }

    /// Opens the screen on the matches `matches` makes, after closing any open one.
    void open(Supplier<MatchSession> matches) {
        open(matches, UnaryOperator.identity());
    }

    /// Opens the screen on the matches `matches` makes, their controllers set up by `setUp`.
    void open(Supplier<MatchSession> matches, UnaryOperator<MatchController> setUp) {
        close();
        pending.clear();
        AiRunner queued = (turn, answer) -> pending.add(new Pending(turn, answer));
        session = UiSession.open(WIDTH, HEIGHT, MatchScreens.of(
                _ -> setUp.apply(MatchFixture.controller(matches.get())).onEnd(_ -> List.of(BOOKED)), queued)
                .settings(settings).faces(faces).premium(premium).build());
        session.frame();
        var root = session.byId(MatchScreen.ROOT).orElseThrow();
        state = (MatchScreen.ScreenState) ((Element) root.parent()).state().orElseThrow();
        assertTrue(state.busy(), "the opening is shown from the first frame: initState reaches the host");
        session.advance(Duration.ofMillis(200));
        assertTrue(state.busy(), "the coin and the deal take longer");
        settle();
    }

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
            session = null;
        }
        if (player != null) {
            player.close();
            player = null;
        }
    }

    /// Passes as a player would with the mouse (ADR 0125): the coin pressed and held past the hold's time.
    void passOnTheCoin() {
        var coin = coinScreen();
        session.router().pointerPressed(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(Math.round(PassHold.SECONDS * 1000) + 20));
        session.router().pointerReleased(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.frame();
    }

    float[] coinScreen() {
        var screen = state.scene().camera().screen(SignArrangement.coinAt(), ASPECT);
        return new float[]{screen.x() * WIDTH, screen.y() * HEIGHT};
    }

    /// Answers the AI's queued moves, each played to its end, until it is the human's turn.
    void answerTheAi() {
        for (int i = 0; i < 100 && !pending.isEmpty(); i++) {
            var next = pending.poll();
            next.answer().accept(next.turn().search().get());
            settle();
        }
    }

    /// Runs the clock past any timeline playing.
    void settle() {
        session.advance(Duration.ofSeconds(8));
        session.frame();
    }

    Element button(String label) {
        session.frame();
        return session.byRole(Role.BUTTON, label).orElseThrow(() -> new AssertionError("no button " + label));
    }

    float[] cardScreen(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        var screen = state.scene().camera().screen(centre, ASPECT);
        return new float[]{screen.x() * WIDTH, screen.y() * HEIGHT};
    }

    /// A frame as the game draws it: the widgets, then the scene as the renderer asks for it, which is
    /// what moves the cards' springs (ADR 0085). There is no GPU here to do the second part.
    void draw() {
        session.frame();
        state.scene().instances();
    }

    /// Where `key` is drawn now, as a frame draws it.
    Mat4 drawn(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        return state.scene().instances().get(index).model();
    }

    float[] laneScreen(Lane lane) {
        var screen = state.scene().camera().screen(new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.2f, 0, BoardLayout.laneZ(lane)), ASPECT);
        return new float[]{screen.x() * WIDTH, screen.y() * HEIGHT};
    }

    void clickOnCard(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        var screen = state.scene().camera().screen(centre, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    void clickOnLane(Lane lane) {
        var point = new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.2f, 0, BoardLayout.laneZ(lane));
        var screen = state.scene().camera().screen(point, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    void writeFrame(String name) throws IOException {
        var out = Path.of("build", "reports", name);
        Files.createDirectories(out.getParent());
        Files.write(out, session.frame().encodePng());
    }

    HitTest.Region region(String id) {
        var element = session.byId(id).orElseThrow();
        return session.regions().stream().filter(region -> region.owner() == element).findFirst().orElseThrow();
    }
}
