package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.art.BoardArtProvider;
import io.github.digitalsmile.gwent.render.board.art.BoardKey;
import io.github.digitalsmile.gwent.render.board.art.BoardPicture;
import io.github.digitalsmile.gwent.render.board.art.BoardPictures;
import io.github.digitalsmile.gwent.render.board.art.GroundMapping;
import io.github.digitalsmile.gwent.render.board.art.TableBoards;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.face.FaceProvider;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// A table with art on a real device (ADR 0117): each half in its board's pictures once both are
/// uploaded, the blockout until then. The pictures are made here: a plate of one colour with its
/// lanes painted lighter where board-art.md puts them, and a checked frame material.
@Tag("gpu")
class GroundPassGpuTest {

    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;
    /// A plate at an eighth of the prepared size.
    private static final int PLATE_WIDTH = 344;
    private static final int PLATE_HEIGHT = 192;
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
    void eachHalfIsDrawnInItsBoardsPictures() {
        assumeTrue(gpu != null, "no GPU device");
        var boards = provider(Map.of(BoardKey.NORTHERN_REALMS, pictures(BoardKey.NORTHERN_REALMS, 0xFF8C2A1E),
                BoardKey.NILFGAARD, pictures(BoardKey.NILFGAARD, 0xFF1E3C8C)));
        var scene = scene();
        var renderer = renderer(scene, boards, new TableBoards(BoardKey.NORTHERN_REALMS, BoardKey.NILFGAARD));
        var frames = frames(renderer, 4);
        assertTrue(frames.boards());
        var picture = frames.picture();
        int near = picture(scene, picture, new Vec3(-2.6f, 0, 2.2f));
        int far = picture(scene, picture, new Vec3(-2.6f, 0, -2.2f));
        assertTrue(red(near) > 2 * blue(near), "the near half is the red board: " + Integer.toHexString(near));
        assertTrue(blue(far) > 2 * red(far), "the far half is the blue board: " + Integer.toHexString(far));
        Golden.assertMatches("board-art", picture);
    }

    @Test
    void thePaintedLanesLieUnderTheRows() {
        assumeTrue(gpu != null, "no GPU device");
        var boards = provider(Map.of(BoardKey.MONSTERS, pictures(BoardKey.MONSTERS, 0xFF404040)));
        var scene = BoardScene.board(() -> 0);
        var renderer = renderer(scene, boards, TableBoards.both(BoardKey.MONSTERS));
        var frames = frames(renderer, 3);
        assertTrue(frames.boards());
        var picture = frames.picture();
        float x = -3.2f;
        for (float sign : new float[]{1, -1}) {
            int lane = luminance(picture(scene, picture, new Vec3(x, 0, sign * BoardLayout.MELEE_Z)));
            int gap = luminance(picture(scene, picture, new Vec3(x, 0, sign * (BoardLayout.MELEE_Z + BoardLayout.RANGED_Z) / 2)));
            int ranged = luminance(picture(scene, picture, new Vec3(x, 0, sign * BoardLayout.RANGED_Z)));
            assertTrue(lane > gap + 20 && ranged > gap + 20, "lanes lighter than the gap between: " + lane + ", " + gap
                    + ", " + ranged);
        }
    }

    @Test
    void untilBothHalvesAreUploadedTheBlockoutIsDrawn() {
        assumeTrue(gpu != null, "no GPU device");
        var boards = provider(Map.of(BoardKey.NORTHERN_REALMS, pictures(BoardKey.NORTHERN_REALMS, 0xFF8C2A1E)));
        var scene = scene();
        var renderer = renderer(scene, boards, new TableBoards(BoardKey.NORTHERN_REALMS, BoardKey.SKELLIGE));
        assertFalse(frames(renderer, 3).boards());
        var none = renderer(scene, BoardArtProvider.NONE, new TableBoards(BoardKey.NORTHERN_REALMS, BoardKey.SKELLIGE));
        assertFalse(frames(none, 1).boards());
    }

    private static BoardRenderer renderer(BoardScene scene, BoardArtProvider boards, TableBoards table) {
        var renderer = new BoardRenderer(scene, _ -> {
        }, FaceProvider.NONE, Quality.standard());
        renderer.boards(boards, () -> Optional.of(table));
        return renderer;
    }

    /// The last of `count` frames, and whether it showed the boards (the renderer lets its passes go
    /// when the session ends).
    private record Frames(Image picture, boolean boards) {
    }

    private static Frames frames(BoardRenderer renderer, int count) {
        try (var session = Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface())
                .session(new Canvas3d(renderer).continuous(true).depth(renderer.canvasDepth()))) {
            var picture = session.frame();
            for (int frame = 1; frame < count; frame++) {
                session.advance(Duration.ofMillis(20));
                picture = session.frame();
            }
            return new Frames(picture, renderer.boardsShown());
        }
    }

    /// A few cards on each side, still.
    private static BoardScene scene() {
        var scene = BoardScene.board(() -> 0);
        var cards = new ArrayList<SceneCard>();
        int key = 0;
        for (var lane : List.of(Lane.PLAYER_MELEE, Lane.OPPONENT_RANGED)) {
            for (int i = 0; i < 3; i++) {
                cards.add(new SceneCard(key, Placement.in(lane), new CardLook(0x4060A0 + 0x101000 * i, false, key)));
                key++;
            }
        }
        scene.cards(cards);
        return scene;
    }

    private static BoardArtProvider provider(Map<BoardKey, BoardPictures> pictures) {
        return new BoardArtProvider() {
            @Override
            public Optional<BoardPictures> take(BoardKey key) {
                return Optional.ofNullable(pictures.get(key));
            }

            @Override
            public void prefetch(TableBoards table) {
            }

            @Override
            public boolean has(BoardKey key) {
                return pictures.containsKey(key);
            }
        };
    }

    /// A plate of `argb` with its lanes lighter, flat normals, and a frame checked in two browns.
    private static BoardPictures pictures(BoardKey key, int argb) {
        var plate = ByteBuffer.allocate(PLATE_WIDTH * PLATE_HEIGHT * 4).order(ByteOrder.nativeOrder());
        float scale = PLATE_HEIGHT / (GroundMapping.DEPTH * GroundMapping.PIXELS_PER_UNIT);
        for (int y = 0; y < PLATE_HEIGHT; y++) {
            float py = y / scale;
            boolean lane = py >= 17 && py < 227 || py >= 239 && py < 449;
            int colour = lane ? lighter(argb) : argb;
            for (int x = 0; x < PLATE_WIDTH; x++) {
                put(plate, colour);
            }
        }
        var frame = ByteBuffer.allocate(64 * 64 * 4).order(ByteOrder.nativeOrder());
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                put(frame, (x / 16 + y / 16) % 2 == 0 ? 0xFF6B4A2A : 0xFF3A2614);
            }
        }
        return new BoardPictures(key, new BoardPicture(PLATE_WIDTH, PLATE_HEIGHT, plate.flip()),
                BoardPicture.filled(64, 32, 0xFF8080FF), new BoardPicture(64, 64, frame.flip()),
                BoardPicture.filled(16, 16, 0xFF8080FF), 0.22f);
    }

    private static int lighter(int argb) {
        int r = Math.min(255, (argb >>> 16 & 0xFF) * 2 + 40);
        int g = Math.min(255, (argb >>> 8 & 0xFF) * 2 + 40);
        int b = Math.min(255, (argb & 0xFF) * 2 + 40);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void put(ByteBuffer texels, int argb) {
        texels.put((byte) argb).put((byte) (argb >>> 8)).put((byte) (argb >>> 16)).put((byte) (argb >>> 24));
    }

    private static int picture(BoardScene scene, Image picture, Vec3 world) {
        var at = scene.camera().screen(world, WIDTH / (double) HEIGHT);
        return picture.argb((int) (at.x() * WIDTH), (int) (at.y() * HEIGHT));
    }

    private static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }

    private static int luminance(int argb) {
        return ((argb >>> 16 & 0xFF) * 3 + (argb >>> 8 & 0xFF) * 6 + (argb & 0xFF)) / 10;
    }

    @Test
    void theTestsPlateIsAnEighthOfThePrepared() {
        assertEquals(2752 / 8, PLATE_WIDTH);
        assertEquals(1536 / 8, PLATE_HEIGHT);
    }
}
