package io.github.digitalsmile.gwent.app.match.screen;




import dev.goldberry.image.Image;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.hit.HitTest;
import dev.goldberry.input.key.Key;
import dev.goldberry.input.key.Mod;
import dev.goldberry.input.key.Modifiers;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.audio.SilentAudioSink;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.render.Cursor;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.text.Text;

import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.character.SeatedCharacter;
import io.github.digitalsmile.gwent.app.character.banter.Banter;
import io.github.digitalsmile.gwent.app.character.banter.BanterBook;
import io.github.digitalsmile.gwent.app.match.hud.MatchResult;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.FaceKey;
import io.github.digitalsmile.gwent.app.card.face.PortraitMarks;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.AiTurn;
import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.hold.PassHold;
import io.github.digitalsmile.gwent.app.match.menu.MatchMenu;
import io.github.digitalsmile.gwent.app.match.overlay.OverlayInks;
import io.github.digitalsmile.gwent.app.match.view.TableSide;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.quality.Tier;
import io.github.digitalsmile.gwent.render.scene.Gap;
import io.github.digitalsmile.gwent.render.sign.SignArrangement;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.render.video.VideoWish;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen in a Goldberry offscreen session (ADR 0043, ADR 0044): the real widget tree, the
/// pointer routed as in a window, the session's virtual clock driving the timelines. No GPU here, so
/// the 3D canvas paints Goldberry's notice; the overlay, the routing and the playback are what is
/// tested. The AI's moves wait in a queue until the test answers them.
class MatchScreenTest {

    private static final int WIDTH = 1600;
    private static final int HEIGHT = 900;
    private static final double ASPECT = WIDTH / (double) HEIGHT;

    private final Deque<Pending> pending = new ArrayDeque<>();
    private final SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    private final List<Long> prefetched = new ArrayList<>();
    /// The policies the screen set, how often it stopped the table's videos, the cards it played whole
    /// and how often it ended that.
    private final List<PremiumPolicy> policies = new ArrayList<>();
    private int stops;
    private final List<Integer> inspected = new ArrayList<>();
    private int inspectsEnded;
    private MediaPlayer player;
    private final PremiumCards premium = new PremiumCards() {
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
    private final CardFaces faces = new CardFaces() {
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
    private final List<Integer> portraits = new ArrayList<>();
    private final List<PortraitMarks> portraitMarks = new ArrayList<>();
    private Session session;
    private MatchScreen.ScreenState state;

    private record Pending(AiTurn turn, Consumer<Action> answer) {
    }

    /// What the matches' end books, said on the result banner.
    private static final String BOOKED = "Score: 40 points against Zyvik (T2)";

    @BeforeEach
    void open() {
        open(() -> MatchFixture.vanilla(61));
    }

    /// Opens the screen on the matches `matches` makes, after closing any open one.
    private void open(Supplier<MatchSession> matches) {
        open(matches, UnaryOperator.identity());
    }

    /// Opens the screen on the matches `matches` makes, their controllers set up by `setUp`.
    private void open(Supplier<MatchSession> matches, UnaryOperator<MatchController> setUp) {
        close();
        pending.clear();
        // The game's own cascade, its theme included (ADR 0088).
        var sheets = GwentStyle.stylesheets();
        AiRunner queued = (turn, answer) -> pending.add(new Pending(turn, answer));
        session = Offscreen.of(WIDTH, HEIGHT).stylesheets(sheets).fonts(GameFace.sources()).session(new MatchScreen(
                _ -> setUp.apply(MatchFixture.controller(matches.get())).onEnd(_ -> List.of(BOOKED)), queued,
                LabelInks.of(ColorTokens.bundled()),
                OverlayInks.of(ColorTokens.bundled()), MotionTokens.bundled(), settings, _ -> MatchFixture.names(),
                faces, Quality.of(Tier.LOW), premium));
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

    @Test
    void theSceneAndTheNumbersFillTheWindow() {
        for (var id : List.of(MatchScreen.ROOT, MatchScreen.CANVAS, MatchScreen.LABELS, MatchScreen.TAGS,
                MatchScreen.SIGNS)) {
            var region = region(id);
            assertEquals(WIDTH, region.width(), id);
            assertEquals(HEIGHT, region.height(), id);
        }
        assertTrue(session.byId(MatchHud.INFO).isPresent());
        assertEquals(state.controller().table().cards().size(), state.scene().cards().size());
    }

    @Test
    void theOpeningDealsFromTheDecksAndLeavesTheBoardOfTheState() {
        var match = state.controller().session().snapshot();
        assertEquals(state.controller().table().board(), state.board());
        var piles = state.scene().piles();
        assertEquals(4, piles.size());
        assertEquals(match.zoneSize(MatchSession.HUMAN, Zone.DECK), piles.get(Pile.PLAYER_DECK).count());
        assertEquals(match.zoneSize(MatchSession.AI, Zone.DECK), piles.get(Pile.OPPONENT_DECK).count());
        assertEquals(Optional.of(TableSide.of(match.activePlayer(), MatchSession.HUMAN)), state.board().turn());
        assertTrue(state.scene().cards().stream().anyMatch(card -> card.key() == match.leaderInstance(MatchSession.HUMAN)),
                "the leaders are on the board");
    }

    @Test
    void theResultScreenWaitsForTheLastActionAndOffersANewMatch() {
        var match = state.controller().session();
        for (int i = 0; i < 60 && !match.isOver(); i++) {
            answerTheAi();
            if (match.isOver() || !match.humanToAct()) {
                continue;
            }
            if (match.snapshot().phase() == Phase.MULLIGAN) {
                session.click(button("Done"));
            } else {
                passOnTheCoin();
            }
            if (match.isOver()) {
                session.frame();
                assertTrue(state.busy(), "the last pass is being shown");
                assertTrue(session.byId(MatchHud.RESULT).isEmpty(), "the result waits for it");
            }
            settle();
        }
        answerTheAi();
        assertTrue(match.isOver());
        settle();
        assertTrue(session.byId(MatchHud.RESULT).isPresent());
        assertTrue(session.byId(MatchHud.BANNER).isPresent());
        var crowns = state.board().player().roundWins() + state.board().opponent().roundWins();
        assertEquals(match.snapshot().roundWins(0) + match.snapshot().roundWins(1), crowns, "every crown lit");
        session.click(session.byId(MatchHud.NEW_MATCH).orElseThrow());
        session.advance(Duration.ofMillis(5));
        assertTrue(state.busy(), "the new match opens with its deal");
        settle();
        assertFalse(state.controller().session().isOver());
        assertTrue(session.byId(MatchHud.RESULT).isEmpty());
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
    }

    @Test
    void aHoveredHandCardStaysZoomedWhileThePointerMovesOnIt() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var hand = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND);
        int card = hand[hand.length / 2];
        var at = cardScreen(card);
        var router = session.router();
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(800));
        draw();
        assertEquals(OptionalInt.of(card), state.scene().hovered());
        // Every move goes through SceneInput's capture phase, which clears the hover first (ADR 0084).
        // The pointer wanders over the zoomed card, up past the top of its slot at rest.
        for (int step = 0; step < 240; step++) {
            float dx = (float) (Math.sin(step / 9.0) * 45);
            float dy = (float) (Math.cos(step / 7.0) * 60 - 20);
            router.pointerMoved(at[0] + dx, at[1] + dy);
            session.advance(Duration.ofMillis(16));
            draw();
            assertEquals(OptionalInt.of(card), state.scene().hovered(), "still hovered at step " + step);
        }
    }

    @Test
    void aZoomedHandCardStaysStillWhileAFastPointerMovesOnIt() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var hand = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND);
        int card = hand[hand.length / 2];
        var at = cardScreen(card);
        var router = session.router();
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(1500));
        var zoomed = drawn(card);
        // A mouse reports far more often than frames come (here 8 moves a frame, 2 ms apart), and every
        // move clears the hover in SceneInput's capture phase before picking (ADR 0084). Picking must
        // not move the cards: the zoomed card stays where it is drawn, zoomed (ADR 0085).
        for (int frame = 0; frame < 30; frame++) {
            for (int move = 0; move < 8; move++) {
                int step = frame * 8 + move;
                router.pointerMoved(at[0] + (float) Math.sin(step / 9.0) * 30, at[1] + (float) Math.cos(step / 7.0) * 30);
                session.advance(Duration.ofMillis(2));
            }
            assertEquals(OptionalInt.of(card), state.scene().hovered());
            assertTrue(drawn(card).near(zoomed, 1e-3f), "still zoomed at frame " + frame + ": " + drawn(card));
        }
    }

    @Test
    void aWholeRoundIsPlayedWithClicksAndTheCoin() throws IOException {
        var match = state.controller().session();
        answerTheAi();
        assertTrue(match.humanToAct());
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.click(button("Done"));
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase());

        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        assertEquals(OptionalInt.of(card), state.scene().selected(), "picked up");
        clickOnLane(Lane.PLAYER_MELEE);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(card), "played where it was dropped");
        assertTrue(state.busy(), "the play is being shown");
        assertTrue(state.scene().animating(), "the card is on its way");
        int other = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(other);
        assertTrue(state.scene().selected().isEmpty(), "input waits for the animation");
        settle();
        assertFalse(state.busy());
        writeFrame("match-screen-turn.png");

        answerTheAi();
        passOnTheCoin();
        settle();
        answerTheAi();
        assertTrue(match.snapshot().round() >= 2 || match.isOver() || match.snapshot().hasPassed(MatchSession.HUMAN));
    }

    @Test
    void thePointerGrabsAPlayableHandCardAndHoldsAPickedUpOne() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(800));
        draw();
        router.pointerMoved(at[0] + 1, at[1]);
        session.frame();
        assertEquals(BoardCursor.GRAB, state.cursor());
        assertEquals(Cursor.GRAB, router.cursor(), "through the stage's class to the box under the pointer");
        // Picked up by a click (ADR 0122), the card is held: the pointer holds it.
        router.pointerPressed(at[0] + 1, at[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerReleased(at[0] + 1, at[1], PointerEvent.Button.PRIMARY, 1);
        session.frame();
        assertEquals(OptionalInt.of(card), state.controller().selected());
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(melee[0], melee[1]);
        session.frame();
        router.pointerMoved(melee[0] + 1, melee[1]);
        assertEquals(BoardCursor.GRABBING, state.cursor());
        assertEquals(Cursor.GRABBING, router.cursor());
    }

    @Test
    void aDraggedCardClosesTheHandOnceItIsLifted() {
        // given: the pointer on a playable hand card, an open hand
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(800));
        draw();
        router.pointerMoved(at[0] + 1, at[1]);
        session.frame();
        assertEquals(Cursor.GRAB, router.cursor());
        // when: pressed and dragged towards the rows, a frame painted while the pointer is held
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerPressed(at[0] + 1, at[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved((at[0] + melee[0]) / 2, (at[1] + melee[1]) / 2);
        session.frame();
        router.pointerMoved(melee[0], melee[1]);
        session.frame();
        // then: the box holding the pointer turned to grabbing, and the drag follows it (GB-033, ADR 0164)
        assertEquals(OptionalInt.of(card), state.scene().dragged());
        assertEquals(BoardCursor.GRABBING, state.cursor());
        assertEquals(Cursor.GRABBING, router.cursor());
    }

    @Test
    void aCardIsDraggedOntoARowAndADragOffTheRowsPutsItBack() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int first = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var from = cardScreen(first);
        var melee = laneScreen(Lane.PLAYER_MELEE);

        router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved((from[0] + melee[0]) / 2, (from[1] + melee[1]) / 2);
        router.pointerMoved(melee[0], melee[1]);
        assertEquals(OptionalInt.of(first), state.scene().dragged(), "it follows the pointer");
        assertTrue(state.scene().gap().isPresent(), "the row opens where it would land");
        assertEquals(OptionalInt.of(first), state.controller().selected());
        router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(first), "dropped on the row: played");
        assertTrue(state.scene().dragged().isEmpty());
        assertTrue(state.scene().gap().isEmpty());
        settle();
        answerTheAi();

        int second = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(second);
        router.pointerPressed(at[0], at[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved(at[0] + 40, at[1] - 20);
        assertEquals(OptionalInt.of(second), state.scene().dragged());
        router.pointerReleased(at[0] + 40, at[1] - 20, PointerEvent.Button.PRIMARY, 1);
        assertEquals(Zone.HAND, match.snapshot().zoneOf(second), "let go over the hand: put back");
        assertTrue(state.controller().selected().isEmpty(), "and the click that ended the drag did nothing");
    }

    @Test
    void aUnitPickedUpByAClickOpensAGapOverARowAndGoesIntoItBetweenTheCards() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int first = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(first);
        assertEquals(OptionalInt.of(first), state.controller().selected());
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(melee[0], melee[1]);
        router.pointerMoved(melee[0] + 2, melee[1]);
        draw();
        var opened = state.scene().gap().orElseThrow(() -> new AssertionError("the row opens for it"));
        assertEquals(Lane.PLAYER_MELEE, opened.lane());
        session.click(melee[0] + 2, melee[1]);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(first));
        assertEquals(opened.index(), match.snapshot().indexOf(first), "into the gap");
        assertTrue(state.scene().gap().isEmpty(), "closed once it is played");
        settle();
        answerTheAi();

        // Left of the card on the row: the gap opens before it, and the click puts the unit there.
        int second = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(second);
        var placed = drawn(first).transformPoint(Vec3.ZERO);
        var left = state.scene().camera().screen(placed.plus(new Vec3(-0.5f, 0, 0)), ASPECT);
        router.pointerMoved(left.x() * WIDTH, left.y() * HEIGHT);
        router.pointerMoved(left.x() * WIDTH + 1, left.y() * HEIGHT);
        draw();
        int before = match.snapshot().indexOf(first);
        assertEquals(Optional.of(new Gap(Lane.PLAYER_MELEE, before)), state.scene().gap(), "just before the card");
        session.click(left.x() * WIDTH + 1, left.y() * HEIGHT);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(second));
        assertEquals(before, match.snapshot().indexOf(second), "between the cards: where the first was");
        assertEquals(before + 1, match.snapshot().indexOf(first), "which moved aside");
    }

    @Test
    void aRightClickOrEscPutsBackTheCardHeldBeforeItReachesTheTable() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(melee[0], melee[1]);
        router.pointerMoved(melee[0] + 2, melee[1]);
        draw();
        assertTrue(state.scene().gap().isPresent());
        router.pointerPressed(melee[0] + 2, melee[1], PointerEvent.Button.SECONDARY, 1);
        router.pointerReleased(melee[0] + 2, melee[1], PointerEvent.Button.SECONDARY, 1);
        draw();
        assertTrue(state.controller().selected().isEmpty(), "a right click puts it back");
        assertTrue(state.controller().inspection().isEmpty(), "rather than showing a card whole");
        assertTrue(state.scene().gap().isEmpty(), "the row closes");
        assertEquals(Zone.HAND, match.snapshot().zoneOf(card));

        // Dragged, then Esc: back in the hand, and letting go of the button does nothing more.
        var from = cardScreen(card);
        router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved((from[0] + melee[0]) / 2, (from[1] + melee[1]) / 2);
        router.pointerMoved(melee[0], melee[1]);
        assertEquals(OptionalInt.of(card), state.scene().dragged());
        session.key(Key.ESCAPE).frame();
        assertTrue(state.scene().dragged().isEmpty(), "Esc puts the dragged card back");
        assertTrue(state.scene().gap().isEmpty());
        assertTrue(state.controller().selected().isEmpty());
        assertFalse(state.menuOpen(), "and does not open the menu");
        router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
        draw();
        assertEquals(Zone.HAND, match.snapshot().zoneOf(card), "the release over the row plays nothing");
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

    @Test
    void theMulliganIsPlayedOnTheCardPicker() throws IOException {
        answerTheAi();
        var match = state.controller().session();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        assertTrue(session.byId(PickView.SCRIM).isPresent(), "the picker is up");
        var hand = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND);
        assertTrue(session.byId(PickView.cardId(hand.length - 1)).isPresent(), "the whole hand");
        writeFrame("pick-mulligan.png");
        int swapsLeft = match.snapshot().mulligansLeft(MatchSession.HUMAN);
        session.click(session.byId(PickView.cardId(0)).orElseThrow());
        assertEquals(swapsLeft - 1, match.snapshot().mulligansLeft(MatchSession.HUMAN), "the first card swapped");
        assertTrue(state.controller().pick().isPresent(), "still the mulligan");
        settle();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        assertTrue(session.byId(PickView.SCRIM).isEmpty(), "hidden to look at the board");
        session.click(session.byId(PickView.SHOW).orElseThrow());
        session.frame();
        assertTrue(session.byId(PickView.SCRIM).isPresent(), "and back");
        session.click(button("Done"));
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase());
        assertTrue(session.byId(PickView.SCRIM).isEmpty() && session.byId(PickView.SHOW).isEmpty(), "gone");
    }

    @Test
    void theBoardGoesOutOfFocusBehindThePickerAndComesBackWhenItIsHidden() {
        answerTheAi();
        session.advance(Duration.ofMillis(400));
        session.frame();
        assertEquals(1, state.scene().focus(), 1e-6, "blurred and dimmed behind the picker");
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        session.advance(Duration.ofMillis(400));
        session.frame();
        assertEquals(0, state.scene().focus(), 1e-6, "sharp again with the picker hidden");
    }

    @Test
    void aClickOnAGraveyardOpensItsBrowserUntilClosed() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        var pile = state.scene().camera().screen(BoardLayout.pile(Pile.OPPONENT_GRAVEYARD).position(), ASPECT);
        session.router().pointerPressed(pile.x() * WIDTH, pile.y() * HEIGHT, PointerEvent.Button.PRIMARY, 1);
        session.router().pointerReleased(pile.x() * WIDTH, pile.y() * HEIGHT, PointerEvent.Button.PRIMARY, 1);
        session.frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "the opponent's graveyard, browsed");
        assertTrue(session.byId(BrowseView.cardId(0)).isEmpty(), "empty at the start");
        session.click(session.byId(BrowseView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty());
    }

    @Test
    void aGraveyardWithCardsIsMarkedAndLightsUnderThePointer() {
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        assertTrue(state.scene().markedPiles().isEmpty(), "empty graveyards are not marked");
        // The first round played out through the screen, two cards and a pass, fills the graveyards.
        var router = session.router();
        int plays = 0;
        for (int i = 0; i < 80 && match.snapshot().round() < 2 && !match.isOver(); i++) {
            if (!state.busy() && match.humanToAct()) {
                if (plays < 2 && match.legalActions().stream().anyMatch(PlayCard.class::isInstance)) {
                    int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
                    var from = cardScreen(card);
                    var melee = laneScreen(Lane.PLAYER_MELEE);
                    router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
                    router.pointerMoved(melee[0], melee[1]);
                    router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
                    plays++;
                } else if (match.legalActions().stream().anyMatch(Pass.class::isInstance)) {
                    passOnTheCoin();
                } else {
                    session.key(Key.ENTER);
                }
            }
            answerTheAi();
            settle();
        }
        assertTrue(match.snapshot().round() >= 2, "a second round reached");
        // Its mulligan done, so that its picker no longer covers the board.
        for (int i = 0; i < 4 && match.snapshot().phase() == Phase.MULLIGAN; i++) {
            if (match.humanToAct()) {
                session.key(Key.ENTER);
            }
            settle();
            answerTheAi();
        }
        settle();
        assertTrue(state.scene().markedPiles().contains(Pile.PLAYER_GRAVEYARD), "a click opens it: marked (ADR 0163)");
        var pile = state.scene().camera().screen(BoardLayout.pile(Pile.PLAYER_GRAVEYARD).position(), ASPECT);
        for (int step = 0; step < 3; step++) {
            router.pointerMoved(pile.x() * WIDTH + step, pile.y() * HEIGHT);
            session.advance(Duration.ofMillis(2));
        }
        session.frame();
        assertEquals(Optional.of(Pile.PLAYER_GRAVEYARD), state.scene().hoveredPile(), "lit under the pointer");
        assertEquals(BoardCursor.POINTER, state.cursor(), "the pointer says a press acts");
        var middle = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(middle[0], middle[1] - 200);
        session.frame();
        assertTrue(state.scene().hoveredPile().isEmpty(), "and goes out off it");
    }

    @Test
    void afterARightClickALeftClickStillNeverShowsACardWhole() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        int leader = match.snapshot().leaderInstance(MatchSession.AI);
        var at = cardScreen(leader);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isPresent(), "a right click shows it");
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        clickOnCard(leader);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty(), "a left click does not (ADR 0161)");
        assertTrue(state.controller().inspection().isEmpty());
    }

    @Test
    void aRightClickShowsACardWholeUntilClosed() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        portraits.clear();
        portraitMarks.clear();
        var match = state.controller().session();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isPresent(), "shown whole");
        assertEquals(card, state.controller().inspection().orElseThrow().instanceId());
        assertEquals(List.of(match.snapshot().def(card).id()), portraits, "its portrait asked for once");
        assertEquals(List.of(new PortraitMarks(match.snapshot().power(card), OptionalInt.empty(), 0)), portraitMarks,
                "with its power now");
        assertEquals(Phase.MULLIGAN, match.snapshot().phase(), "and nothing played");
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty());
    }

    @Test
    void escapeOpensAndClosesTheMenuAndClosesTheTopmostPanel() {
        answerTheAi();
        session.key(Key.H).frame();
        assertTrue(session.byId(PickView.SHOW).isPresent(), "H hides the picker");
        session.key(Key.ESCAPE).frame();
        assertTrue(state.menuOpen(), "Esc with nothing open: the menu");
        session.key(Key.SPACE).key(Key.G).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "behind the menu the other keys do nothing");
        session.key(Key.ESCAPE).frame();
        assertFalse(state.menuOpen(), "and Esc closes it");

        var match = state.controller().session();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isPresent());
        session.key(Key.G).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "no browser over the inspect view");
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty(), "Esc closes the inspect view");
        assertFalse(state.menuOpen(), "and only that");

        session.key(Key.G).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "G: your graveyard");
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "Esc closes the browser");
        assertFalse(state.menuOpen());
        session.key(Key.G, Modifiers.of(Mod.SHIFT)).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "Shift+G: the opponent's");
        session.key(Key.G, Modifiers.of(Mod.SHIFT)).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "and again closes it");
        session.key(Key.H).frame();
        assertTrue(session.byId(PickView.PANEL).isPresent(), "H brings the picker back");
    }

    @Test
    void aKeyHeldDownFiresOnce() {
        // The window's keys ignore a held key's auto-repeats (GB-022 fixed, ADR 0108): Esc held for a
        // while opens the menu and leaves it open; G held opens the graveyard once.
        answerTheAi();
        session.hold(Key.ESCAPE, 5).frame();
        assertTrue(state.menuOpen(), "Esc held: the menu opened once and stayed");
        session.hold(Key.ESCAPE, 3).frame();
        assertFalse(state.menuOpen(), "held again: closed once");
        session.hold(Key.G, 4).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "G held: the browser once");
    }

    @Test
    void theMenuTheBrowserAndTheInspectViewCloseByTheCrossInTheirUpperRightCorner() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertInTheUpperRightCorner(MatchMenu.CLOSE, MatchMenu.PANEL);
        session.click(session.byId(MatchMenu.CLOSE).orElseThrow());
        session.frame();
        assertFalse(state.menuOpen());

        session.key(Key.G).frame();
        assertInTheUpperRightCorner(BrowseView.CLOSE, BrowseView.PANEL);
        session.click(session.byId(BrowseView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty());

        var match = state.controller().session();
        var at = cardScreen(match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0]);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertInTheUpperRightCorner(InspectView.CLOSE, InspectView.PANEL);
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty());
    }

    /// The cross `cross` lies in the upper right corner of `panel`, inside it (ADR 0088): its 10 px are
    /// measured from the panel's padding box, inside the 2 px border, and a pixel of rounding (GB-023
    /// fixed, ADR 0108).
    private void assertInTheUpperRightCorner(String cross, String panel) {
        var at = region(cross);
        var in = region(panel);
        assertTrue(at.left() >= in.left() && at.top() >= in.top() && at.left() + at.width() <= in.left() + in.width()
                && at.top() + at.height() <= in.top() + in.height(), cross + " " + at + " inside " + panel + " " + in);
        assertTrue(in.left() + in.width() - (at.left() + at.width()) <= 13, cross + " at the right: " + at + " in " + in);
        assertTrue(at.top() - in.top() <= 13, cross + " at the top: " + at + " in " + in);
        assertTrue(at.width() <= 40 && at.height() <= 40, cross + " small: " + at);
    }

    @Test
    void enterEndsTheMulliganAndSpaceHeldForASecondPasses() {
        var match = state.controller().session();
        answerTheAi();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase(), "Enter: Done");
        assertTrue(match.humanToAct());
        var router = session.router();

        session.key(Key.SPACE);
        settle();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "a tap of Space does not pass");
        assertTrue(session.byId(PassRing.RING).isEmpty());

        router.keyPressed(Key.SPACE, Modifiers.NONE, false);
        session.advance(Duration.ofMillis(500));
        session.frame();
        assertTrue(session.byId(PassRing.RING).isPresent(), "the ring fills while it is held");
        router.keyPressed(Key.SPACE, Modifiers.NONE, true);
        router.keyReleased(Key.SPACE, Modifiers.NONE);
        session.advance(Duration.ofMillis(1000));
        session.frame();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "let go after half a second: no pass");
        assertTrue(session.byId(PassRing.RING).isEmpty(), "and the ring goes");

        // Over a focused button too: the scene hears Space before the button would press itself.
        session.focus(MatchMenu.BUTTON);
        router.keyPressed(Key.SPACE, Modifiers.NONE, false);
        session.advance(Duration.ofMillis(1100));
        session.frame();
        assertFalse(state.menuOpen(), "the focused Menu button was not pressed");
        assertTrue(match.snapshot().hasPassed(MatchSession.HUMAN) || match.snapshot().round() > 1, "held a second: pass");
        router.keyReleased(Key.SPACE, Modifiers.NONE);
        session.frame();
        assertTrue(session.byId(PassRing.RING).isEmpty());
    }

    @Test
    void theMulligansPaneReadsOutTheCardThePointerIsOn() {
        answerTheAi();
        assertEquals(Phase.MULLIGAN, state.controller().session().snapshot().phase());
        assertEquals(cardName(0), paneName(), "the first card before the pointer comes");
        var router = session.router();
        var fourth = region(PickView.cardId(4));
        for (int step = 0; step < 4; step++) {
            router.pointerMoved(fourth.left() + 20 + step * 5, fourth.top() + 30 + step * 5);
            session.advance(Duration.ofMillis(2));
        }
        session.advance(Duration.ofMillis(16));
        session.frame();
        assertEquals(cardName(4), paneName(), "the card under the pointer");
        var gap = region(PickView.CARDS);
        router.pointerMoved(gap.left() + gap.width() / 2, gap.top() + gap.height() + 4);
        session.frame();
        assertEquals(cardName(4), paneName(), "kept while the pointer is off the cards");
        int swapped = state.controller().pick().orElseThrow().cards().get(4).instance();
        session.click(session.byId(PickView.cardId(4)).orElseThrow());
        settle();
        assertNotEquals(swapped, state.controller().pick().orElseThrow().cards().get(4).instance(), "swapped");
        assertEquals(cardName(4), paneName(), "the pane reads out the card in its place");
    }

    private String cardName(int index) {
        return ((Pressable) session.byId(PickView.cardId(index)).orElseThrow().widget()).name();
    }

    private String paneName() {
        return ((Text) session.byId(PickView.READ_NAME).orElseThrow().widget()).content();
    }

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

    @Test
    void aSpecialPickedUpStandsAtTheLeftUntilPutBack() {
        open(() -> MatchFixture.starter(61));
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        int special = match.legalActions().stream().filter(a -> a instanceof PlaySpecial)
                .mapToInt(a -> ((PlaySpecial) a).instanceId()).findFirst().orElseThrow();
        assertTrue(session.byId(FocusView.FOCUS).isEmpty());
        clickOnCard(special);
        session.frame();
        assertEquals(OptionalInt.of(special), state.controller().selected());
        var name = ((Text) session.byId(FocusView.NAME).orElseThrow().widget()).content();
        assertEquals(state.controller().lexicon().name(match.snapshot().def(special).id()), name);
        var plate = region(FocusView.FOCUS);
        assertTrue(plate.left() < WIDTH * 0.1 && plate.left() + plate.width() < WIDTH * 0.25, "at the left: " + plate);
        session.key(Key.ESCAPE);
        session.frame();
        assertTrue(session.byId(FocusView.FOCUS).isEmpty(), "put back: gone");
    }

    @Test
    void onceACardIsPlayedATapOfSpaceEndsTheTurn() {
        // The starter decks' leaders have charges: after a play the turn waits for End turn.
        open(() -> MatchFixture.starter(61));
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        assertTrue(match.humanToAct());
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var from = cardScreen(card);
        var melee = laneScreen(Lane.PLAYER_MELEE);
        var router = session.router();
        router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved(melee[0], melee[1]);
        router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
        settle();
        assertTrue(match.humanToAct(), "the leader is still to use: the turn waits for End turn");
        assertTrue(match.legalActions().contains(new EndTurn()));
        assertFalse(match.legalActions().contains(new Pass()), "no pass once a card is played");

        router.keyPressed(Key.SPACE, Modifiers.NONE, false);
        assertFalse(match.humanToAct(), "Space went down: the turn is over, no hold");
        assertTrue(session.byId(PassRing.RING).isEmpty(), "and no ring fills");
        router.keyReleased(Key.SPACE, Modifiers.NONE);
        settle();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "ending a turn is not a pass");
    }

    @Test
    void aPremiumCardShownWholePlaysItsStreamUnderItsFrameAndTheTableRests() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        var match = state.controller().session();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        stops = 0;
        session.frame();
        assertEquals(List.of(match.snapshot().def(card).id()), inspected, "its inspect stream, once");
        assertTrue(state.inspectPlaying());
        assertTrue(session.byId(InspectView.VIDEO).isPresent(), "the video under the portrait's frame");
        assertTrue(stops > 0, "the table's videos rest behind the panel");
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        assertEquals(1, inspectsEnded, "closing it stops the stream");
        assertFalse(state.inspectPlaying());
        assertTrue(session.byId(InspectView.VIDEO).isEmpty());
    }

    @Test
    void theCoinEndsTheMulliganOnAClickAndPassesWhenHeldAndThereIsNoCommandPanel() {
        var match = state.controller().session();
        answerTheAi();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        var coin = coinScreen();
        session.click(coin[0], coin[1]);
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase(), "a click on the coin: Done");
        assertTrue(match.humanToAct());
        assertTrue(session.byId("match-actions").isEmpty(), "no command panel");
        assertTrue(session.byRole(Role.BUTTON, "Pass").isEmpty(), "no Pass button");
        assertTrue(session.byId(MatchScreen.COIN).isPresent() && session.byId(MatchScreen.ROWS).isPresent());

        session.click(coin[0], coin[1]);
        settle();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "a click does not pass");
        var router = session.router();
        router.pointerPressed(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(400));
        session.frame();
        assertTrue(session.byId(PassRing.RING).isPresent(), "the ring fills while the coin is held");
        router.pointerReleased(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(1000));
        session.frame();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "let go early: no pass");
        assertTrue(session.byId(PassRing.RING).isEmpty());
        passOnTheCoin();
        assertTrue(match.snapshot().hasPassed(MatchSession.HUMAN) || match.snapshot().round() > 1, "held: pass");
    }

    @Test
    void whyAClickDidNothingStandsLargeAtTheBottomMiddle() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        assertTrue(session.byId(MatchHud.MESSAGE).isEmpty());
        clickOnLane(Lane.PLAYER_MELEE);
        session.frame();
        var message = session.byId(MatchHud.MESSAGE).orElseThrow();
        var text = (Text) message.children().getFirst().widget();
        assertEquals("pick up a card from your hand first", text.content());
        var at = region(MatchHud.MESSAGE);
        assertTrue(at.top() > HEIGHT * 0.85, "at the bottom: " + at);
        assertEquals(WIDTH / 2.0, at.left() + at.width() / 2, 2, "centred");
        assertTrue(at.top() + at.height() <= HEIGHT, "inside the window");
        assertTrue(session.byId("match-hint").isEmpty(), "no controls hint at the bottom (ADR 0161)");
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        assertEquals(OptionalInt.of(card), state.scene().selected(), "the message lets the pointer through");
    }

    /// Passes as a player would with the mouse (ADR 0125): the coin pressed and held past the hold's time.
    private void passOnTheCoin() {
        var coin = coinScreen();
        session.router().pointerPressed(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(Math.round(PassHold.SECONDS * 1000) + 20));
        session.router().pointerReleased(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.frame();
    }

    private float[] coinScreen() {
        var screen = state.scene().camera().screen(SignArrangement.coinAt(), ASPECT);
        return new float[]{screen.x() * WIDTH, screen.y() * HEIGHT};
    }

    /// Answers the AI's queued moves, each played to its end, until it is the human's turn.
    private void answerTheAi() {
        for (int i = 0; i < 100 && !pending.isEmpty(); i++) {
            var next = pending.poll();
            next.answer().accept(next.turn().search().get());
            settle();
        }
    }

    /// Runs the clock past any timeline playing.
    private void settle() {
        session.advance(Duration.ofSeconds(8));
        session.frame();
    }

    private Element button(String label) {
        session.frame();
        return session.byRole(Role.BUTTON, label).orElseThrow(() -> new AssertionError("no button " + label));
    }

    private float[] cardScreen(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        var screen = state.scene().camera().screen(centre, ASPECT);
        return new float[]{screen.x() * WIDTH, screen.y() * HEIGHT};
    }

    /// A frame as the game draws it: the widgets, then the scene as the renderer asks for it, which is
    /// what moves the cards' springs (ADR 0085). There is no GPU here to do the second part.
    private void draw() {
        session.frame();
        state.scene().instances();
    }

    /// Where `key` is drawn now, as a frame draws it.
    private Mat4 drawn(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        return state.scene().instances().get(index).model();
    }

    private float[] laneScreen(Lane lane) {
        var screen = state.scene().camera().screen(new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.2f, 0, BoardLayout.laneZ(lane)), ASPECT);
        return new float[]{screen.x() * WIDTH, screen.y() * HEIGHT};
    }

    private void clickOnCard(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        var screen = state.scene().camera().screen(centre, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    private void clickOnLane(Lane lane) {
        var point = new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.2f, 0, BoardLayout.laneZ(lane));
        var screen = state.scene().camera().screen(point, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    private void writeFrame(String name) throws IOException {
        var out = Path.of("build", "reports", name);
        Files.createDirectories(out.getParent());
        Files.write(out, session.frame().encodePng());
    }

    private HitTest.Region region(String id) {
        var element = session.byId(id).orElseThrow();
        return session.regions().stream().filter(region -> region.owner() == element).findFirst().orElseThrow();
    }
}
