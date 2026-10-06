package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.CullMode;
import dev.goldberry.gpu.DepthTarget;
import dev.goldberry.gpu.DepthTest;
import dev.goldberry.gpu.FrontFace;
import dev.goldberry.gpu.GpuBuffer;
import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuResource;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.Load;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.TextureUsage;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.gpu.view.Canvas3dTarget;
import dev.goldberry.render.model.PhysicalSize;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.card.CardInstance;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.face.FaceProvider;
import io.github.digitalsmile.gwent.render.face.FaceTextures;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.scene.BoardScene;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/// Draws a [BoardScene] into a Goldberry `canvas3d` (Spike A, ADR 0038): the play surface, then every
/// card in one instanced draw of [CardMesh], the per-card data uploaded each frame. The cards' composed
/// faces come from a [FaceProvider] into the [FaceTextures] array (ADR 0049), which the card shader
/// samples by each instance's layers.
///
/// Goldberry calls it on the UI thread with the window's device: [#init] once, [#resize] for each
/// size, [#render] for every frame the canvas is drawn, [#dispose] when it leaves the tree.
///
/// With more than one sample (ADR 0051, [#SAMPLES] by default) it draws into multisampled colour and
/// depth targets of its own, made at each size, and resolves them into the canvas's colour target:
/// the cards' edges are smoothed. With one sample it draws straight into the canvas, which then
/// needs a [#DEPTH] depth target; [#canvasDepth] says which the canvas should ask for.
public final class BoardRenderer implements Canvas3dRenderer {

    /// The depth target the canvas gives this renderer: 32-bit, since a card rests a few thousandths
    /// of a unit over the surface eleven units from the eye.
    public static final Canvas3d.Depth DEPTH = Canvas3d.Depth.D32;
    /// Samples per pixel by default: 4× MSAA, which every desktop GPU of the three drivers has for
    /// these formats.
    public static final int SAMPLES = 4;

    /// What the canvas's colour target is: Goldberry composites in BGRA.
    static final TextureFormat COLOUR = TextureFormat.B8G8R8A8_UNORM;

    static final Vec3 TO_LIGHT = Vec3.of(-0.35, 0.85, 0.40).normalized();
    private static final float[] BACKGROUND = {0.055f, 0.045f, 0.035f};
    private static final int MINIMUM_INSTANCES = 64;

    private final BoardScene scene;
    private final Consumer<RenderSample> listener;
    private final FaceProvider faceProvider;
    private final int samples;
    private final List<GpuResource> resources = new ArrayList<>();

    private GpuDevice device;
    private GraphicsPipeline boardPipeline;
    private GraphicsPipeline cardPipeline;
    private GpuBuffer mesh;
    private GpuBuffer instanceBuffer;
    private FaceTextures faces;
    private GpuTexture multisampledColour;
    private GpuTexture multisampledDepth;
    private int instanceCapacity;
    private boolean meshUploaded;
    private long frames;

    /// A renderer without composed faces (every card procedural), at [#SAMPLES] samples.
    ///
    /// @param listener told about every frame drawn, on the UI thread
    public BoardRenderer(BoardScene scene, Consumer<RenderSample> listener) {
        this(scene, listener, FaceProvider.NONE, SAMPLES);
    }

    /// @param listener told about every frame drawn, on the UI thread
    /// @param faces    the composed faces the cards' looks name
    /// @param samples  samples per pixel: 1 (no MSAA), 2, 4 or 8
    public BoardRenderer(BoardScene scene, Consumer<RenderSample> listener, FaceProvider faces, int samples) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.listener = Objects.requireNonNull(listener, "listener");
        this.faceProvider = Objects.requireNonNull(faces, "faces");
        if (samples != 1 && samples != 2 && samples != 4 && samples != 8) {
            throw new IllegalArgumentException(samples + " samples; 1, 2, 4 or 8");
        }
        this.samples = samples;
    }

    public int samples() {
        return samples;
    }

    /// The depth target the canvas should have: none when this renderer brings its own multisampled
    /// one, else [#DEPTH].
    public Canvas3d.Depth canvasDepth() {
        return samples > 1 ? Canvas3d.Depth.NONE : DEPTH;
    }

    @Override
    public void init(GpuDevice device) {
        this.device = device;
        var cardVertex = keep(device.createShader(Shaders.CARD_VERTEX.load()));
        var cardFragment = keep(device.createShader(Shaders.CARD_FRAGMENT.load()));
        var boardVertex = keep(device.createShader(Shaders.BOARD_VERTEX.load()));
        var boardFragment = keep(device.createShader(Shaders.BOARD_FRAGMENT.load()));
        var depth = DepthTest.less(TextureFormat.D32_FLOAT);
        boardPipeline = keep(device.createPipeline(PipelineSpec.builder(boardVertex, boardFragment, COLOUR)
                .depthTest(depth)
                .samples(samples)
                .build()));
        cardPipeline = keep(device.createPipeline(PipelineSpec.builder(cardVertex, cardFragment, COLOUR)
                .vertexBuffer(VertexBufferLayout.perVertex(0, CardMesh.STRIDE,
                        VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                        VertexAttribute.of(1, VertexFormat.FLOAT3, 12),
                        VertexAttribute.of(2, VertexFormat.FLOAT3, 24)))
                .vertexBuffer(VertexBufferLayout.perInstance(1, CardInstance.STRIDE,
                        VertexAttribute.of(3, VertexFormat.FLOAT4, 0),
                        VertexAttribute.of(4, VertexFormat.FLOAT4, 16),
                        VertexAttribute.of(5, VertexFormat.FLOAT4, 32),
                        VertexAttribute.of(6, VertexFormat.FLOAT4, 48),
                        VertexAttribute.of(7, VertexFormat.FLOAT4, 64),
                        VertexAttribute.of(8, VertexFormat.FLOAT4, 80)))
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(depth)
                .samples(samples)
                .build()));
        mesh = keep(device.createBuffer(BufferUsage.VERTEX, CardMesh.VERTICES * CardMesh.STRIDE));
        faces = new FaceTextures(device);
        meshUploaded = false;
        instanceCapacity = 0;
        instanceBuffer = null;
    }

    @Override
    public void resize(PhysicalSize size) {
        if (samples == 1 || device == null) {
            return;
        }
        closeTargets();
        multisampledColour = device.createTexture(new TextureSpec(COLOUR, size.width(), size.height(),
                EnumSet.of(TextureUsage.COLOR_TARGET)).withSamples(samples));
        multisampledDepth = device.createTexture(TextureSpec.depth(TextureFormat.D32_FLOAT, size.width(), size.height())
                .withSamples(samples));
    }

    @Override
    public void render(GpuFrame frame, Canvas3dTarget target) {
        var start = System.nanoTime();
        var aspect = target.aspect();
        var viewProjection = scene.camera().viewProjection(aspect).rows();
        var instances = scene.instances();
        var wanted = new ArrayList<Long>(instances.size() * 2);
        for (var instance : instances) {
            wanted.add(instance.look().face());
            wanted.add(instance.look().back());
        }
        faces.update(frame, wanted, faceProvider);
        var data = CardInstance.pack(instances, faces::layerOf);
        var buffer = instancesFor(instances.size());
        if (!meshUploaded || data.hasRemaining()) {
            frame.copyPass(copy -> {
                if (!meshUploaded) {
                    copy.upload(mesh, 0, CardMesh.vertices());
                }
                if (data.hasRemaining()) {
                    copy.upload(buffer, 0, data);
                }
            });
            meshUploaded = true;
        }
        var eye = scene.camera().eye();
        var seconds = (float) target.seconds();
        if (samples > 1 && (multisampledColour == null || multisampledColour.width() != target.colour().width()
                || multisampledColour.height() != target.colour().height())) {
            resize(target.size());
        }
        var clear = Load.clear(BACKGROUND[0], BACKGROUND[1], BACKGROUND[2], 1);
        Consumer<RenderPass> draw = pass -> {
            pass.bindPipeline(boardPipeline);
            pass.pushVertexUniforms(0, concat(viewProjection,
                    BoardLayout.HALF_WIDTH, BoardLayout.HALF_DEPTH, 0, 0));
            pass.pushFragmentUniforms(0,
                    TO_LIGHT.x(), TO_LIGHT.y(), TO_LIGHT.z(), 0,
                    BoardLayout.MELEE_Z, BoardLayout.RANGED_Z, BoardLayout.ROW_HALF_DEPTH, BoardLayout.ROW_HALF_WIDTH,
                    BoardLayout.HALF_WIDTH, BoardLayout.HALF_DEPTH, 0, 0);
            pass.draw(6);
            if (!instances.isEmpty()) {
                pass.bindPipeline(cardPipeline);
                pass.bindVertexBuffer(0, mesh);
                pass.bindVertexBuffer(1, buffer);
                pass.bindFragmentSamplers(faces.sampler(), faces.texture());
                pass.pushVertexUniforms(0, viewProjection);
                pass.pushFragmentUniforms(0,
                        TO_LIGHT.x(), TO_LIGHT.y(), TO_LIGHT.z(), 0,
                        eye.x(), eye.y(), eye.z(), seconds);
                pass.draw(CardMesh.VERTICES, instances.size(), 0, 0);
            }
        };
        if (samples > 1) {
            frame.renderPass(multisampledColour, clear, target.colour().level(0), DepthTarget.clear(multisampledDepth),
                    draw);
        } else {
            frame.renderPass(target.colour(), clear, target.clearDepth(), draw);
        }
        frames++;
        listener.accept(new RenderSample(frames, instances.size(), System.nanoTime() - start, target.size(),
                device.driver()));
    }

    @Override
    public void dispose() {
        closeTargets();
        if (faces != null) {
            faces.close();
            faces = null;
        }
        for (var resource : resources.reversed()) {
            if (!resource.isClosed()) {
                resource.close();
            }
        }
        resources.clear();
        instanceBuffer = null;
        instanceCapacity = 0;
        meshUploaded = false;
        device = null;
    }

    private void closeTargets() {
        for (var texture : new GpuTexture[]{multisampledColour, multisampledDepth}) {
            if (texture != null && !texture.isClosed()) {
                texture.close();
            }
        }
        multisampledColour = null;
        multisampledDepth = null;
    }

    /// The instance buffer, grown to hold `count` cards: doubled, so a growing board reallocates
    /// rarely.
    private GpuBuffer instancesFor(int count) {
        if (count > instanceCapacity || instanceBuffer == null) {
            if (instanceBuffer != null) {
                resources.remove(instanceBuffer);
                instanceBuffer.close();
            }
            instanceCapacity = Math.max(MINIMUM_INSTANCES, Integer.highestOneBit(Math.max(1, count - 1)) << 1);
            instanceBuffer = keep(device.createBuffer(BufferUsage.VERTEX, instanceCapacity * CardInstance.STRIDE));
        }
        return instanceBuffer;
    }

    private <T extends GpuResource> T keep(T resource) {
        resources.add(resource);
        return resource;
    }

    static float[] concat(float[] head, float... tail) {
        var out = new float[head.length + tail.length];
        System.arraycopy(head, 0, out, 0, head.length);
        System.arraycopy(tail, 0, out, head.length, tail.length);
        return out;
    }
}
