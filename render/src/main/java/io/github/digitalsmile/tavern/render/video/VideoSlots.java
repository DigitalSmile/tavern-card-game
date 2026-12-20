package io.github.digitalsmile.tavern.render.video;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.Load;
import dev.goldberry.gpu.SamplerBinding;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.TextureUsage;
import dev.goldberry.media.gpu.PictureRenderer;
import dev.goldberry.media.picture.Picture;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/// The premium cards' pictures on the GPU (ADR 0072, ADR 0108): one texture array at the board
/// stream's size, a layer per slot, with its mip chain, that the card shader indexes by a card's
/// slot. Goldberry's [PictureRenderer] uploads a picture's Y'CbCr planes and converts them into the
/// slot's layer (its matrix, range and chroma siting, as `video-view` shows them), and the mips are
/// filled from it, so a small card does not shimmer. A slot is drawn again only when its picture
/// changes.
///
/// The array has as many layers as videos the quality shows; [SlotTable] says which video is in
/// which and how far it has faded in. The shader binds the one array beside its two other
/// textures, whatever the count (GB-019 fixed).
public final class VideoSlots implements AutoCloseable {

    /// The most slots a quality tier asks for (ADR 0072: 2, 8 or 12 by tier).
    public static final int MAX = 12;
    /// A slot's size: the board stream's (ADR 0016), in the art's aspect.
    public static final int WIDTH = 270;
    public static final int HEIGHT = 388;
    /// Anisotropic filtering of the videos seen at a slant (design system 4, GB-031 fixed).
    static final float ANISOTROPY = 8;

    private final GpuTexture texture;
    private final List<PictureRenderer> renderers;
    private final Picture[] drawn;
    private final GpuSampler sampler;
    private final SlotTable table;
    private int pictures;
    private boolean cleared;

    /// Slots on `device`, `used` of them given to videos (the quality's count, at most [#MAX]); the
    /// array has a layer for each, at least one.
    public VideoSlots(GpuDevice device, int used) {
        Objects.requireNonNull(device, "device");
        if (used < 0 || used > MAX) {
            throw new IllegalArgumentException(used + " video slots; 0 to " + MAX);
        }
        int layers = Math.max(1, used);
        texture = device.createTexture(TextureSpec.array(TextureFormat.B8G8R8A8_UNORM, WIDTH, HEIGHT, layers,
                EnumSet.of(TextureUsage.COLOR_TARGET, TextureUsage.SAMPLER)).withMipChain());
        var made = new ArrayList<PictureRenderer>(layers);
        for (int slot = 0; slot < layers; slot++) {
            made.add(new PictureRenderer());
        }
        renderers = List.copyOf(made);
        drawn = new Picture[layers];
        sampler = device.createSampler(SamplerSpec.trilinear().withAnisotropy(ANISOTROPY));
        table = new SlotTable(used);
    }

    /// How many slots videos can take.
    public int used() {
        return table.size();
    }

    /// The array's layers: one per slot, at least one.
    public int layers() {
        return drawn.length;
    }

    /// Starts a frame at `seconds`: `shown` are the pictures to show now; each with a slot whose
    /// picture changed is converted into it and the mips filled. Outside any pass of `frame`.
    public void update(GpuFrame frame, Map<Long, Picture> shown, double seconds) {
        if (!cleared) {
            // Black until a video comes, so no slot is ever read uninitialised.
            for (int slot = 0; slot < layers(); slot++) {
                frame.renderPass(texture.layer(slot), Load.clear(0, 0, 0, 1), _ -> {
                });
            }
            frame.generateMipmaps(texture);
            cleared = true;
        }
        table.update(shown.keySet(), seconds);
        pictures = 0;
        for (var entry : shown.entrySet()) {
            int slot = table.slotOf(entry.getKey());
            if (slot == SlotTable.NONE || drawn[slot] == entry.getValue()) {
                continue;
            }
            renderers.get(slot).render(frame, entry.getValue(), texture.layer(slot));
            drawn[slot] = entry.getValue();
            pictures++;
        }
        if (pictures > 0) {
            frame.generateMipmaps(texture);
        }
    }

    /// The slot of `key`'s video, or [SlotTable#NONE].
    public int slotOf(long key) {
        return table.slotOf(key);
    }

    /// How much of `key`'s video shows over its still now, 0..1.
    public float amount(long key, double seconds) {
        return table.amount(key, seconds);
    }

    /// How many pictures the last [#update] converted.
    public int pictures() {
        return pictures;
    }

    /// The array: a slot is its layer.
    public GpuTexture texture() {
        return texture;
    }

    /// The array with its sampler, as the card shader binds it.
    public SamplerBinding binding() {
        return new SamplerBinding(texture, sampler);
    }

    @Override
    public void close() {
        renderers.forEach(PictureRenderer::close);
        if (!texture.isClosed()) {
            texture.close();
        }
        if (!sampler.isClosed()) {
            sampler.close();
        }
    }
}
