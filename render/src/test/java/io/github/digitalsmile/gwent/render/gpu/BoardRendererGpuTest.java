package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.media.codec.PixelFormat;
import dev.goldberry.media.codec.VideoFrame;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.media.picture.VideoPlanes;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import io.github.digitalsmile.gwent.render.anim.CardPose;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.card.CardMarks;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.card.CardPremium;
import io.github.digitalsmile.gwent.render.card.CardStatus;
import io.github.digitalsmile.gwent.render.face.DigitSheet;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.face.FaceProvider;
import io.github.digitalsmile.gwent.render.face.NumberSheet;
import io.github.digitalsmile.gwent.render.light.LightRig;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.post.PostParameters;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.quality.Tier;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.Motion;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.render.vfx.EffectClass;
import io.github.digitalsmile.gwent.render.vfx.Flavor;
import io.github.digitalsmile.gwent.render.vfx.VfxCue;
import io.github.digitalsmile.gwent.render.video.VideoProvider;
import io.github.digitalsmile.gwent.render.weather.Weather;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.scene.PileStack;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.IntToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The board renderer on a real device (ADR 0051), through Goldberry's `OffscreenGpu`: the scene a
/// match shows, compared with golden pictures; MSAA smoothing the cards' edges; a composed face
/// drawn over its card; the post chain's bloom and vignette (ADR 0060). Skipped where no GPU device
/// can be made.
class BoardRendererGpuTest {

    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;
    private static final long RED_FACE = 0x4000_0000_0000_0001L;
    private static final long POWER_SHEET = 0x4000_0000_0000_0002L;
    private static final long ARMOR_SHEET = 0x4000_0000_0000_0003L;
    private static final long ICON_SHEET = 0x4000_0000_0000_0004L;
    /// Four cells to a row, six rows, with a six-texel gutter: the layout the composer picks.
    private static final NumberSheet.Box STRIDE = new NumberSheet.Box(0, 0, 0.25f, 1 / 6f);
    private static final NumberSheet.Box GUTTER = new NumberSheet.Box(0, 0, 6 / 256f, 6 / 368f);
    private static OffscreenGpu gpu;

    @BeforeAll
    static void open() {
        try {
            gpu = OffscreenGpu.open();
        } catch (IllegalStateException | UnsatisfiedLinkError e) {
            gpu = null;
        }
    }

    @AfterAll
    static void close() {
        if (gpu != null) {
            gpu.close();
        }
    }

    @Test
    void theBoardMatchesItsGoldenPictureWithAndWithoutMsaa() {
        assumeTrue(gpu != null, "no GPU device");
        var multisampled = render(scene(), 4, FaceProvider.NONE);
        Golden.assertMatches("board-msaa4", multisampled);
        Golden.assertMatches("board-msaa1", render(scene(), 1, FaceProvider.NONE));
    }

    @Test
    void aProjectileFliesFromCardToCardWithoutBlackingTheSceneUnderMsaa() {
        assumeTrue(gpu != null, "no GPU device");
        // With MSAA a ribbon's pixels may sit just outside its strip, where pow of a negative made NaN,
        // which the bloom spread into a black square (ADR 0120).
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x4060A0, false, 1)),
                new SceneCard(2, Placement.in(Lane.OPPONENT_MELEE), new CardLook(0x6040A0, false, 2))));
        var renderer = new BoardRenderer(scene, _ -> {
        }, FaceProvider.NONE, Quality.standard().withSamples(4));
        try (var session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface())
                .session(new Canvas3d(renderer).continuous(true).depth(renderer.canvasDepth()))) {
            session.frame();
            scene.play(new VfxCue(EffectClass.DAMAGE, Flavor.PHYSICAL, 2, 1));
            for (int frame = 1; frame <= 5; frame++) {
                now[0] = frame * 0.05;
                session.advance(Duration.ofMillis(50));
                var picture = session.frame();
                int black = 0;
                for (int y = 0; y < HEIGHT; y++) {
                    for (int x = 0; x < WIDTH; x++) {
                        black += (picture.argb(x, y) & 0xFFFFFF) == 0 ? 1 : 0;
                    }
                }
                assertEquals(0, black, "black pixels at " + now[0] + " s");
            }
        }
    }

    @Test
    void msaaBlendsTheCardsEdgesIntoTheBoard() {
        assumeTrue(gpu != null, "no GPU device");
        var scene = scene();
        // A row across the player's melee row, through the cards' edges.
        int y = (int) (scene.camera().screen(new Vec3(0, 0, BoardLayout.laneZ(Lane.PLAYER_MELEE)), WIDTH / (double) HEIGHT).y() * HEIGHT);
        int single = shades(render(scene, 1, FaceProvider.NONE), y);
        int multi = shades(render(scene, 4, FaceProvider.NONE), y);
        assertTrue(multi > single, "4x MSAA has in-between shades at the edges: " + multi + " against " + single);
    }

    @Test
    void aComposedFaceIsDrawnOverItsCard() {
        assumeTrue(gpu != null, "no GPU device");
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE),
                new CardLook(0x203040, false, 1, RED_FACE, CardLook.NO_FACE))));
        FaceProvider faces = key -> key == RED_FACE ? Optional.of(FaceImage.filled(0xFFFF0000)) : Optional.empty();
        var picture = render(scene, 4, faces);
        var centre = scene.camera().screen(scene.instances().getFirst().model().transformPoint(Vec3.ZERO),
                WIDTH / (double) HEIGHT);
        int argb = picture.argb((int) (centre.x() * WIDTH), (int) (centre.y() * HEIGHT));
        int red = argb >>> 16 & 0xFF;
        int blue = argb & 0xFF;
        assertTrue(red > 2 * blue && red > 80, "the red face, lit: " + Integer.toHexString(argb));
    }

    @Test
    void aPremiumCardsVideoFadesInUnderItsOverlay() {
        assumeTrue(gpu != null, "no GPU device");
        long overlay = 0x4000_0000_0000_0002L;
        long video = 77;
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE),
                new CardLook(0x203040, false, 1, RED_FACE, CardLook.NO_FACE).premium(new CardPremium(overlay, video)))));
        FaceProvider faces = key -> key == RED_FACE ? Optional.of(FaceImage.filled(0xFFFF0000))
                : key == overlay ? Optional.of(FaceImage.filled(0)) : Optional.empty();
        var blue = blueI420();
        var asked = new ArrayList<Integer>();
        VideoProvider videos = (wishes, slots, _) -> {
            asked.add(slots);
            return wishes.stream().anyMatch(wish -> wish.key() == video) ? Map.of(video, blue) : Map.of();
        };
        var renderer = new BoardRenderer(scene, _ -> {
        }, faces, Quality.standard());
        renderer.videos(videos);
        var centre = scene.camera().screen(scene.instances().getFirst().model().transformPoint(Vec3.ZERO),
                WIDTH / (double) HEIGHT);
        int x = (int) (centre.x() * WIDTH);
        int y = (int) (centre.y() * HEIGHT);
        try (var session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface())
                .session(new Canvas3d(renderer).continuous(true).depth(renderer.canvasDepth()))) {
            int still = session.frame().argb(x, y);
            assertTrue((still >>> 16 & 0xFF) > 2 * (still & 0xFF), "the still first: " + Integer.toHexString(still));
            for (int frame = 0; frame < 4; frame++) {
                session.advance(Duration.ofMillis(200));
                session.frame();
            }
            int moving = session.frame().argb(x, y);
            assertTrue((moving & 0xFF) > 2 * (moving >>> 16 & 0xFF), "the video, faded in: " + Integer.toHexString(moving));
        }
        assertEquals(Quality.standard().videos(), asked.getFirst());
    }

    @Test
    void aPremiumCardsBorderIsFoilAndItsArtIsNot() {
        assumeTrue(gpu != null, "no GPU device");
        var plainLook = new CardLook(0x203040, false, 1, RED_FACE, CardLook.NO_FACE);
        var plain = BoardScene.board(() -> 0);
        plain.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), plainLook)));
        var premium = BoardScene.board(() -> 0);
        premium.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE),
                plainLook.premium(new CardPremium(0x4000_0000_0000_0002L, 77)))));
        FaceProvider faces = key -> key == RED_FACE ? Optional.of(FaceImage.filled(0xFFFF0000)) : Optional.empty();
        var still = render(plain, 4, faces);
        var foil = render(premium, 4, faces);
        var centre = plain.camera().screen(plain.instances().getFirst().model().transformPoint(Vec3.ZERO),
                WIDTH / (double) HEIGHT);
        int x = (int) (centre.x() * WIDTH);
        int y = (int) (centre.y() * HEIGHT);
        assertEquals(still.argb(x, y), foil.argb(x, y), "the art is untouched");
        assertTrue(Golden.differing(still, foil) > 0, "the border shines");
    }

    /// A flat blue I420 picture, BT.601 limited range.
    private static Picture blueI420() {
        int width = 16;
        int height = 16;
        return new VideoPlanes(PixelFormat.I420, width, height,
                List.of(flat(width * height, 41), flat(width * height / 4, 240), flat(width * height / 4, 110)),
                List.of(width, width / 2, width / 2), VideoFrame.ColorMatrix.BT601, false, 0);
    }

    private static ByteBuffer flat(int bytes, int value) {
        var plane = ByteBuffer.allocateDirect(bytes);
        while (plane.hasRemaining()) {
            plane.put((byte) value);
        }
        return plane.flip();
    }

    @Test
    void aLiftedCardCastsItsShadowOnTheBoard() {
        assumeTrue(gpu != null, "no GPU device");
        var empty = BoardScene.board(() -> 0);
        empty.cards(List.of());
        var lifted = BoardScene.board(() -> 0);
        var look = new CardLook(0x4060A0, false, 1);
        // A card floating 1.2 units over the centre: its shadow falls along the key light, onto the
        // board below and away from the light, half a card to the right of where the camera sees the
        // card itself. The probe is in the part of the shadow beside the card.
        float lift = 1.2f;
        lifted.cards(List.of(new SceneCard(1, Placement.at(CardPose.of(new Vec3(0, lift, 0), -Math.PI / 2)), look)));
        var toLight = LightRig.blockout().toKey();
        var shadow = toLight.times(-lift / toLight.y());
        var aspect = WIDTH / (double) HEIGHT;
        var at = empty.camera().screen(new Vec3(shadow.x() + 0.17f, 0, shadow.z()), aspect);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int bare = luminance(render(empty, 4, FaceProvider.NONE).argb(x, y));
        int dark = luminance(render(lifted, 4, FaceProvider.NONE).argb(x, y));
        assertTrue(dark < bare * 0.75, "in the card's shadow: " + dark + " against " + bare);
    }

    @Test
    void aCardReceivesTheShadowOfACardAboveIt() {
        assumeTrue(gpu != null, "no GPU device");
        // A card on the board's centre, and a second floating over it with its shadow falling on the
        // first (GB-018 fixed, ADR 0062).
        var below = new SceneCard(1, Placement.at(CardPose.of(new Vec3(0, 0.01f, 0), -Math.PI / 2)),
                new CardLook(0xC0C0C0, false, 1));
        float lift = 0.6f;
        var toLight = LightRig.blockout().toKey();
        var offset = toLight.times(lift / toLight.y());
        var above = new SceneCard(2, Placement.at(CardPose.of(new Vec3(offset.x() - 0.2f, lift, offset.z()), -Math.PI / 2)),
                new CardLook(0x4060A0, false, 2));
        var alone = BoardScene.board(() -> 0);
        alone.cards(List.of(below));
        var shaded = BoardScene.board(() -> 0);
        shaded.cards(List.of(below, above));
        var aspect = WIDTH / (double) HEIGHT;
        // The shadow lies around (-0.2, 0, 0); a point of it where the camera sees the lower card.
        Vec3 probe = null;
        for (float z = -0.35f; z <= 0.35f && probe == null; z += 0.05f) {
            for (float px = -0.45f; px <= 0.05f && probe == null; px += 0.05f) {
                var screen = shaded.camera().screen(new Vec3(px, 0.016f, z), aspect);
                var seen = shaded.pick(screen.x(), screen.y(), aspect);
                if (seen.isPresent() && seen.get().key() == 1) {
                    probe = new Vec3(px, 0.016f, z);
                }
            }
        }
        assertTrue(probe != null, "some of the shadow is in sight");
        var at = alone.camera().screen(probe, aspect);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int lit = luminance(render(alone, 4, FaceProvider.NONE).argb(x, y));
        int dark = luminance(render(shaded, 4, FaceProvider.NONE).argb(x, y));
        assertTrue(dark < lit * 0.8, "in the upper card's shadow: " + dark + " against " + lit);
    }

    @Test
    void aDissolvedCardIsGoneAndAFlashedOneIsLit() {
        assumeTrue(gpu != null, "no GPU device");
        var empty = BoardScene.board(() -> 0);
        empty.cards(List.of());
        var aspect = WIDTH / (double) HEIGHT;
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        var at = empty.camera().screen(slot, aspect);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int board = render(empty, 4, FaceProvider.NONE).argb(x, y);
        double[] now = {0};
        var burned = BoardScene.board(() -> now[0]);
        burned.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x2060C0, false, 1))));
        int card = render(burned, 4, FaceProvider.NONE).argb(x, y);
        burned.play(new VfxCue(EffectClass.BANISH, Flavor.ARCANE, 1));
        now[0] = 2;
        int gone = render(burned, 4, FaceProvider.NONE).argb(x, y);
        assertTrue(Math.abs(luminance(gone) - luminance(board)) <= 6 && (card & 0xFF) > (gone & 0xFF) + 40,
                "the board shows where the card was: " + Integer.toHexString(gone) + ", board "
                        + Integer.toHexString(board) + ", card " + Integer.toHexString(card));
        var hit = BoardScene.board(() -> 0);
        hit.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x2060C0, false, 1))));
        hit.play(new VfxCue(EffectClass.DAMAGE, Flavor.PHYSICAL, 1));
        int flashed = render(hit, 4, FaceProvider.NONE).argb(x, y);
        assertTrue((flashed >>> 16 & 0xFF) > (card >>> 16 & 0xFF) + 40, "the hit flash, red: "
                + Integer.toHexString(flashed) + " against " + Integer.toHexString(card));
    }

    @Test
    void anImpactsLightBrightensTheBoardAroundItsCardOnMediumButNotOnLow() {
        assumeTrue(gpu != null, "no GPU device");
        var aspect = WIDTH / (double) HEIGHT;
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        // Beside the card, on the board.
        var at = BoardScene.board(() -> 0).camera().screen(slot.plus(new Vec3(0.6f, -slot.y(), 0)), aspect);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int dark = luminance(render(hit(), Quality.standard().withLights(false), FaceProvider.NONE).argb(x, y));
        int lit = luminance(render(hit(), Quality.standard(), FaceProvider.NONE).argb(x, y));
        assertTrue(lit > dark + 10, "the light of the hit: " + lit + " against " + dark);
    }

    /// A card hit at its impact, its light at full.
    private static BoardScene hit() {
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x2060C0, false, 1))));
        scene.play(new VfxCue(EffectClass.DAMAGE, Flavor.FIRE, 1));
        return scene;
    }

    @Test
    void aScorchDarkensTheTableWhereTheCardBurned() {
        assumeTrue(gpu != null, "no GPU device");
        var aspect = WIDTH / (double) HEIGHT;
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        var at = BoardScene.board(() -> 0).camera().screen(new Vec3(slot.x(), 0, slot.z()), aspect);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        var bare = BoardScene.board(() -> 0);
        bare.cards(List.of());
        int board = luminance(render(bare, 4, FaceProvider.NONE).argb(x, y));
        double[] now = {0};
        var burned = BoardScene.board(() -> now[0]);
        burned.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x2060C0, false, 1))));
        burned.play(new VfxCue(EffectClass.DESTROY, Flavor.FIRE, 1));
        now[0] = 1;
        burned.decals();
        burned.cards(List.of(), Motion.of(MotionTokens.bundled()));
        now[0] = 4;
        int scorched = luminance(render(burned, Quality.standard().withLights(false), FaceProvider.NONE).argb(x, y));
        assertTrue(scorched < board * 0.6, "burnt where the card was: " + scorched + " against " + board);
    }

    @Test
    void aShockwaveBendsThePictureOnHigh() {
        assumeTrue(gpu != null, "no GPU device");
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x2060C0, false, 1)),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), new CardLook(0xC06020, true, 2)),
                new SceneCard(3, Placement.in(Lane.OPPONENT_MELEE), new CardLook(0x20C060, false, 3))));
        var still = render(scene, Quality.standard().withDistortion(true), FaceProvider.NONE);
        scene.play(new VfxCue(EffectClass.BANISH, Flavor.ARCANE, 2));
        now[0] = 0.12;
        var plain = render(scene, Quality.standard(), FaceProvider.NONE);
        var bent = render(scene, Quality.standard().withDistortion(true), FaceProvider.NONE);
        int differing = Golden.differing(plain, bent);
        assertTrue(differing > 200, "the ring moves pixels: " + differing);
        assertTrue(Golden.differing(still, render(scene, Quality.standard(), FaceProvider.NONE)) > 0, "the banish shows");
    }

    @Test
    void theSamplesAreTheMostTheDeviceHasUpToTheQualitys() {
        assumeTrue(gpu != null, "no GPU device");
        for (int asked : new int[]{1, 2, 4, 8}) {
            var renderer = new BoardRenderer(BoardScene.board(() -> 0), _ -> {
            }, FaceProvider.NONE, Quality.standard().withSamples(asked));
            Offscreen.of(64, 36).gpu(gpu.surface()).render(new Canvas3d(renderer));
            assertTrue(renderer.samples() >= 1 && renderer.samples() <= asked
                    && Integer.bitCount(renderer.samples()) == 1, asked + " asked, " + renderer.samples() + " drawn");
        }
    }

    @Test
    void theFacesDrawTheirPowerFromTheNumberSheetInItsTone() {
        assumeTrue(gpu != null, "no GPU device");
        // A white sheet: whatever cell is read, the digit is white; its tone tints it.
        var sheet = new NumberSheet(POWER_SHEET, ARMOR_SHEET, ICON_SHEET, 4, STRIDE, GUTTER,
                new NumberSheet.Box(0.3f, 0.3f, 0.7f, 0.7f), new NumberSheet.Box(0.8f, 0.05f, 0.95f, 0.15f),
                new NumberSheet.Box(0.75f, 0.02f, 0.98f, 0.2f), new NumberSheet.Box(0.3f, 0.3f, 0.7f, 0.7f));
        FaceProvider faces = new FaceProvider() {
            @Override
            public Optional<FaceImage> take(long key) {
                return key == POWER_SHEET || key == ARMOR_SHEET || key == ICON_SHEET
                        ? Optional.of(FaceImage.filled(0xFFFFFFFF)) : Optional.empty();
            }

            @Override
            public Optional<NumberSheet> numbers() {
                return Optional.of(sheet);
            }
        };
        int plain = centre(CardMarks.PLAIN, faces);
        int base = centre(new CardMarks(7, CardMarks.Tone.BASE, 0, false), faces);
        int boosted = centre(new CardMarks(7, CardMarks.Tone.BOOSTED, 0, false), faces);
        int damaged = centre(new CardMarks(7, CardMarks.Tone.DAMAGED, 0, false), faces);
        assertTrue(luminance(base) > luminance(plain) + 60, "a white digit: " + Integer.toHexString(base));
        assertTrue((boosted >>> 8 & 0xFF) > (boosted >>> 16 & 0xFF) + 60, "green: " + Integer.toHexString(boosted));
        assertTrue((damaged >>> 16 & 0xFF) > (damaged >>> 8 & 0xFF) + 60, "red: " + Integer.toHexString(damaged));
    }

    @Test
    void aPowerAboveTheSheetsCellsIsWrittenFromTheDigitSheet() {
        assumeTrue(gpu != null, "no GPU device");
        // The number sheet is transparent, the digit sheet white: a power of 35 is bright only where
        // its digits are written from the digit sheet (ADR 0120).
        var sheet = new NumberSheet(POWER_SHEET, ARMOR_SHEET, ICON_SHEET, 4, STRIDE, GUTTER,
                new NumberSheet.Box(0.3f, 0.3f, 0.7f, 0.7f), new NumberSheet.Box(0.8f, 0.05f, 0.95f, 0.15f),
                new NumberSheet.Box(0.75f, 0.02f, 0.98f, 0.2f), new NumberSheet.Box(0.3f, 0.3f, 0.7f, 0.7f));
        long digitsKey = 0x4000_0000_0000_0011L;
        var glyphs = new ArrayList<DigitSheet.Glyph>();
        for (int digit = 0; digit <= 9; digit++) {
            glyphs.add(new DigitSheet.Glyph(new NumberSheet.Box(0, 0, 1, 1), 0.6f));
        }
        var digits = new DigitSheet(digitsKey, glyphs);
        var withDigits = numbersOnly(sheet, Optional.of(digits), digitsKey);
        var withoutDigits = numbersOnly(sheet, Optional.empty(), digitsKey);
        var marks = new CardMarks(35, CardMarks.Tone.BASE, 0, false);
        int written = luminance(centre(marks, withDigits));
        int bare = luminance(centre(marks, withoutDigits));
        assertTrue(written > bare + 60, "35 written: " + written + " against " + bare);
        int boosted = centre(new CardMarks(35, CardMarks.Tone.BOOSTED, 0, false), withDigits);
        assertTrue((boosted >>> 8 & 0xFF) > (boosted >>> 16 & 0xFF) + 60, "in its tone: " + Integer.toHexString(boosted));
    }

    /// Faces with `sheet`'s layers transparent and `digits`' layer white.
    private static FaceProvider numbersOnly(NumberSheet sheet, Optional<DigitSheet> digits, long digitsKey) {
        return new FaceProvider() {
            @Override
            public Optional<FaceImage> take(long key) {
                return key == digitsKey ? Optional.of(FaceImage.filled(0xFFFFFFFF))
                        : key == POWER_SHEET || key == ARMOR_SHEET || key == ICON_SHEET ? Optional.of(FaceImage.filled(0))
                        : Optional.empty();
            }

            @Override
            public Optional<NumberSheet> numbers() {
                return Optional.of(sheet);
            }

            @Override
            public Optional<DigitSheet> digits() {
                return digits;
            }
        };
    }

    @Test
    void thePackedNumbersReadTheirOwnCellWhereverTheCardIs() {
        assumeTrue(gpu != null, "no GPU device");
        // Numbers that are multiples of the grid's columns sit at the start of a row: an interpolated
        // 3.9999998 instead of 4 reads column ~4 of row 0, past the grid. The marks reach the shader
        // flat and rounded, and a far or tilted card's mip level stays inside the cell's gutter
        // (ADR 0053). Only the inside of the number's own cell is blue; everything else is red.
        assertReadsItsCell(4, new CardMarks(4, CardMarks.Tone.BASE, 0, false), true);
        assertReadsItsCell(8, new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 8, true), false);
        assertReadsItsCell(5, new CardMarks(5, CardMarks.Tone.BASE, 0, false), true);
    }

    private static void assertReadsItsCell(int number, CardMarks marks, boolean power) {
        var middle = new NumberSheet.Box(0.3f, 0.35f, 0.7f, 0.65f);
        var corner = new NumberSheet.Box(0.05f, 0.05f, 0.1f, 0.1f);
        var sheet = new NumberSheet(POWER_SHEET, ARMOR_SHEET, ICON_SHEET, 4, STRIDE, GUTTER, power ? middle : corner,
                power ? corner : middle, new NumberSheet.Box(0.12f, 0.05f, 0.15f, 0.1f),
                new NumberSheet.Box(0.4f, 0.4f, 0.6f, 0.6f));
        var layer = cells(sheet.cellOf(number));
        long key = power ? POWER_SHEET : ARMOR_SHEET;
        FaceProvider faces = new FaceProvider() {
            @Override
            public Optional<FaceImage> take(long asked) {
                return asked == key ? Optional.of(layer) : asked == POWER_SHEET || asked == ARMOR_SHEET
                        || asked == ICON_SHEET ? Optional.of(FaceImage.filled(0)) : Optional.empty();
            }

            @Override
            public Optional<NumberSheet> numbers() {
                return Optional.of(sheet);
            }
        };
        for (float shift : new float[]{0, 0.0013f, 0.0029f, 0.0047f, 0.31f}) {
            var scene = BoardScene.board(() -> 0);
            // Tilted cards are lifted clear of the board: the last one leans towards the camera, smaller
            // and at a grazing angle, so its digits come from a coarse mip level.
            var pose = CardPose.of(new Vec3(shift, 0.008f + shift, 0.64f + shift / 3 - 2 * shift), -Math.PI / 2 - shift);
            scene.cards(List.of(new SceneCard(1, Placement.at(pose), new CardLook(0x203040, false, 1).marks(marks))));
            var picture = render(scene, 4, faces);
            var model = scene.instances().getFirst().model();
            int wrong = 0;
            int checked = 0;
            for (float u = 0.36f; u <= 0.64f; u += 0.02f) {
                for (float v = 0.4f; v <= 0.6f; v += 0.02f) {
                    var local = new Vec3((u - 0.5f) * CardMesh.WIDTH, (0.5f - v) * CardMesh.HEIGHT, CardMesh.THICKNESS / 2);
                    var at = scene.camera().screen(model.transformPoint(local), WIDTH / (double) HEIGHT);
                    int argb = picture.argb((int) (at.x() * WIDTH), (int) (at.y() * HEIGHT));
                    checked++;
                    if ((argb >>> 16 & 0xFF) >= (argb & 0xFF)) {
                        wrong++;
                    }
                }
            }
            assertEquals(0, wrong, number + " at shift " + shift + ": " + wrong + " of " + checked
                    + " pixels read another cell");
        }
    }

    /// A layer whose `blue` cell is blue and everything else red, premultiplied BGRA.
    private static FaceImage cells(NumberSheet.Box blue) {
        var pixels = ByteBuffer.allocate(FaceImage.WIDTH * FaceImage.HEIGHT * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int y = 0; y < FaceImage.HEIGHT; y++) {
            for (int x = 0; x < FaceImage.WIDTH; x++) {
                float u = (x + 0.5f) / FaceImage.WIDTH;
                float v = (y + 0.5f) / FaceImage.HEIGHT;
                boolean inside = u >= blue.u0() && u < blue.u1() && v >= blue.v0() && v < blue.v1();
                pixels.putInt(inside ? 0xFF0000FF : 0xFFFF0000);
            }
        }
        return FaceImage.of(pixels.flip());
    }

    @Test
    void aShieldedCardWearsAGoldenWard() {
        assumeTrue(gpu != null, "no GPU device");
        int bare = edge(CardMarks.PLAIN);
        int shielded = edge(new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 0, true));
        assertTrue((shielded >>> 16 & 0xFF) > (bare >>> 16 & 0xFF) + 40, "golden at the edge: "
                + Integer.toHexString(shielded) + " against " + Integer.toHexString(bare));
    }

    @Test
    void theStatusesShowOnTheCardsFace() {
        assumeTrue(gpu != null, "no GPU device");
        var plain = bigCard(Set.of());
        var locked = bigCard(Set.of(CardStatus.LOCK));
        assertTrue(saturation(locked) < saturation(plain) * 0.92, "steel chains over the blue: " + saturation(locked)
                + " against " + saturation(plain));
        var poisoned = bigCard(Set.of(CardStatus.POISON));
        assertTrue(greenness(poisoned) > greenness(plain) + 0.06, "a green film: " + greenness(poisoned) + " against "
                + greenness(plain));
        int bareEdge = bigCard(Set.of()).at(0.015f, 0.5f);
        int veiledEdge = bigCard(Set.of(CardStatus.VEIL)).at(0.015f, 0.5f);
        assertTrue((veiledEdge >>> 16 & 0xFF) > (bareEdge >>> 16 & 0xFF) + 30, "a violet shimmer at the edge: "
                + Integer.toHexString(veiledEdge) + " against " + Integer.toHexString(bareEdge));
        var marked = bigCard(Set.of(CardStatus.SPYING, CardStatus.RESILIENCE));
        int pupil = marked.at(0.22f, 0.93f);
        int shank = marked.at(0.43f, 0.944f);
        for (int argb : new int[]{pupil, shank}) {
            assertTrue((argb & 0xFF) > (argb >>> 16 & 0xFF) + 30, "a status-icon glyph: " + Integer.toHexString(argb));
        }
        int banner = plain.at(0.22f, 0.93f);
        assertTrue((banner & 0xFF) < (pupil & 0xFF) - 30, "the plain banner is dark there: " + Integer.toHexString(banner));
    }

    @Test
    void theStatusesMatchTheirGoldenPicture() {
        assumeTrue(gpu != null, "no GPU device");
        var scene = BoardScene.board(() -> 0);
        var looks = List.of(Set.of(CardStatus.LOCK), Set.of(CardStatus.POISON, CardStatus.DOOMED),
                Set.of(CardStatus.VEIL, CardStatus.SHIELD), Set.of(CardStatus.SPYING, CardStatus.RESILIENCE));
        var cards = new ArrayList<SceneCard>();
        for (int i = 0; i < looks.size(); i++) {
            var pose = CardPose.of(new Vec3(-3.0f + 2.0f * i, 0.05f, 0.3f), -Math.PI / 2).scaled(1.9f);
            cards.add(new SceneCard(i, Placement.at(pose), new CardLook(0x2060C0 + 0x302000 * i, i % 2 == 1, i)
                    .marks(new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 0, looks.get(i)))));
        }
        scene.cards(cards);
        Golden.assertMatches("statuses", render(scene, 4, FaceProvider.NONE));
    }

    @Test
    void theRowsWeatherMatchesItsGoldenPicture() {
        assumeTrue(gpu != null, "no GPU device");
        double[] now = {0};
        var scene = scene(() -> now[0]);
        scene.weather(Map.of(Lane.OPPONENT_RANGED, Weather.FOG, Lane.OPPONENT_MELEE, Weather.CATACLYSM,
                Lane.PLAYER_MELEE, Weather.FROST, Lane.PLAYER_RANGED, Weather.DRAGONS_DREAM));
        now[0] = 3;
        Golden.assertMatches("weather", render(scene, 4, FaceProvider.NONE));
    }

    @Test
    void weatherChangesTheGroundAndTheCardsUnderIt() {
        assumeTrue(gpu != null, "no GPU device");
        var aspect = WIDTH / (double) HEIGHT;
        // The table at the right end of the player's melee row, where no card lies.
        var ground = BoardScene.board(() -> 0).camera().screen(new Vec3(3.2f, 0, BoardLayout.MELEE_Z), aspect);
        int gx = (int) (ground.x() * WIDTH);
        int gy = (int) (ground.y() * HEIGHT);
        var plain = weathered(Map.of());
        var frosted = weathered(Map.of(Lane.PLAYER_MELEE, Weather.FROST));
        var rained = weathered(Map.of(Lane.PLAYER_MELEE, Weather.RAIN));
        int dry = plain.picture().argb(gx, gy);
        int ice = frosted.picture().argb(gx, gy);
        int wet = rained.picture().argb(gx, gy);
        assertTrue((ice & 0xFF) > (dry & 0xFF) + 40, "ice on the ground: " + Integer.toHexString(ice) + " against "
                + Integer.toHexString(dry));
        assertTrue(luminance(wet) < luminance(dry), "wet ground is darker: " + Integer.toHexString(wet) + " against "
                + Integer.toHexString(dry));
        int edge = plain.at(0.03f, 0.5f);
        int rimed = frosted.at(0.03f, 0.5f);
        assertTrue(luminance(rimed) > luminance(edge) + 30, "rime on the card's edge: " + Integer.toHexString(rimed)
                + " against " + Integer.toHexString(edge));
    }

    /// A lone melee card under `weather`, 3 s after it came, drawn without effect lights.
    private static BigCard weathered(Map<Lane, Weather> weather) {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x2060C0, false, 1))));
        scene.weather(weather);
        now[0] = 3;
        scene.due(now[0]);
        return new BigCard(render(scene, Quality.standard().withLights(false), FaceProvider.NONE), scene);
    }

    /// A card drawn three times its size in the board's middle, with `statuses`, and where its face is.
    private record BigCard(Image picture, BoardScene scene) {

        /// The colour at `(u, v)` of the face, from its top left.
        int at(float u, float v) {
            var local = new Vec3((u - 0.5f) * CardMesh.WIDTH, (0.5f - v) * CardMesh.HEIGHT, CardMesh.THICKNESS / 2);
            var screen = scene.camera().screen(scene.instances().getFirst().model().transformPoint(local),
                    WIDTH / (double) HEIGHT);
            return picture.argb((int) (screen.x() * WIDTH), (int) (screen.y() * HEIGHT));
        }
    }

    private static BigCard bigCard(Set<CardStatus> statuses) {
        var scene = BoardScene.board(() -> 0);
        var pose = CardPose.of(new Vec3(0, 0.05f, 0.4f), -Math.PI / 2).scaled(3);
        scene.cards(List.of(new SceneCard(1, Placement.at(pose), new CardLook(0x2060C0, false, 1)
                .marks(new CardMarks(CardMarks.NONE, CardMarks.Tone.BASE, 0, statuses)))));
        return new BigCard(render(scene, Quality.standard().withBloom(false), FaceProvider.NONE), scene);
    }

    /// The mean of each probe's brightest channel less its darkest, over the face's middle.
    private static double saturation(BigCard card) {
        return middle(card, argb -> Math.max(argb >>> 16 & 0xFF, Math.max(argb >>> 8 & 0xFF, argb & 0xFF))
                - Math.min(argb >>> 16 & 0xFF, Math.min(argb >>> 8 & 0xFF, argb & 0xFF)));
    }

    /// The mean share of green in each probe over the face's middle.
    private static double greenness(BigCard card) {
        return middle(card, argb -> (argb >>> 8 & 0xFF) / (1.0 + (argb >>> 16 & 0xFF) + (argb >>> 8 & 0xFF) + (argb & 0xFF)));
    }

    private static double middle(BigCard card, IntToDoubleFunction measure) {
        double sum = 0;
        int count = 0;
        for (float u = 0.3f; u <= 0.7f; u += 0.02f) {
            for (float v = 0.3f; v <= 0.7f; v += 0.02f) {
                sum += measure.applyAsDouble(card.at(u, v));
                count++;
            }
        }
        return sum / count;
    }

    @Test
    void theHoveredHandCardIsZoomedWhole() {
        assumeTrue(gpu != null, "no GPU device");
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        var cards = new ArrayList<SceneCard>();
        for (int key = 0; key < 8; key++) {
            cards.add(new SceneCard(key, Placement.in(Lane.PLAYER_HAND), new CardLook(0x4060A0 + 0x081000 * key, key % 3 == 0, key)));
        }
        scene.cards(cards);
        scene.hover(OptionalInt.of(3));
        for (int step = 1; step <= 120; step++) {
            now[0] = step / 60.0;
            scene.instances();
        }
        Golden.assertMatches("hand-hover", render(scene, 4, FaceProvider.NONE));
    }

    @Test
    void theRendererBringsItsOwnDepthAtEveryQuality() {
        for (var tier : Tier.values()) {
            assertEquals(Canvas3d.Depth.NONE, new BoardRenderer(BoardScene.board(), _ -> {
            }, FaceProvider.NONE, Quality.of(tier)).canvasDepth(), tier + ": the HDR scene has its own depth");
        }
    }

    @Test
    void aMarkedCardsRimIsAThinGreenBandWithANarrowGlow() {
        assumeTrue(gpu != null, "no GPU device");
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x203040, false, 1))));
        scene.marked(Set.of(1));
        var model = scene.instances().getFirst().model();
        var bloomed = render(scene, Quality.standard(), FaceProvider.NONE);
        var plain = render(scene, Quality.standard().withBloom(false), FaceProvider.NONE);
        // In the band, a little inside the left edge; outside it, on the board; well inside, on the face.
        int band = pixel(bloomed, scene, model.transformPoint(new Vec3(-CardMesh.WIDTH / 2 + 0.005f * CardMesh.HEIGHT, 0, 0)));
        var beside = model.transformPoint(new Vec3(-CardMesh.WIDTH / 2 - 0.04f, 0, 0));
        int glow = (pixel(bloomed, scene, beside) >>> 8 & 0xFF) - (pixel(plain, scene, beside) >>> 8 & 0xFF);
        int face = pixel(bloomed, scene, model.transformPoint(new Vec3(-CardMesh.WIDTH / 2 + 0.06f * CardMesh.HEIGHT, 0, 0)));
        int r = band >>> 16 & 0xFF;
        int g = band >>> 8 & 0xFF;
        int b = band & 0xFF;
        assertTrue(g > r + 40 && g > b + 40, "the band is green: " + Integer.toHexString(band));
        assertTrue((face >>> 8 & 0xFF) < g / 2, "the face just inside it is not: " + Integer.toHexString(face));
        // A little brighter at the owner's request (ADR 0089): it shows past the edge, and stays narrow.
        assertTrue(glow >= 4 && glow <= 12, "its glow shows and stays narrow, barely past the edge here: " + glow);
    }

    private static int pixel(Image image, BoardScene scene, Vec3 point) {
        var at = scene.camera().screen(point, WIDTH / (double) HEIGHT);
        return image.argb((int) (at.x() * WIDTH), (int) (at.y() * HEIGHT));
    }

    @Test
    void theCornersAreDarkerThanTheyWouldBeWithoutTheVignette() {
        assumeTrue(gpu != null, "no GPU device");
        var empty = BoardScene.board(() -> 0);
        empty.cards(List.of());
        var faded = new BoardRenderer(empty, _ -> {
        }, FaceProvider.NONE, Quality.standard());
        var flat = new BoardRenderer(empty, _ -> {
        }, FaceProvider.NONE, Quality.standard(), LightRig.blockout(),
                PostParameters.standard().plain());
        var withVignette = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).render(new Canvas3d(faded));
        var without = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).render(new Canvas3d(flat));
        int corner = luminance(withVignette.argb(4, HEIGHT - 4));
        int bare = luminance(without.argb(4, HEIGHT - 4));
        assertTrue(corner < bare, "the corner, darkened: " + corner + " against " + bare);
        int middle = luminance(withVignette.argb(WIDTH / 2, HEIGHT / 2));
        assertTrue(Math.abs(middle - luminance(without.argb(WIDTH / 2, HEIGHT / 2))) <= 3, "the middle stays");
    }

    @Test
    void theBoardBehindAPanelBlursAndDimsOnMediumAndOnlyDimsOnLow() {
        assumeTrue(gpu != null, "no GPU device");
        double[] now = {0};
        var scene = scene(() -> now[0]);
        var medium = Quality.standard();
        var low = Quality.of(Tier.LOW);
        var sharp = render(scene, medium, FaceProvider.NONE);
        var sharpLow = render(scene, low, FaceProvider.NONE);
        scene.focus(true);
        now[0] = 1;
        var covered = render(scene, medium, FaceProvider.NONE);
        var coveredLow = render(scene, low, FaceProvider.NONE);
        assertTrue(meanLuminance(covered) < meanLuminance(sharp) * 0.7, "dimmed: " + meanLuminance(covered)
                + " against " + meanLuminance(sharp));
        assertTrue(meanLuminance(coveredLow) < meanLuminance(sharpLow) * 0.7, "dimmed on Low too");
        double blurred = contrast(covered) / contrast(sharp);
        double dimmed = contrast(coveredLow) / contrast(sharpLow);
        assertTrue(blurred < 0.6, "the edges soften on Medium: " + blurred);
        assertTrue(dimmed > 0.85, "but not on Low: " + dimmed);
        scene.focus(false);
        now[0] = 2;
        assertTrue(Golden.differing(sharp, render(scene, medium, FaceProvider.NONE)) < 50, "sharp again");
    }

    @Test
    void aLeadersAbilityDeepensTheVignetteAndSplitsTheColoursOnHigh() {
        assumeTrue(gpu != null, "no GPU device");
        double[] now = {0};
        var scene = scene(() -> now[0]);
        var high = Quality.of(Tier.HIGH);
        var still = render(scene, high, FaceProvider.NONE);
        scene.play(new VfxCue(EffectClass.LEADER, Flavor.ARCANE, 0));
        now[0] = 0.12;
        var split = render(scene, high, FaceProvider.NONE);
        var whole = render(scene, high.withChromatic(false), FaceProvider.NONE);
        assertTrue(Golden.differing(whole, split) > 500, "red and blue pulled apart: " + Golden.differing(whole, split));
        int corner = luminance(whole.argb(4, HEIGHT - 4));
        int before = luminance(still.argb(4, HEIGHT - 4));
        assertTrue(corner < before, "the corner, darker in the pulse: " + corner + " against " + before);
    }

    @Test
    void aLeadersAbilityLeavesItsCardReadable() {
        assumeTrue(gpu != null, "no GPU device");
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x806040, true, 1))));
        var at = scene.camera().screen(scene.instances().getFirst().model().transformPoint(Vec3.ZERO), WIDTH / (double) HEIGHT);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int still = luminance(render(scene, 4, FaceProvider.NONE).argb(x, y));
        scene.play(new VfxCue(EffectClass.LEADER, Flavor.PHYSICAL, 1));
        // ADR 0126: the card washed out to a glowing slab, about 2.4 times as bright for the whole flare.
        // Now only the first moment's flash brightens it much, and then a little.
        for (double t : new double[]{0.05, 0.1, 0.15, 0.25, 0.5, 0.7}) {
            now[0] = t;
            int flared = luminance(render(scene, 4, FaceProvider.NONE).argb(x, y));
            double limit = t < 0.15 ? 2.0 : 1.6;
            assertTrue(flared < still * limit, "the face's middle at " + t + " s: " + flared + " against " + still);
        }
    }

    /// The mean luminance of `picture`.
    private static double meanLuminance(Image picture) {
        long sum = 0;
        for (int y = 0; y < picture.height(); y++) {
            for (int x = 0; x < picture.width(); x++) {
                sum += luminance(picture.argb(x, y));
            }
        }
        return sum / (double) (picture.width() * picture.height());
    }

    /// How much neighbouring pixels of `picture` differ, against its mean: lower when blurred, the
    /// same when only dimmed.
    private static double contrast(Image picture) {
        long sum = 0;
        for (int y = 0; y < picture.height(); y += 2) {
            for (int x = 1; x < picture.width(); x++) {
                sum += Math.abs(luminance(picture.argb(x, y)) - luminance(picture.argb(x - 1, y)));
            }
        }
        return sum / meanLuminance(picture);
    }

    /// Two rows of cards on each side, still.
    private static BoardScene scene() {
        return scene(() -> 0);
    }

    /// Two rows of cards on each side, still, on `clock`.
    private static BoardScene scene(DoubleSupplier clock) {
        var scene = BoardScene.board(clock);
        var cards = new ArrayList<SceneCard>();
        int key = 0;
        for (var lane : List.of(Lane.PLAYER_MELEE, Lane.PLAYER_RANGED, Lane.OPPONENT_MELEE, Lane.OPPONENT_RANGED)) {
            for (int i = 0; i < 4; i++) {
                cards.add(new SceneCard(key, Placement.in(lane), new CardLook(0x4060A0 + 0x101000 * i, i % 2 == 0, key)));
                key++;
            }
        }
        scene.cards(cards);
        return scene;
    }

    private static Image render(BoardScene scene, int samples, FaceProvider faces) {
        return render(scene, Quality.standard().withSamples(samples), faces);
    }

    private static Image render(BoardScene scene, Quality quality, FaceProvider faces) {
        var renderer = new BoardRenderer(scene, _ -> {
        }, faces, quality);
        return Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).render(new Canvas3d(renderer).depth(renderer.canvasDepth()));
    }

    /// The colour at the centre of a lone melee card with `marks`.
    private static int centre(CardMarks marks, FaceProvider faces) {
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x203040, false, 1).marks(marks))));
        var at = scene.camera().screen(scene.instances().getFirst().model().transformPoint(Vec3.ZERO), WIDTH / (double) HEIGHT);
        return render(scene, 4, faces).argb((int) (at.x() * WIDTH), (int) (at.y() * HEIGHT));
    }

    /// The colour just inside the left edge of a lone melee card with `marks`.
    private static int edge(CardMarks marks) {
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), new CardLook(0x203040, false, 1).marks(marks))));
        var point = scene.instances().getFirst().model().transformPoint(new Vec3(-CardMesh.WIDTH / 2 + 0.02f, 0, 0.01f));
        var at = scene.camera().screen(point, WIDTH / (double) HEIGHT);
        return render(scene, 4, FaceProvider.NONE).argb((int) (at.x() * WIDTH), (int) (at.y() * HEIGHT));
    }

    private static int luminance(int argb) {
        return ((argb >>> 16 & 0xFF) * 3 + (argb >>> 8 & 0xFF) * 6 + (argb & 0xFF)) / 10;
    }

    /// How many distinct colours row `y` of `picture` has.
    private static int shades(Image picture, int y) {
        var colours = new HashSet<Integer>();
        for (int x = 0; x < picture.width(); x++) {
            colours.add(picture.argb(x, y));
        }
        return colours.size();
    }

    @Test
    void aMarkedGraveyardWearsTheGreenRimOnItsTopLayer() {
        assumeTrue(gpu != null, "no GPU device");
        // ADR 0163: a graveyard a click opens is marked as a card a click acts on.
        var stack = new PileStack(6, new CardLook(0x6A5A48, false, 3));
        int top = BoardLayout.layers(6) - 1;
        var edge = BoardLayout.pileLayer(Pile.PLAYER_GRAVEYARD, top).matrix()
                .transformPoint(new Vec3(CardMesh.WIDTH / 2 - 0.012f, 0, CardMesh.THICKNESS / 2));
        var at = BoardLayout.camera().screen(edge, WIDTH / (double) HEIGHT);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int[] greens = new int[2];
        for (int marked = 0; marked < 2; marked++) {
            var scene = BoardScene.board();
            scene.piles(Map.of(Pile.PLAYER_GRAVEYARD, stack));
            scene.markedPiles(marked == 1 ? Set.of(Pile.PLAYER_GRAVEYARD) : Set.of());
            var renderer = new BoardRenderer(scene, _ -> {
            }, FaceProvider.NONE, Quality.standard());
            try (var session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface())
                    .session(new Canvas3d(renderer).continuous(true).depth(renderer.canvasDepth()))) {
                session.frame();
                int argb = session.frame().argb(x, y);
                greens[marked] = ((argb >> 8) & 0xFF) - ((argb >> 16) & 0xFF);
            }
        }
        assertTrue(greens[1] > greens[0] + 30, "green over red at the top layer's edge: " + greens[0] + " plain, "
                + greens[1] + " marked");
    }
}
