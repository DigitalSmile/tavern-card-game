package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.BlendMode;
import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuResource;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.Load;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.render.model.PhysicalSize;
import io.github.digitalsmile.gwent.render.post.BloomChain;
import io.github.digitalsmile.gwent.render.post.Distortion;
import io.github.digitalsmile.gwent.render.post.PostParameters;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/// The post chain (ADR 0060; design system 4): the scene is drawn into [#scene], an HDR texture of
/// [#HDR], and this brings it into the canvas.
///
/// 0. With distortion and a shockwave out (ADR 0064), `distort` reads the scene bent around the
///    waves' rings into a second HDR texture, which the rest reads instead.
/// 1. With bloom, `bloom_down` halves the scene five times ([BloomChain]), the first time keeping
///    only what is brighter than the threshold; `bloom_up` then adds each level, spread by a tent
///    filter, onto the one above it.
/// 2. `post_final` adds the largest level to the scene, bends it through the tone curve, darkens
///    the corners and adds grain, into the canvas's colour target.
///
/// Made on the renderer's device; [#resize] makes the targets for a size, and [#close] lets them
/// and the pipelines go.
final class PostChain implements AutoCloseable {

    /// The scene's colour format: half floats, which keep what is brighter than 1.
    static final TextureFormat HDR = TextureFormat.R16G16B16A16_FLOAT;

    private final GpuDevice device;
    private final boolean bloom;
    private final PostParameters parameters;
    private final List<GpuResource> owned = new ArrayList<>();
    private final GraphicsPipeline down;
    private final GraphicsPipeline up;
    private final GraphicsPipeline last;
    private final GraphicsPipeline distort;
    private final boolean distortion;
    private final GpuSampler sampler;
    private final List<GpuTexture> levels = new ArrayList<>();
    private GpuTexture scene;
    private GpuTexture bent;

    /// @param shaders makes (and keeps) the renderer's shaders
    /// @param output  the canvas's colour format
    /// @param bloom      whether the bloom is drawn
    /// @param distortion whether shockwaves bend the picture
    PostChain(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat output, boolean bloom,
              boolean distortion, PostParameters parameters) {
        this.device = Objects.requireNonNull(device, "device");
        this.bloom = bloom;
        this.distortion = distortion;
        this.parameters = Objects.requireNonNull(parameters, "parameters");
        var vertex = shaders.apply(Shaders.POST_VERTEX);
        down = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.BLOOM_DOWN), HDR).build()));
        up = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.BLOOM_UP), HDR)
                .blend(BlendMode.ADDITIVE)
                .build()));
        last = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.POST_FINAL), output).build()));
        distort = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.DISTORT_FRAGMENT), HDR)
                .build()));
        sampler = own(device.createSampler(SamplerSpec.linear()));
    }

    /// The HDR texture the scene is drawn (or resolved) into, at the last [#resize]'s size.
    ///
    /// @throws IllegalStateException before the first [#resize]
    GpuTexture scene() {
        if (scene == null) {
            throw new IllegalStateException("no size yet");
        }
        return scene;
    }

    /// Whether the targets are for `size`.
    boolean fits(PhysicalSize size) {
        return scene != null && scene.width() == size.width() && scene.height() == size.height();
    }

    /// Makes the scene's texture and the bloom's levels for `size`, letting the old ones go.
    void resize(PhysicalSize size) {
        closeTargets();
        scene = device.createTexture(TextureSpec.renderTarget(HDR, size.width(), size.height()));
        if (distortion) {
            bent = device.createTexture(TextureSpec.renderTarget(HDR, size.width(), size.height()));
        }
        if (bloom) {
            for (var level : BloomChain.levels(size)) {
                levels.add(device.createTexture(TextureSpec.renderTarget(HDR, level.width(), level.height())));
            }
        }
    }

    /// Records the chain from [#scene] into `output`, which is the scene's size, at `seconds` on the
    /// canvas's clock, bent by `waves` ([Distortion#uniforms]; ignored without distortion).
    void render(GpuFrame frame, GpuTexture output, double seconds, float[] waves) {
        var source = scene();
        if (distortion && waves.length == Distortion.FLOATS && waves[1] > 0) {
            var flat = source;
            frame.renderPass(bent, Load.dontCare(), pass -> {
                pass.bindPipeline(distort);
                pass.bindFragmentSamplers(sampler, flat);
                pass.pushFragmentUniforms(0, waves);
                pass.draw(3);
            });
            source = bent;
        }
        if (bloom) {
            for (int level = 0; level < levels.size(); level++) {
                var from = level == 0 ? source : levels.get(level - 1);
                var uniforms = parameters.down(from.width(), from.height(), level == 0);
                frame.renderPass(levels.get(level), Load.dontCare(), pass -> {
                    pass.bindPipeline(down);
                    pass.bindFragmentSamplers(sampler, from);
                    pass.pushFragmentUniforms(0, uniforms);
                    pass.draw(3);
                });
            }
            for (int level = levels.size() - 1; level > 0; level--) {
                var from = levels.get(level);
                var uniforms = parameters.up(from.width(), from.height());
                frame.renderPass(levels.get(level - 1), Load.keep(), pass -> {
                    pass.bindPipeline(up);
                    pass.bindFragmentSamplers(sampler, from);
                    pass.pushFragmentUniforms(0, uniforms);
                    pass.draw(3);
                });
            }
        }
        var picture = source;
        var glow = bloom ? levels.getFirst() : source;
        var uniforms = parameters.last(bloom, source.width() / (double) source.height(), seconds);
        frame.renderPass(output, Load.dontCare(), pass -> {
            pass.bindPipeline(last);
            pass.bindFragmentSamplers(sampler, picture, glow);
            pass.pushFragmentUniforms(0, uniforms);
            pass.draw(3);
        });
    }

    @Override
    public void close() {
        closeTargets();
        for (var resource : owned.reversed()) {
            if (!resource.isClosed()) {
                resource.close();
            }
        }
        owned.clear();
    }

    private void closeTargets() {
        for (var level : levels) {
            level.close();
        }
        levels.clear();
        if (scene != null) {
            scene.close();
            scene = null;
        }
        if (bent != null) {
            bent.close();
            bent = null;
        }
    }

    private <T extends GpuResource> T own(T resource) {
        owned.add(resource);
        return resource;
    }
}
