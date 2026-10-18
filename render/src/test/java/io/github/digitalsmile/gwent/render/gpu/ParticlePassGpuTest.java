package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import io.github.digitalsmile.gwent.render.face.FaceProvider;
import io.github.digitalsmile.gwent.render.fixture.GpuTest;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.particle.Emitter;
import io.github.digitalsmile.gwent.render.particle.EmitterShape;
import io.github.digitalsmile.gwent.render.particle.Range;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.quality.Tier;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.render.fixture.Pixels.luminance;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The GPU particles (ADR 0061) on a real device: a burst asked of the scene is uploaded, simulated
/// by the compute pass and drawn over the board, adding light or covering it by its opacity.
/// Skipped where no GPU device can be made.
@GpuTest
class ParticlePassGpuTest {

    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;
    private final OffscreenGpu gpu;

    ParticlePassGpuTest(OffscreenGpu gpu) {
        this.gpu = gpu;
    }

    /// A still cloud over the board's centre: big, slow particles that live a long time.
    private static Emitter cloud(Vec3 colour, float opacity) {
        return new Emitter(EmitterShape.DISC, 0.6f, 0.6f, 300, Range.of(5), Range.of(0), Range.of(0), 0, 0, 0,
                Range.of(0.25f), 1, colour, opacity);
    }

    @Test
    void anAdditiveBurstBrightensTheBoardWhereItIs() {
        int bare = luminance(centre(render(List.of(), Quality.standard())));
        int lit = luminance(centre(render(List.of(cloud(new Vec3(1.5f, 1.2f, 0.6f), 0)), Quality.standard())));
        assertTrue(lit > bare + 60, "lit by the burst: " + lit + " against " + bare);
    }

    @Test
    void anOpaqueBurstCoversTheBoard() {
        int bare = luminance(centre(render(List.of(), Quality.standard())));
        int covered = luminance(centre(render(List.of(cloud(new Vec3(0, 0, 0), 1)), Quality.standard())));
        assertTrue(covered < bare / 2, "black dust over it: " + covered + " against " + bare);
    }

    @Test
    void lowQualityDrawsTheParticlesToo() {
        int bare = luminance(centre(render(List.of(), Quality.of(Tier.LOW))));
        int lit = luminance(centre(render(List.of(cloud(new Vec3(1.5f, 1.2f, 0.6f), 0)), Quality.of(Tier.LOW))));
        assertTrue(lit > bare + 40, "a quarter of the burst, still there: " + lit + " against " + bare);
    }

    private Image render(List<Emitter> bursts, Quality quality) {
        var scene = BoardScene.board(() -> 0);
        scene.cards(List.of());
        bursts.forEach(emitter -> scene.emit(emitter, new Vec3(0, 0.05f, 0), 0));
        var renderer = new BoardRenderer(scene, _ -> {
        }, FaceProvider.NONE, quality);
        return Offscreen.of(WIDTH, HEIGHT).gpu(gpu.surface()).render(new Canvas3d(renderer));
    }

    private static int centre(Image picture) {
        var scene = BoardScene.board(() -> 0);
        var at = scene.camera().screen(new Vec3(0, 0.05f, 0), WIDTH / (double) HEIGHT);
        return picture.argb((int) (at.x() * WIDTH), (int) (at.y() * HEIGHT));
    }
}
