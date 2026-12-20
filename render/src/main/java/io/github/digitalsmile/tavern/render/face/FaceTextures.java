package io.github.digitalsmile.tavern.render.face;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.TextureUsage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Objects;

/// The face cache on the GPU (ADR 0049): one texture array of [FaceImage]s, every layer with its
/// mip chain, read trilinearly by the card shader. Each frame the renderer names the face keys its
/// cards want; those without a layer are asked of the [FaceProvider], and the ready ones are
/// uploaded, a few per frame so a match's first deal does not stall a frame.
public final class FaceTextures implements AutoCloseable {

    /// Layers in the array: both decks, the leaders and the tokens a match makes, with room to spare.
    public static final int LAYERS = 96;
    /// Faces uploaded in one frame at most.
    public static final int UPLOADS_PER_FRAME = 6;
    /// What a card without a face (or whose face is not ready) has in place of a layer.
    public static final int NONE = -1;

    private final GpuTexture texture;
    private final GpuSampler sampler;
    private final FaceLayers layers;
    private long frame;

    public FaceTextures(GpuDevice device) {
        this(device, LAYERS);
    }

    /// Anisotropic filtering of the far rows' faces, seen at a slant (design system 4, GB-031 fixed,
    /// ADR 0108).
    static final float ANISOTROPY = 8;

    public FaceTextures(GpuDevice device, int count) {
        Objects.requireNonNull(device, "device");
        var spec = TextureSpec.array(TextureFormat.B8G8R8A8_UNORM, FaceImage.WIDTH, FaceImage.HEIGHT, count,
                EnumSet.of(TextureUsage.SAMPLER)).withMipLevels(FaceImage.LEVELS);
        texture = device.createTexture(spec);
        sampler = device.createSampler(SamplerSpec.trilinear().withAnisotropy(ANISOTROPY));
        layers = new FaceLayers(count);
    }

    public GpuTexture texture() {
        return texture;
    }

    public GpuSampler sampler() {
        return sampler;
    }

    /// Starts a frame: the faces of `wanted` (keys, 0 for none) that have no layer are asked of
    /// `provider`, and up to [#UPLOADS_PER_FRAME] ready ones are uploaded in a copy pass of `gpu`.
    public void update(GpuFrame gpu, Collection<Long> wanted, FaceProvider provider) {
        frame++;
        var ready = new ArrayList<Upload>();
        for (long key : new LinkedHashSet<>(wanted)) {
            if (key == 0 || layers.find(key, frame).isPresent() || ready.size() >= UPLOADS_PER_FRAME) {
                continue;
            }
            provider.take(key).ifPresent(image -> layers.admit(key, frame)
                    .ifPresent(layer -> ready.add(new Upload(layer, image))));
        }
        if (ready.isEmpty()) {
            return;
        }
        gpu.copyPass(copy -> {
            for (var upload : ready) {
                for (int level = 0; level < FaceImage.LEVELS; level++) {
                    copy.upload(texture.view(level, upload.layer()), upload.image().levels().get(level));
                }
            }
        });
    }

    /// The layer of `key` in this frame, or [#NONE].
    public int layerOf(long key) {
        return key == 0 ? NONE : layers.find(key, frame).orElse(NONE);
    }

    @Override
    public void close() {
        if (!sampler.isClosed()) {
            sampler.close();
        }
        if (!texture.isClosed()) {
            texture.close();
        }
        layers.clear();
    }

    private record Upload(int layer, FaceImage image) {
    }
}
