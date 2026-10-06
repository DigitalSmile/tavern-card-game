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
import io.github.digitalsmile.gwent.render.vfx.ScreenImpulse;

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
/// 2. With depth of field and the board out of focus behind a panel (ADR 0067), `dof_blur` blurs
///    the scene into two textures of half its size, across then down, twice.
/// 3. `post_final` splits the colours by a chromatic impulse, gives way to the blurred copy as far
///    as the board is out of focus, adds the largest level, dims an unfocused board, bends it through
///    the tone curve, darkens the corners (more in a vignette impulse) and adds grain, into the
///    canvas's colour target.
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
    private final GraphicsPipeline blur;
    private final boolean distortion;
    private final boolean depthOfField;
    private final GpuSampler sampler;
    private final List<GpuTexture> levels = new ArrayList<>();
    private GpuTexture scene;
    private GpuTexture bent;
    /// The depth of field's half-size targets: each pass reads one and writes the other.
    private GpuTexture softA;
    private GpuTexture softB;

    /// @param shaders makes (and keeps) the renderer's shaders
    /// @param output  the canvas's colour format
    /// @param bloom      whether the bloom is drawn
    /// @param distortion whether shockwaves bend the picture
    /// @param depthOfField whether the board blurs behind a panel, or only dims
    PostChain(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat output, boolean bloom,
              boolean distortion, boolean depthOfField, PostParameters parameters) {
        this.device = Objects.requireNonNull(device, "device");
        this.bloom = bloom;
        this.distortion = distortion;
        this.depthOfField = depthOfField;
        this.parameters = Objects.requireNonNull(parameters, "parameters");
        var vertex = shaders.apply(Shaders.POST_VERTEX);
        down = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.BLOOM_DOWN), HDR).build()));
        up = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.BLOOM_UP), HDR)
                .blend(BlendMode.ADDITIVE)
                .build()));
        last = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.POST_FINAL), output).build()));
        distort = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.DISTORT_FRAGMENT), HDR)
                .build()));
        blur = own(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.DOF_BLUR), HDR).build()));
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
        if (depthOfField) {
            int width = Math.max(1, size.width() / 2);
            int height = Math.max(1, size.height() / 2);
            softA = device.createTexture(TextureSpec.renderTarget(HDR, width, height));
            softB = device.createTexture(TextureSpec.renderTarget(HDR, width, height));
        }
        if (bloom) {
            for (var level : BloomChain.levels(size)) {
                levels.add(device.createTexture(TextureSpec.renderTarget(HDR, level.width(), level.height())));
            }
        }
    }

    /// Records the chain from [#scene] into `output`, which is the scene's size, at `seconds` on the
    /// canvas's clock, bent by `waves` ([Distortion#uniforms]; ignored without distortion), with the
    /// board in focus and no impulse.
    void render(GpuFrame frame, GpuTexture output, double seconds, float[] waves) {
        render(frame, output, seconds, waves, 0, ScreenImpulse.NONE);
    }

    /// Records the chain as above, the board `focus` out of focus (0..1) and the picture changed by
    /// `impulse` (ADR 0067).
    void render(GpuFrame frame, GpuTexture output, double seconds, float[] waves, float focus,
                ScreenImpulse impulse) {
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
        var soft = source;
        if (depthOfField && focus > 0) {
            soft = blurred(frame, source);
        }
        var picture = source;
        var glow = bloom ? levels.getFirst() : source;
        var blurred = soft;
        var uniforms = parameters.last(bloom, source.width() / (double) source.height(), seconds, focus, impulse);
        frame.renderPass(output, Load.dontCare(), pass -> {
            pass.bindPipeline(last);
            pass.bindFragmentSamplers(sampler, picture, glow, blurred);
            pass.pushFragmentUniforms(0, uniforms);
            pass.draw(3);
        });
    }

    /// `source` blurred into the half-size targets: across then down, twice; the last one written.
    private GpuTexture blurred(GpuFrame frame, GpuTexture source) {
        var from = source;
        var into = softA;
        for (int pass = 0; pass < 4; pass++) {
            var uniforms = parameters.blur(into.width(), into.height(), pass % 2 == 0 ? 1 : 0, pass % 2, pass / 2);
            var read = from;
            frame.renderPass(into, Load.dontCare(), each -> {
                each.bindPipeline(blur);
                each.bindFragmentSamplers(sampler, read);
                each.pushFragmentUniforms(0, uniforms);
                each.draw(3);
            });
            from = into;
            into = into == softA ? softB : softA;
        }
        return from;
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
        for (var texture : new GpuTexture[]{bent, softA, softB}) {
            if (texture != null) {
                texture.close();
            }
        }
        bent = null;
        softA = null;
        softB = null;
    }

    private <T extends GpuResource> T own(T resource) {
        owned.add(resource);
        return resource;
    }
}
