package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.board.art.BoardArtProvider;
import io.github.digitalsmile.gwent.render.board.art.BoardKey;
import io.github.digitalsmile.gwent.render.board.art.BoardPicture;
import io.github.digitalsmile.gwent.render.board.art.BoardPictures;
import io.github.digitalsmile.gwent.render.board.art.TableBoards;
import io.github.digitalsmile.gwent.render.board.art.TablePicture;
import io.github.digitalsmile.gwent.render.face.DigitSheet;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.render.face.FaceProvider;
import io.github.digitalsmile.gwent.render.face.NumberSheet;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.sign.Side;
import io.github.digitalsmile.gwent.render.sign.SideSigns;
import io.github.digitalsmile.gwent.render.sign.SignArrangement;
import io.github.digitalsmile.gwent.render.sign.TableSigns;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The board's signs on a real device (ADR 0056), through Goldberry's `OffscreenGpu`: the column, the
/// tiles and the diamonds against a golden picture, the coin's face by whose turn it is, and the
/// counts written from the digit layer. Skipped where no GPU device can be made.
@Tag("gpu")
class SignPassGpuTest {

    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;
    private static final double ASPECT = WIDTH / (double) HEIGHT;
    private static final long DIGITS = 0x4000_0000_0000_0010L;
    private static final TableSigns SIGNS = new TableSigns(new SideSigns(20, 1, 1), new SideSigns(13, 0, 1),
            Optional.of(Side.NEAR), 1,
            Map.of(Lane.OPPONENT_RANGED, 4, Lane.OPPONENT_MELEE, 9, Lane.PLAYER_MELEE, 14, Lane.PLAYER_RANGED, 6),
            Map.of(Pile.PLAYER_DECK, 12, Pile.PLAYER_GRAVEYARD, 5, Pile.OPPONENT_DECK, 10));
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
    void theSignsMatchTheirGoldenPicture() {
        assumeTrue(gpu != null, "no GPU device");
        Golden.assertMatches("signs", render(SIGNS, digits()));
    }

    @Test
    void theCoinShowsTheColourOfTheSideToAct() {
        assumeTrue(gpu != null, "no GPU device");
        var coin = SignArrangement.coinAt();
        var at = BoardLayout.camera().screen(coin.plus(new Vec3(0, 0.03f, 0)), ASPECT);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int near = render(SIGNS, FaceProvider.NONE).argb(x, y);
        assertTrue(blue(near) > red(near), "the near side's blue: " + Integer.toHexString(near));
        var theirs = new TableSigns(SIGNS.near(), SIGNS.far(), Optional.of(Side.FAR), 1, Map.of(), Map.of());
        int far = render(theirs, FaceProvider.NONE).argb(x, y);
        assertTrue(red(far) > blue(far), "the far side's red: " + Integer.toHexString(far));
    }

    @Test
    void withTheTableObjectsTheSignsWearTheirPictures() {
        assumeTrue(gpu != null, "no GPU device");
        var coin = BoardLayout.camera().screen(SignArrangement.coinAt().plus(new Vec3(0, 0.03f, 0)), ASPECT);
        var pictured = render(SIGNS, digits(), pictures());
        int top = pictured.argb((int) (coin.x() * WIDTH), (int) (coin.y() * HEIGHT));
        assertTrue(green(top) > 2 * red(top) && green(top) > 2 * blue(top), "the coin's picture, green: "
                + Integer.toHexString(top));
        var theirs = new TableSigns(SIGNS.near(), SIGNS.far(), Optional.of(Side.FAR), 1, Map.of(), Map.of());
        int bottom = render(theirs, FaceProvider.NONE, pictures()).argb((int) (coin.x() * WIDTH), (int) (coin.y() * HEIGHT));
        assertTrue(red(bottom) > 2 * green(bottom) && blue(bottom) > 2 * green(bottom),
                "turned over, its other face's picture, magenta: " + Integer.toHexString(bottom));
        Golden.assertMatches("signs-pictures", pictured);
    }

    @Test
    void countsAreWrittenFromTheDigitLayer() {
        assumeTrue(gpu != null, "no GPU device");
        // A row tile's middle: the digit's white over the tile's dark ground, which shows without it.
        var tile = BoardLayout.rowTotal(Lane.PLAYER_MELEE).plus(new Vec3(0, 0.05f, 0));
        var at = BoardLayout.camera().screen(tile, ASPECT);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int bare = luminance(render(SIGNS, FaceProvider.NONE).argb(x, y));
        int written = luminance(render(SIGNS, digits()).argb(x, y));
        assertTrue(written > bare + 80, "the count's ink: " + written + " against " + bare);
    }

    /// A digit sheet whose layer is all white, each digit a tenth of it.
    private static FaceProvider digits() {
        var glyphs = new ArrayList<DigitSheet.Glyph>();
        for (int digit = 0; digit <= 9; digit++) {
            glyphs.add(new DigitSheet.Glyph(new NumberSheet.Box(digit / 10f, 0, (digit + 1) / 10f, 0.25f), 0.6f));
        }
        var sheet = new DigitSheet(DIGITS, glyphs);
        return new FaceProvider() {
            @Override
            public Optional<FaceImage> take(long key) {
                return key == DIGITS ? Optional.of(FaceImage.filled(0xFFFFFFFF)) : Optional.empty();
            }

            @Override
            public Optional<DigitSheet> digits() {
                return Optional.of(sheet);
            }
        };
    }

    /// An empty board with `signs`.
    private static Image render(TableSigns signs, FaceProvider faces) {
        return render(signs, faces, BoardArtProvider.NONE);
    }

    /// An empty board with `signs`, the table objects' pictures from `art`.
    private static Image render(TableSigns signs, FaceProvider faces, BoardArtProvider art) {
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of());
        var renderer = new BoardRenderer(scene, _ -> {
        }, faces, Quality.standard());
        renderer.signs(() -> Optional.of(signs));
        renderer.boards(art, Optional::empty);
        return Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).render(new Canvas3d(renderer).depth(renderer.canvasDepth()));
    }

    /// A picture of one colour per table object: the coin's near face green, its far face magenta,
    /// the crowns white with a transparent upper half, the rest by their layer.
    private static BoardArtProvider pictures() {
        var list = new ArrayList<BoardPicture>();
        for (var picture : TablePicture.values()) {
            list.add(switch (picture) {
                case COIN_NEAR -> BoardPicture.filled(TablePicture.SIZE, TablePicture.SIZE, 0xFF20C040);
                case COIN_FAR -> BoardPicture.filled(TablePicture.SIZE, TablePicture.SIZE, 0xFFC020C0);
                case CROWN_LIT, CROWN_UNLIT -> halfClear();
                default -> BoardPicture.filled(TablePicture.SIZE, TablePicture.SIZE,
                        0xFF000000 | 0x404040 + 0x101010 * picture.layer());
            });
        }
        var table = List.copyOf(list);
        return new BoardArtProvider() {
            @Override
            public Optional<BoardPictures> take(BoardKey key) {
                return Optional.empty();
            }

            @Override
            public void prefetch(TableBoards table) {
            }

            @Override
            public boolean has(BoardKey key) {
                return false;
            }

            @Override
            public Optional<List<BoardPicture>> table() {
                return Optional.of(table);
            }
        };
    }

    /// White below, transparent above (premultiplied: nothing at all).
    private static BoardPicture halfClear() {
        var texels = ByteBuffer.allocate(TablePicture.SIZE * TablePicture.SIZE * 4).order(ByteOrder.nativeOrder());
        for (int y = 0; y < TablePicture.SIZE; y++) {
            for (int x = 0; x < TablePicture.SIZE; x++) {
                int value = y < TablePicture.SIZE / 2 ? 0 : -1;
                texels.putInt(value);
            }
        }
        return new BoardPicture(TablePicture.SIZE, TablePicture.SIZE, texels.flip());
    }

    private static int green(int argb) {
        return argb >>> 8 & 0xFF;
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
}
