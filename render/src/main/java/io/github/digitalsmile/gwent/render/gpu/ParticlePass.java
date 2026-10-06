package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.BlendMode;
import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.CompareOp;
import dev.goldberry.gpu.ComputePipeline;
import dev.goldberry.gpu.CullMode;
import dev.goldberry.gpu.DepthTest;
import dev.goldberry.gpu.FrontFace;
import dev.goldberry.gpu.GpuBuffer;
import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuResource;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import io.github.digitalsmile.gwent.render.camera.Camera;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.particle.Emission;
import io.github.digitalsmile.gwent.render.particle.Particle;
import io.github.digitalsmile.gwent.render.particle.ParticleField;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;

/// The GPU particles (ADR 0061; design system 4, "GPU particles: compute pipeline updating particle
/// buffers"): one storage buffer of [ParticleField#capacity] slots, written by the bursts' uploads
/// and by `particle_sim`, read by `particle.vert`.
///
/// Each frame, before the scene's passes, [#simulate] uploads the particles of the bursts due and
/// steps the simulation; in the scene's pass, after the cards, [#draw] draws every slot as a quad
/// facing the camera, blended premultiplied over the HDR scene and tested against its depth. Both
/// are skipped once every particle has died.
final class ParticlePass implements AutoCloseable {

    private ParticleField field;
    private final float share;
    private final List<GpuResource> owned = new ArrayList<>();
    private final ComputePipeline simulation;
    private final GraphicsPipeline pipeline;
    private final GpuBuffer particles;
    private boolean cleared;

    /// @param shaders     makes (and keeps) the renderer's shaders
    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    /// @param capacity    how many particles can be alive at once
    /// @param share       the share of each burst made, 0 to 1
    ParticlePass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
                 int samples, int capacity, float share) {
        this.field = new ParticleField(capacity);
        this.share = share;
        simulation = own(device.createComputePipeline(ComputeShaders.PARTICLE_SIM.load()));
        pipeline = own(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.PARTICLE_VERTEX),
                        shaders.apply(Shaders.PARTICLE_FRAGMENT), colour)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(new DepthTest(depthFormat, CompareOp.LESS_OR_EQUAL, false))
                .blend(BlendMode.PREMULTIPLIED_OVER)
                .samples(samples)
                .build()));
        particles = own(device.createBuffer(EnumSet.of(BufferUsage.COMPUTE_STORAGE_WRITE,
                BufferUsage.GRAPHICS_STORAGE_READ), capacity * Particle.STRIDE));
    }

    /// Lets every particle go: the scene started over (ADR 0071).
    void clear() {
        field = new ParticleField(field.capacity());
        cleared = false;
    }

    /// Uploads the particles of `due`, each as old as it is late, and steps the simulation to `now`
    /// on the scene's clock.
    void simulate(GpuFrame frame, List<Emission> due, double now) {
        double step = field.step(now);
        var born = new ArrayList<Particle>();
        for (var emission : due) {
            // A burst asked for in the past is born as old as it should be (ADR 0071).
            double late = now - emission.at();
            for (var particle : emission.emitter().burst(emission.origin(), emission.seed(), share)) {
                var aged = particle.aged(late);
                if (aged.alive()) {
                    born.add(aged);
                }
            }
        }
        var runs = field.spawn(born);
        if (!cleared || !runs.isEmpty()) {
            frame.copyPass(copy -> {
                if (!cleared) {
                    // Every slot empty: a life of 0.
                    copy.upload(particles, 0, ByteBuffer.allocate(field.capacity() * Particle.STRIDE)
                            .order(ByteOrder.LITTLE_ENDIAN));
                    cleared = true;
                }
                for (var run : runs) {
                    copy.upload(particles, run.first() * Particle.STRIDE, run.data());
                }
            });
        }
        if (!field.alive()) {
            return;
        }
        int groups = Math.ceilDiv(field.capacity(), ComputeShaders.PARTICLE_SIM.threads());
        frame.computePass(particles, pass -> {
            pass.bindPipeline(simulation);
            pass.pushUniforms(0, (float) step, field.capacity(), 0, 0);
            pass.dispatch(groups);
        });
    }

    /// Draws the live particles seen by `camera` through `viewProjection` (rows).
    void draw(RenderPass pass, float[] viewProjection, Camera camera) {
        if (!field.alive()) {
            return;
        }
        var forward = camera.target().minus(camera.eye()).normalized();
        var right = forward.cross(Vec3.UP).normalized();
        var up = right.cross(forward);
        var uniforms = BoardRenderer.concat(viewProjection, right.x(), right.y(), right.z(), 0, up.x(), up.y(), up.z(), 0);
        pass.bindPipeline(pipeline);
        pass.bindVertexStorageBuffers(particles);
        pass.pushVertexUniforms(0, uniforms);
        pass.draw(6, field.capacity(), 0, 0);
    }

    @Override
    public void close() {
        for (var resource : owned.reversed()) {
            if (!resource.isClosed()) {
                resource.close();
            }
        }
        owned.clear();
    }

    private <T extends GpuResource> T own(T resource) {
        owned.add(resource);
        return resource;
    }
}
