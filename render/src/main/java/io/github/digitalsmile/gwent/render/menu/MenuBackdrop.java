package io.github.digitalsmile.gwent.render.menu;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuResource;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.Load;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.SamplerBinding;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.gpu.view.Canvas3dTarget;
import io.github.digitalsmile.gwent.render.board.art.BoardPicture;
import io.github.digitalsmile.gwent.render.gpu.Shaders;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

/// The menus' animated backdrop on the GPU (ADR 0130; the backdrop plan, "a canvas3d
/// backdrop"): the owner's painted rooms in turn ([BackdropCycle]), each moving by its mask in
/// `menu_backdrop.frag` (flames, firelight, embers, motes, haze, a slow zoom), one full-screen pass
/// into the canvas a frame. The pictures come from a [BackdropLoader], one uploaded a frame with its
/// mips; until the first is there the canvas is the menu's dark colour.
///
/// One instance serves the loading screen and the menus: it may be disposed and initialised again as
/// the screens change, and its clock carries on where it was, so the rooms do not start over.
///
/// Under reduced motion (ADR 0131) it is a still: the first room at [#STILL_AT] seconds, shown at
/// once, no rooms in turn, its fire at rest and no embers or motes.
public final class MenuBackdrop implements Canvas3dRenderer {

    /// The moment of the first room a still shows: well inside its hold, before the next fades in.
    static final double STILL_AT = 6;

    /// The pictures' format: read as stored, as the board's are (display-referred, ADR 0118).
    static final TextureFormat TEXELS = TextureFormat.B8G8R8A8_UNORM;
    /// The canvas's own format, and what shows before a picture: the menu's dark wood.
    static final TextureFormat CANVAS = TextureFormat.B8G8R8A8_UNORM;
    static final float[] DARK = {0x12 / 255f, 0x0D / 255f, 0x0A / 255f};

    private final BackdropLoader loader;
    private final boolean motes;
    private final boolean still;
    private final List<GpuResource> owned = new ArrayList<>();
    private final Map<Integer, Uploaded> uploaded = new HashMap<>();
    private GpuDevice device;
    private GraphicsPipeline pipeline;
    private GpuSampler sampler;
    /// The clock carried over from earlier canvases, and this canvas's last time.
    private double carried;
    private double last;
    private OptionalDouble firstShown = OptionalDouble.empty();

    /// One backdrop on the GPU.
    private record Uploaded(GpuTexture picture, GpuTexture mask, float aspect) {

        void close() {
            for (var texture : List.of(picture, mask)) {
                if (!texture.isClosed()) {
                    texture.close();
                }
            }
        }
    }

    /// A moving backdrop.
    ///
    /// @param loader the backdrops, decoded off the UI thread
    /// @param motes  whether motes drift in the firelight (Medium and High)
    public MenuBackdrop(BackdropLoader loader, boolean motes) {
        this(loader, motes, false);
    }

    /// @param loader the backdrops, decoded off the UI thread
    /// @param motes  whether motes drift in the firelight (Medium and High)
    /// @param still  whether it is a still: the desktop asks for less movement
    public MenuBackdrop(BackdropLoader loader, boolean motes, boolean still) {
        this.loader = Objects.requireNonNull(loader, "loader");
        this.motes = motes;
        this.still = still;
    }

    /// Whether it is a still.
    public boolean still() {
        return still;
    }

    @Override
    public void init(GpuDevice device) {
        this.device = device;
        loader.start();
        var vertex = own(device.createShader(Shaders.POST_VERTEX.load()));
        var fragment = own(device.createShader(Shaders.MENU_BACKDROP_FRAGMENT.load()));
        pipeline = own(device.createPipeline(PipelineSpec.builder(vertex, fragment, CANVAS).build()));
        sampler = own(device.createSampler(SamplerSpec.trilinear()));
        last = 0;
    }

    @Override
    public void render(GpuFrame frame, Canvas3dTarget target) {
        last = target.seconds();
        uploadNext(frame);
        double seconds = still ? STILL_AT : carried + last;
        var phase = BackdropCycle.at(seconds, loader.count());
        var current = shown(phase.current());
        if (current == null) {
            frame.renderPass(target.colour(), Load.clear(DARK[0], DARK[1], DARK[2], 1), _ -> {
            });
            return;
        }
        if (firstShown.isEmpty()) {
            firstShown = OptionalDouble.of(seconds);
        }
        var following = uploaded.get(phase.next());
        float blend = following == null ? 0 : phase.blend();
        var next = following == null ? current : following;
        // Out of black once, the first time a room shows; a canvas made again later shows it at once.
        float intro = still ? 1
                : (float) Math.clamp((seconds - firstShown.getAsDouble()) / BackdropCycle.INTRO, 0, 1);
        var uniforms = new float[]{
                (float) target.aspect(), (float) seconds, blend, intro,
                phase.zoom(), phase.nextZoom(), phase.side(), -phase.side(),
                current.aspect(), next.aspect(), motes && !still ? 1 : 0, still ? 1 : 0};
        frame.renderPass(target.colour(), Load.dontCare(), pass -> {
            pass.bindPipeline(pipeline);
            pass.bindFragmentSamplers(List.of(new SamplerBinding(current.picture(), sampler),
                    new SamplerBinding(current.mask(), sampler), new SamplerBinding(next.picture(), sampler),
                    new SamplerBinding(next.mask(), sampler)));
            pass.pushFragmentUniforms(0, uniforms);
            pass.draw(3);
        });
    }

    /// The backdrop to show for `index`: it, when it is on the GPU, else the first one that is.
    private Uploaded shown(int index) {
        var wanted = uploaded.get(index);
        if (wanted != null) {
            return wanted;
        }
        for (int i = 0; i < loader.count(); i++) {
            if (uploaded.containsKey(i)) {
                return uploaded.get(i);
            }
        }
        return null;
    }

    /// Uploads the first decoded backdrop not on the GPU yet, one a frame.
    private void uploadNext(GpuFrame frame) {
        for (int i = 0; i < loader.count(); i++) {
            if (uploaded.containsKey(i)) {
                continue;
            }
            var pictures = loader.take(i);
            if (pictures.isEmpty()) {
                continue;
            }
            var picture = texture(pictures.get().picture());
            var mask = texture(pictures.get().mask());
            frame.copyPass(copy -> {
                copy.upload(picture.level(0), pictures.get().picture().texels());
                copy.upload(mask.level(0), pictures.get().mask().texels());
            });
            frame.generateMipmaps(picture);
            frame.generateMipmaps(mask);
            uploaded.put(i, new Uploaded(picture, mask,
                    pictures.get().picture().width() / (float) pictures.get().picture().height()));
            return;
        }
    }

    private GpuTexture texture(BoardPicture picture) {
        return device.createTexture(TextureSpec.renderTarget(TEXELS, picture.width(), picture.height()).withMipChain());
    }

    /// How many backdrops are on the GPU.
    int resident() {
        return uploaded.size();
    }

    @Override
    public void dispose() {
        carried += last;
        last = 0;
        uploaded.values().forEach(Uploaded::close);
        uploaded.clear();
        for (var resource : owned.reversed()) {
            if (!resource.isClosed()) {
                resource.close();
            }
        }
        owned.clear();
        pipeline = null;
        sampler = null;
        device = null;
    }

    private <T extends GpuResource> T own(T resource) {
        owned.add(resource);
        return resource;
    }
}
