package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.DepthTarget;
import dev.goldberry.gpu.Load;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.offscreen.OffscreenGpu;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.fixture.GpuTest;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.DecalKind;
import io.github.digitalsmile.tavern.render.vfx.DecalMark;
import io.github.digitalsmile.tavern.render.vfx.RibbonPath;
import io.github.digitalsmile.tavern.render.weather.RowVolume;
import io.github.digitalsmile.tavern.render.weather.Weather;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The streaming passes on a real device ([VertexStreamPass]): nothing to upload or draw without
/// elements; a decal, a row's weather and a ribbon uploaded and drawn over a grey target, changing
/// it where they are; a ribbon longer than its first buffer drawn after the buffer grew. Skipped
/// where no GPU device can be made.
@GpuTest
class VertexStreamPassGpuTest {

    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final double ASPECT = WIDTH / (double) HEIGHT;
    private static final TextureFormat COLOUR = TextureFormat.B8G8R8A8_UNORM;
    private static final int GREY = 0x80;
    /// A point on the ribbons, towards their head, where they are wide and bright.
    private static final Vec3 ON_RIBBON = new Vec3(0.5f, 0.1f, 0);
    private final OffscreenGpu gpu;
    private final float[] viewProjection = BoardLayout.camera().viewProjection(ASPECT).rows();

    VertexStreamPassGpuTest(OffscreenGpu gpu) {
        this.gpu = gpu;
    }

    @Test
    void withoutElementsNothingIsUploadedOrDrawn() {
        var shaders = new GpuOwner();
        try (var decals = new DecalPass(gpu.device(), shaders(shaders), COLOUR, BoardRenderer.DEPTH_FORMAT, 1)) {
            decals.prepare(List.of());
            assertFalse(decals.hasUpload());
            var pixels = draw(decals, pass -> decals.draw(pass, viewProjection));
            assertEquals(List.of(GREY, GREY, GREY), bgr(pixels, Vec3.ZERO));
        } finally {
            shaders.close();
        }
    }

    @Test
    void aScorchDarkensTheTargetWhereItLies() {
        var shaders = new GpuOwner();
        try (var decals = new DecalPass(gpu.device(), shaders(shaders), COLOUR, BoardRenderer.DEPTH_FORMAT, 1)) {
            decals.prepare(List.of(new DecalMark(DecalKind.SCORCH, Vec3.ZERO, 1.5f, 0, 1, 1, 0)));
            assertTrue(decals.hasUpload());
            var pixels = draw(decals, pass -> decals.draw(pass, viewProjection));
            var centre = bgr(pixels, Vec3.ZERO);
            assertTrue(centre.get(2) < GREY - 10, "darker: " + centre);
        } finally {
            shaders.close();
        }
    }

    @Test
    void aRowsWeatherIsDrawnOverItsRow() {
        var shaders = new GpuOwner();
        try (var rows = new RowEffectPass(gpu.device(), shaders(shaders), COLOUR, BoardRenderer.DEPTH_FORMAT, 1)) {
            rows.prepare(List.of(new RowVolume(Lane.PLAYER_MELEE, Weather.FOG, 1, 2, 0)));
            assertTrue(rows.hasUpload());
            var pixels = draw(rows, pass -> rows.draw(pass, viewProjection));
            var row = bgr(pixels, new Vec3(0, 0, BoardLayout.MELEE_Z));
            assertNotEquals(List.of(GREY, GREY, GREY), row, "the fog changes the row");
        } finally {
            shaders.close();
        }
    }

    @Test
    void aRibbonLongerThanItsFirstBufferIsDrawnAfterTheBufferGrows() {
        var shaders = new GpuOwner();
        try (var ribbons = new RibbonPass(gpu.device(), shaders(shaders), COLOUR, BoardRenderer.DEPTH_FORMAT, 1)) {
            var eye = BoardLayout.camera().eye();
            ribbons.prepare(List.of(ribbon(3)), eye);
            var shortOne = bgr(draw(ribbons, pass -> ribbons.draw(pass, viewProjection)), ON_RIBBON);
            assertTrue(shortOne.get(2) > GREY + 10, "red: " + shortOne);
            // 99 segments of six vertices: more than the first buffer's 256.
            ribbons.prepare(List.of(ribbon(100)), eye);
            var longOne = bgr(draw(ribbons, pass -> ribbons.draw(pass, viewProjection)), ON_RIBBON);
            assertTrue(longOne.get(2) > GREY + 10, "red: " + longOne);
        } finally {
            shaders.close();
        }
    }

    /// A red ribbon across the table's centre through `points` points, a little over it.
    private static RibbonPath ribbon(int points) {
        var path = new ArrayList<Vec3>();
        for (int i = 0; i < points; i++) {
            path.add(new Vec3(-1 + 2f * i / (points - 1), 0.1f, 0));
        }
        return new RibbonPath(path, new Vec3(3, 0, 0), 0.4f, 1);
    }

    /// Makes (and keeps in `owner`) the shaders a pass asks for.
    private Function<Shaders, Shader> shaders(GpuOwner owner) {
        return which -> owner.own(gpu.device().createShader(which.load()));
    }

    /// `stream`'s upload, then `body` drawn over a grey target with a cleared depth; its BGRA rows.
    private ByteBuffer draw(VertexStreamPass stream, Consumer<RenderPass> body) {
        var device = gpu.device();
        try (var colour = device.createTexture(TextureSpec.renderTarget(COLOUR, WIDTH, HEIGHT));
             var depth = device.createTexture(TextureSpec.depth(BoardRenderer.DEPTH_FORMAT, WIDTH, HEIGHT));
             var frame = device.beginFrame()) {
            if (stream.hasUpload()) {
                frame.copyPass(stream::upload);
            }
            float grey = GREY / 255f;
            frame.renderPass(colour, Load.clear(grey, grey, grey, 1), DepthTarget.clear(depth), body);
            try (var readback = frame.readback(colour)) {
                frame.submit();
                return readback.await();
            }
        }
    }

    /// The B, G, R of the pixel showing `point` on the table.
    private static List<Integer> bgr(ByteBuffer pixels, Vec3 point) {
        var at = BoardLayout.camera().screen(point, ASPECT);
        int x = (int) (at.x() * WIDTH);
        int y = (int) (at.y() * HEIGHT);
        int index = (y * WIDTH + x) * 4;
        return List.of(Byte.toUnsignedInt(pixels.get(index)), Byte.toUnsignedInt(pixels.get(index + 1)),
                Byte.toUnsignedInt(pixels.get(index + 2)));
    }
}
