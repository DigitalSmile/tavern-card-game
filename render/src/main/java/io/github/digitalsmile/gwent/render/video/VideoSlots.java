package io.github.digitalsmile.gwent.render.video;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.SamplerBinding;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.video.VideoImage;
import dev.goldberry.gpu.video.VideoLayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/// The premium cards' pictures on the GPU (ADR 0072): [#MAX] textures at the board stream's size, each
/// with its mip chain, that the card shader samples as a card's art. Goldberry's [VideoLayer] uploads
/// a picture's Y'CbCr planes and converts them into a slot's texture (its matrix, range and chroma
/// siting, as `video-view` shows them), and the slot's mips are filled from it, so a small card does
/// not shimmer. A slot is drawn again only when its picture changes.
///
/// Every slot is bound whether it holds a video or not; [SlotTable] says which video is in which
/// and how far it has faded in. `VideoLayer` draws into a whole texture, not a layer of an array
/// (GB-019), hence a texture per slot.
public final class VideoSlots implements AutoCloseable {

    /// The slots the card shader has: its two other textures and these stay within the 16 a stage
    /// can sample.
    public static final int MAX = 12;
    /// A slot's size: the board stream's (ADR 0016), in the art's aspect.
    public static final int WIDTH = 270;
    public static final int HEIGHT = 388;

    private final List<GpuTexture> textures = new ArrayList<>(MAX);
    private final List<VideoLayer> layers = new ArrayList<>(MAX);
    private final VideoImage[] drawn = new VideoImage[MAX];
    private final GpuSampler sampler;
    private final SlotTable table;
    private int pictures;
    private boolean cleared;

    /// Slots on `device`, `used` of them given to videos (the quality's count, at most [#MAX]).
    public VideoSlots(GpuDevice device, int used) {
        Objects.requireNonNull(device, "device");
        if (used < 0 || used > MAX) {
            throw new IllegalArgumentException(used + " video slots; 0 to " + MAX);
        }
        for (int slot = 0; slot < MAX; slot++) {
            textures.add(device.createTexture(TextureSpec.renderTarget(TextureFormat.B8G8R8A8_UNORM, WIDTH, HEIGHT)
                    .withMipChain()));
            layers.add(new VideoLayer());
        }
        sampler = device.createSampler(SamplerSpec.trilinear());
        table = new SlotTable(used);
    }

    /// How many slots videos can take.
    public int used() {
        return table.size();
    }

    /// Starts a frame at `seconds`: `shown` are the pictures to show now; each with a slot whose
    /// picture changed is converted into it and its mips filled. Outside any pass of `frame`.
    public void update(GpuFrame frame, Map<Long, VideoImage> shown, double seconds) {
        if (!cleared) {
            // Black until a video comes, so no slot is ever read uninitialised.
            for (int slot = 0; slot < MAX; slot++) {
                layers.get(slot).render(frame, textures.get(slot));
                frame.generateMipmaps(textures.get(slot));
            }
            cleared = true;
        }
        table.update(shown.keySet(), seconds);
        pictures = 0;
        for (var entry : shown.entrySet()) {
            int slot = table.slotOf(entry.getKey());
            if (slot == SlotTable.NONE || drawn[slot] == entry.getValue()) {
                continue;
            }
            var layer = layers.get(slot);
            layer.show(entry.getValue());
            layer.render(frame, textures.get(slot));
            frame.generateMipmaps(textures.get(slot));
            drawn[slot] = entry.getValue();
            pictures++;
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

    /// The slot's texture.
    public GpuTexture texture(int slot) {
        return textures.get(slot);
    }

    /// Every slot, in order, as the card shader binds them.
    public List<SamplerBinding> bindings() {
        return textures.stream().map(texture -> new SamplerBinding(texture, sampler)).toList();
    }

    @Override
    public void close() {
        layers.forEach(VideoLayer::close);
        for (var texture : textures) {
            if (!texture.isClosed()) {
                texture.close();
            }
        }
        if (!sampler.isClosed()) {
            sampler.close();
        }
    }
}
