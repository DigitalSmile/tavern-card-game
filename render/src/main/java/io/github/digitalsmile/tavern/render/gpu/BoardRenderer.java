package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.CompareOp;
import dev.goldberry.gpu.CullMode;
import dev.goldberry.gpu.DepthTarget;
import dev.goldberry.gpu.DepthTest;
import dev.goldberry.gpu.FrontFace;
import dev.goldberry.gpu.GpuBuffer;
import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.Load;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.SamplerBinding;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.TextureUsage;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.gpu.view.Canvas3dTarget;
import dev.goldberry.render.model.PhysicalSize;
import io.github.digitalsmile.tavern.render.board.BlockoutMesh;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.board.art.TableBoards;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.face.DigitSheet;
import io.github.digitalsmile.tavern.render.face.FaceProvider;
import io.github.digitalsmile.tavern.render.face.FaceTextures;
import io.github.digitalsmile.tavern.render.face.NumberSheet;
import io.github.digitalsmile.tavern.render.light.LightRig;
import io.github.digitalsmile.tavern.render.light.ShadowFrustum;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.post.Distortion;
import io.github.digitalsmile.tavern.render.post.PostParameters;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.scene.VfxFrame;
import io.github.digitalsmile.tavern.render.sign.SignArrangement;
import io.github.digitalsmile.tavern.render.sign.SignPalette;
import io.github.digitalsmile.tavern.render.sign.TableSigns;
import io.github.digitalsmile.tavern.render.vfx.PointLight;
import io.github.digitalsmile.tavern.render.vfx.PointLights;
import io.github.digitalsmile.tavern.render.video.SlotTable;
import io.github.digitalsmile.tavern.render.video.VideoProvider;
import io.github.digitalsmile.tavern.render.video.VideoSlots;
import io.github.digitalsmile.tavern.render.video.VideoWishes;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// Draws a [BoardScene] into a Goldberry `canvas3d` (ADR 0038): the board, then every card in one
/// instanced draw of [CardMesh], the per-card data uploaded each frame. The cards' composed faces
/// come from a [FaceProvider] into the
/// [FaceTextures] array (ADR 0049), which the card shader samples by each instance's layers.
///
/// Everything is lit by a [LightRig] (ADR 0052): the key light, the hemisphere fill and the rim. A
/// depth-only pass first draws the frame and the cards into a square shadow map seen along
/// the key light ([ShadowFrustum]); the play surface and the frame read it with a comparison sampler
/// and 3 × 3 PCF. The cards cast them and receive them too (ADR 0062): the
/// card shader reads the face array and the shadow map each with its own sampler. The cards' live power
/// and armor are drawn from the provider's [NumberSheet], a layer of the same array (ADR 0053).
///
/// Goldberry calls it on the UI thread with the window's device: [#init] once, [#resize] for each
/// size, [#render] for every frame the canvas is drawn, [#dispose] when it leaves the tree.
///
/// What it draws with is its [Quality] (ADR 0060): the samples per pixel (as many as the device has
/// up to the quality's, ADR 0062), the shadow map's size,
/// the bloom, the particle budget, the point lights and the distortion. The scene's bursts are
/// simulated and drawn by the [ParticlePass] (ADR 0061), after the cards; its effects' marks on the
/// table by the [DecalPass] after the board, their ribbons by the [RibbonPass] last, their point
/// lights through the rig, and their shockwaves by the [PostChain] (ADR 0064). The scene is drawn in
/// HDR into the [PostChain]'s scene texture, which brings it into the canvas's colour target through
/// the bloom and the tone curve; behind a panel it blurs and dims there, and the effects' screen
/// impulses deepen its vignette and split its colours (ADR 0067). The rows' weather (ADR 0069) changes
/// the board's ground, lays frost on cards, lights the rows, and is drawn as volumes by the
/// [RowEffectPass] after the cards. Premium cards (ADR 0072) play their videos from a [VideoProvider]
/// into the [VideoSlots], at most the quality's count at once, under the overlay their look names.
/// The board is the blockout, a plain play surface and [BlockoutMesh]'s frame, until a table with art
/// (ADR 0117) has both halves' boards uploaded; then the [GroundPass] draws each half's ground plate
/// and rail in its board's pictures.
/// With more than one sample (ADR
/// 0051, 4 on Medium) it draws into multisampled colour and depth targets of its own, made at each
/// size, and resolves them into the scene texture: the cards' edges are smoothed. With one it draws
/// into the scene texture with a depth target of its own. Either way the canvas needs no depth
/// ([#canvasDepth]).
public final class BoardRenderer implements Canvas3dRenderer {

    /// The shadow comparison's depth bias, in the shadow map's depth (0..1 across the frustum).
    static final float SHADOW_BIAS = 0.0015f;
    /// How dark full shadow is: the key light's share that does not reach.
    static final float SHADOW_STRENGTH = 0.8f;

    /// What the canvas's colour target is: Goldberry composites in BGRA.
    static final TextureFormat CANVAS = TextureFormat.B8G8R8A8_UNORM;
    /// What the scene is drawn in: HDR, for the post chain.
    static final TextureFormat COLOUR = PostChain.HDR;
    /// 32-bit, since a card rests a few thousandths of a unit over the surface eleven units from the
    /// eye.
    static final TextureFormat DEPTH_FORMAT = TextureFormat.D32_FLOAT;
    private static final float[] BACKGROUND = {0.035f, 0.03f, 0.025f};
    private static final int MINIMUM_INSTANCES = 64;
    private static final SignArrangement.Signs NO_SIGNS = new SignArrangement.Signs(List.of(), List.of());
    /// The card shader's numbers uniform without a number sheet: layer -1, the overlay paints them.
    static final float[] NO_NUMBERS = {-1, -1, 1, -1, 1, 1, 0, 0, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1};
    /// How high a line of the digit sheet's digits is over the power box's height when a power above
    /// the number sheet's cells is written with them (ADR 0120): the font's line holds its ascent and
    /// descent, so its digits stand about as high as the sheet's.
    static final float WRITTEN_POWER_LINE = 1.0f;

    private final BoardScene scene;
    private final FaceProvider faceProvider;
    private final Quality quality;
    private final PostParameters post;
    private final LightRig rig;
    private final float[] lightViewProjection;
    private final GpuOwner owned = new GpuOwner();
    private final SignPalette palette = SignPalette.bundled();
    private Supplier<Optional<TableSigns>> signs = Optional::empty;
    private VideoProvider videoProvider = VideoProvider.NONE;
    private BoardArtProvider boardArt = BoardArtProvider.NONE;
    private Supplier<Optional<TableBoards>> table = Optional::empty;
    private GroundPass groundPass;
    private VideoSlots videos;
    private SignPass signPass;
    private PostChain postChain;
    private ParticlePass particlePass;
    private RibbonPass ribbonPass;
    private DecalPass decalPass;
    private RowEffectPass rowEffectPass;

    private GpuDevice device;
    /// The samples per pixel drawn with: the quality's, or the most the device has below it.
    private int samples = 1;
    private GraphicsPipeline boardPipeline;
    private GraphicsPipeline cardPipeline;
    private GraphicsPipeline propPipeline;
    private GraphicsPipeline cardShadowPipeline;
    private GraphicsPipeline propShadowPipeline;
    private GpuBuffer mesh;
    private GpuBuffer props;
    /// The cards' instances, made at the first frame and grown as the board does.
    private GrowableVertexBuffer instanceBuffer;
    private GpuTexture shadowMap;
    private GpuSampler shadowSampler;
    private FaceTextures faces;
    private GpuTexture multisampledColour;
    private GpuTexture sceneDepth;
    private boolean meshUploaded;
    /// The scene's epoch the particles belong to.
    private long epoch;

    /// A renderer under the blockout board's rig, with the standard post chain.
    ///
    /// @param faces   the composed faces the cards' looks name
    /// @param quality the features it draws with
    public BoardRenderer(BoardScene scene, FaceProvider faces, Quality quality) {
        this(scene, faces, quality, LightRig.blockout(), PostParameters.standard());
    }

    /// @param faces   the composed faces the cards' looks name
    /// @param quality the features it draws with
    /// @param rig     the lights
    /// @param post    the post chain's settings
    public BoardRenderer(BoardScene scene, FaceProvider faces, Quality quality, LightRig rig, PostParameters post) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.faceProvider = Objects.requireNonNull(faces, "faces");
        this.quality = Objects.requireNonNull(quality, "quality");
        this.rig = Objects.requireNonNull(rig, "rig");
        this.post = Objects.requireNonNull(post, "post");
        this.lightViewProjection = ShadowFrustum.board(rig.toKey()).viewProjection().rows();
    }

    public Quality quality() {
        return quality;
    }

    /// The samples per pixel it draws with once it has a device: the quality's where the device has
    /// that many for the scene's colour and depth formats, else the most it has below (ADR 0062).
    public int samples() {
        return samples;
    }

    /// Where the board's signs come from (ADR 0056): asked every frame on the UI thread; empty for
    /// none, the default.
    public void signs(Supplier<Optional<TableSigns>> value) {
        signs = Objects.requireNonNull(value, "value");
    }

    /// Where the premium cards' pictures come from (ADR 0072): asked every frame on the UI thread;
    /// none by default, so every premium card shows its still.
    public void videos(VideoProvider value) {
        videoProvider = Objects.requireNonNull(value, "value");
    }

    /// Where the boards' pictures come from and which boards the table shows (ADR 0117): `table` is
    /// asked every frame on the UI thread, empty for the blockout. Until both halves' pictures are
    /// on the GPU the blockout is drawn. None by default.
    public void boards(BoardArtProvider provider, Supplier<Optional<TableBoards>> value) {
        boardArt = Objects.requireNonNull(provider, "provider");
        table = Objects.requireNonNull(value, "value");
    }

    /// Whether the last frame drew the table's boards rather than the blockout.
    boolean boardsShown() {
        return groundPass != null && groundPass.ready();
    }

    /// The depth target the canvas should have: none, since this renderer draws the scene into
    /// targets of its own (ADR 0060).
    public Canvas3d.Depth canvasDepth() {
        return Canvas3d.Depth.NONE;
    }

    @Override
    public void init(GpuDevice device) {
        this.device = device;
        samples = Math.min(device.maxSamples(COLOUR, quality.samples()),
                device.maxSamples(DEPTH_FORMAT, quality.samples()));
        var cardVertex = shader(Shaders.CARD_VERTEX);
        var boardVertex = shader(Shaders.BOARD_VERTEX);
        var propVertex = shader(Shaders.PROP_VERTEX);
        var depthFragment = shader(Shaders.DEPTH_FRAGMENT);
        var depth = DepthTest.less(DEPTH_FORMAT);
        var cardMesh = VertexBufferLayout.perVertex(0, CardMesh.STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT3, 12),
                VertexAttribute.of(2, VertexFormat.FLOAT3, 24));
        var cardInstances = VertexBufferLayout.perInstance(1, CardInstance.STRIDE,
                VertexAttribute.of(3, VertexFormat.FLOAT4, 0),
                VertexAttribute.of(4, VertexFormat.FLOAT4, 16),
                VertexAttribute.of(5, VertexFormat.FLOAT4, 32),
                VertexAttribute.of(6, VertexFormat.FLOAT4, 48),
                VertexAttribute.of(7, VertexFormat.FLOAT4, 64),
                VertexAttribute.of(8, VertexFormat.FLOAT4, 80),
                VertexAttribute.of(9, VertexFormat.FLOAT4, 96),
                VertexAttribute.of(10, VertexFormat.FLOAT4, 112),
                VertexAttribute.of(11, VertexFormat.FLOAT4, 128));
        var propMesh = VertexBufferLayout.perVertex(0, BlockoutMesh.STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT3, 12),
                VertexAttribute.of(2, VertexFormat.FLOAT3, 24));
        boardPipeline = owned.own(device.createPipeline(PipelineSpec.builder(boardVertex,
                        shader(Shaders.BOARD_FRAGMENT), COLOUR)
                .depthTest(depth)
                .samples(samples)
                .build()));
        propPipeline = owned.own(device.createPipeline(PipelineSpec.builder(propVertex,
                        shader(Shaders.PROP_FRAGMENT), COLOUR)
                .vertexBuffer(propMesh)
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(depth)
                .samples(samples)
                .build()));
        cardPipeline = owned.own(device.createPipeline(PipelineSpec.builder(cardVertex,
                        shader(Shaders.CARD_FRAGMENT), COLOUR)
                .vertexBuffer(cardMesh)
                .vertexBuffer(cardInstances)
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(depth)
                .samples(samples)
                .build()));
        // The shadow pass draws both sides of a card: it is thin, and the light may see its back.
        // A dissolve's burned part casts no shadow (ADR 0063).
        cardShadowPipeline = owned.own(device.createPipeline(PipelineSpec.depthOnly(cardVertex,
                        shader(Shaders.CARD_SHADOW_FRAGMENT), depth)
                .vertexBuffer(cardMesh)
                .vertexBuffer(cardInstances)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .build()));
        propShadowPipeline = owned.own(device.createPipeline(PipelineSpec.depthOnly(propVertex, depthFragment, depth)
                .vertexBuffer(propMesh)
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .build()));
        mesh = owned.own(device.createBuffer(BufferUsage.VERTEX, CardMesh.VERTICES * CardMesh.STRIDE));
        props = owned.own(device.createBuffer(BufferUsage.VERTEX, BlockoutMesh.vertexCount() * BlockoutMesh.STRIDE));
        shadowMap = owned.own(device.createTexture(TextureSpec.sampledDepth(DEPTH_FORMAT, quality.shadowSize(),
                quality.shadowSize())));
        shadowSampler = owned.own(device.createSampler(SamplerSpec.linear().withCompare(CompareOp.LESS_OR_EQUAL)));
        faces = new FaceTextures(device);
        videos = new VideoSlots(device, quality.videos());
        signPass = new SignPass(device, this::shader, depthFragment, DEPTH_FORMAT, COLOUR, samples);
        groundPass = new GroundPass(device, this::shader, COLOUR, DEPTH_FORMAT, samples);
        postChain = new PostChain(device, this::shader, CANVAS, quality.bloom(), quality.distortion(),
                quality.depthOfField(), post);
        ribbonPass = new RibbonPass(device, this::shader, COLOUR, DEPTH_FORMAT, samples);
        decalPass = new DecalPass(device, this::shader, COLOUR, DEPTH_FORMAT, samples);
        rowEffectPass = new RowEffectPass(device, this::shader, COLOUR, DEPTH_FORMAT, samples);
        particlePass = new ParticlePass(device, this::shader, COLOUR, DEPTH_FORMAT, samples, quality.particles(),
                quality.particleShare());
        meshUploaded = false;
        instanceBuffer = new GrowableVertexBuffer(device, owned, CardInstance.STRIDE, MINIMUM_INSTANCES);
    }

    @Override
    public void resize(PhysicalSize size) {
        if (device == null || size.isEmpty()) {
            return;
        }
        closeTargets();
        postChain.resize(size);
        if (samples > 1) {
            multisampledColour = device.createTexture(new TextureSpec(COLOUR, size.width(), size.height(),
                    EnumSet.of(TextureUsage.COLOR_TARGET)).withSamples(samples));
        }
        sceneDepth = device.createTexture(TextureSpec.depth(DEPTH_FORMAT, size.width(), size.height())
                .withSamples(samples));
    }

    @Override
    public void render(GpuFrame frame, Canvas3dTarget target) {
        var aspect = target.aspect();
        var view = scene.view();
        var viewProjection = view.viewProjection(aspect).rows();
        var instances = scene.instances();
        var prepared = upload(frame, target, view, instances);
        var vfx = prepared.vfx();
        if (scene.epoch() != epoch) {
            epoch = scene.epoch();
            particlePass.clear();
        }
        particlePass.simulate(frame, scene.due(vfx.now()), vfx.now());
        var light = lightUniforms(view.eye(), (float) target.seconds(), quality.lights() ? vfx.lights() : List.of());
        shadows(frame, instances, prepared.buffer());
        drawScene(frame, target, view, viewProjection, light, instances, prepared);
        var impulse = scene.impulse();
        postChain.render(frame, target.colour(), target.seconds(),
                quality.distortion() ? Distortion.uniforms(vfx.waves(), view, aspect) : new float[0], scene.focus(),
                quality.chromatic() ? impulse : impulse.withoutChromatic());
    }

    /// What a frame's passes draw with, readied by [#upload]: the cards' instance buffer, the effects
    /// at the scene's time, the board's surface uniforms, the card shader's numbers and written-power
    /// uniforms, and the digit sheet.
    private record Prepared(GpuBuffer buffer, VfxFrame vfx, float[] surface, float[] numbers, float[] written,
                            Optional<DigitSheet> digits) {
    }

    /// Readies the frame: the faces, signs and videos it shows ([#textures]), the cards' instance data,
    /// the effects' ribbons and marks, the rows' volumes and the boards' ground; then copies whatever
    /// changed to the GPU in one copy pass, the meshes the first time.
    private Prepared upload(GpuFrame frame, Canvas3dTarget target, Camera view, List<CardInstance> instances) {
        var sheet = faceProvider.numbers();
        var digits = faceProvider.digits();
        textures(frame, target, view, instances, sheet, digits);
        var seconds = target.seconds();
        var numbers = sheet.map(found -> found.uniforms(faces.layerOf(found.powerKey()), faces.layerOf(found.armorKey()),
                faces.layerOf(found.iconKey()))).orElse(NO_NUMBERS);
        var written = digits.map(found -> found.uniforms(faces.layerOf(found.key()), WRITTEN_POWER_LINE))
                .orElseGet(DigitSheet::noUniforms);
        var data = CardInstance.pack(instances, faces::layerOf, new CardInstance.Videos() {
            @Override
            public int slot(long video) {
                return videos.slotOf(video);
            }

            @Override
            public float amount(long video) {
                return videos.amount(video, seconds);
            }
        });
        var buffer = instanceBuffer.holding(instances.size());
        var vfx = scene.vfx();
        ribbonPass.prepare(vfx.ribbons(), view.eye());
        decalPass.prepare(vfx.decals());
        rowEffectPass.prepare(scene.volumes());
        var surface = concat(new float[]{BoardLayout.MELEE_Z, BoardLayout.RANGED_Z, BoardLayout.ROW_HALF_DEPTH,
                BoardLayout.ROW_HALF_WIDTH, BoardLayout.HALF_WIDTH, BoardLayout.HALF_DEPTH, 0, 0}, scene.ground());
        groundPass.prepare(frame, table.get(), boardArt);
        if (!meshUploaded || data.hasRemaining() || signPass.hasUpload() || ribbonPass.hasUpload()
                || decalPass.hasUpload() || rowEffectPass.hasUpload()) {
            frame.copyPass(copy -> {
                signPass.upload(copy);
                ribbonPass.upload(copy);
                decalPass.upload(copy);
                rowEffectPass.upload(copy);
                if (!meshUploaded) {
                    copy.upload(mesh, 0, CardMesh.vertices());
                    copy.upload(props, 0, BlockoutMesh.vertices());
                }
                if (data.hasRemaining()) {
                    copy.upload(buffer, 0, data);
                }
            });
            meshUploaded = true;
        }
        return new Prepared(buffer, vfx, surface, numbers, written, digits);
    }

    /// Brings what the frame shows into the face array: the number sheet's and the digit sheet's
    /// layers, the signs' pictures and the signs themselves (ADR 0056), the premium videos playing
    /// (ADR 0072), and the faces, backs and video overlays of `instances` (ADR 0049).
    private void textures(GpuFrame frame, Canvas3dTarget target, Camera view, List<CardInstance> instances,
                          Optional<NumberSheet> sheet, Optional<DigitSheet> digits) {
        var wanted = new ArrayList<Long>(instances.size() * 2);
        sheet.ifPresent(numbers -> {
            wanted.add(numbers.powerKey());
            wanted.add(numbers.armorKey());
            wanted.add(numbers.iconKey());
        });
        digits.ifPresent(found -> wanted.add(found.key()));
        signPass.pictures(frame, boardArt);
        boolean signPictures = signPass.hasPictures();
        var shown = signs.get().map(table -> SignArrangement.of(table, target.seconds(), palette, digits, signPictures))
                .orElse(NO_SIGNS);
        signPass.prepare(shown);
        var seconds = target.seconds();
        var shownVideos = quality.videos() == 0 ? Map.<Long, Picture>of()
                : videoProvider.pictures(VideoWishes.of(instances, view.eye()), quality.videos(), seconds);
        videos.update(frame, shownVideos, seconds);
        for (var instance : instances) {
            wanted.add(instance.look().face());
            wanted.add(instance.look().back());
            var premium = instance.look().premium();
            if (premium.present() && videos.slotOf(premium.video()) != SlotTable.NONE) {
                wanted.add(premium.overlay());
            }
        }
        faces.update(frame, wanted, faceProvider);
    }

    /// The shadow pass (ADR 0052, ADR 0062): the blockout frame, the signs and the cards in `buffer`,
    /// depth only, into the shadow map seen along the key light.
    private void shadows(GpuFrame frame, List<CardInstance> instances, GpuBuffer buffer) {
        frame.renderPass(DepthTarget.clear(shadowMap), pass -> {
            pass.bindPipeline(propShadowPipeline);
            pass.pushVertexUniforms(0, lightViewProjection);
            pass.bindVertexBuffer(0, props);
            pass.draw(BlockoutMesh.vertexCount());
            signPass.shadows(pass, lightViewProjection);
            if (!instances.isEmpty()) {
                pass.bindPipeline(cardShadowPipeline);
                pass.pushVertexUniforms(0, lightViewProjection);
                pass.bindVertexBuffer(0, mesh);
                pass.bindVertexBuffer(1, buffer);
                pass.draw(CardMesh.VERTICES, instances.size(), 0, 0);
            }
        });
    }

    /// The scene pass, in HDR into the post chain's scene texture (through the multisampled target,
    /// resolved, when there is one), the targets made again first when the canvas's size changed: the
    /// board ([#board]), the effects' marks, the signs, the cards, the written powers, the rows'
    /// volumes, the particles and the ribbons.
    private void drawScene(GpuFrame frame, Canvas3dTarget target, Camera view, float[] viewProjection, float[] light,
                           List<CardInstance> instances, Prepared prepared) {
        if (!postChain.fits(target.size()) || sceneDepth == null) {
            resize(target.size());
        }
        var clear = Load.clear(BACKGROUND[0], BACKGROUND[1], BACKGROUND[2], 1);
        boolean boards = groundPass.ready();
        var buffer = prepared.buffer();
        Consumer<RenderPass> draw = pass -> {
            board(pass, boards, viewProjection, light, prepared.surface());
            decalPass.draw(pass, viewProjection);
            signPass.props(pass, viewProjection, light, shadowSampler, shadowMap);
            if (!instances.isEmpty()) {
                pass.bindPipeline(cardPipeline);
                pass.bindVertexBuffer(0, mesh);
                pass.bindVertexBuffer(1, buffer);
                pass.bindFragmentSamplers(List.of(new SamplerBinding(faces.texture(), faces.sampler()),
                        new SamplerBinding(shadowMap, shadowSampler), videos.binding()));
                pass.pushVertexUniforms(0, viewProjection);
                pass.pushFragmentUniforms(0, concat(concat(light, prepared.numbers()), prepared.written()));
                pass.draw(CardMesh.VERTICES, instances.size(), 0, 0);
            }
            prepared.digits().ifPresent(found -> signPass.digits(pass, viewProjection, faces.sampler(), faces.texture(),
                    faces.layerOf(found.key())));
            rowEffectPass.draw(pass, viewProjection);
            particlePass.draw(pass, viewProjection, view);
            ribbonPass.draw(pass, viewProjection);
        };
        if (multisampledColour != null) {
            frame.renderPass(multisampledColour, clear, postChain.scene().level(0), DepthTarget.clear(sceneDepth), draw);
        } else {
            frame.renderPass(postChain.scene(), clear, DepthTarget.clear(sceneDepth), draw);
        }
    }

    /// The board in the scene pass: the table's boards' ground plates and rails when `boards`, else the
    /// blockout's frame and play surface; `surface` is the play surface's uniforms.
    private void board(RenderPass pass, boolean boards, float[] viewProjection, float[] light, float[] surface) {
        if (boards) {
            groundPass.draw(pass, viewProjection, light, surface, shadowSampler, shadowMap);
        } else {
            pass.bindPipeline(propPipeline);
            pass.pushVertexUniforms(0, viewProjection);
            pass.pushFragmentUniforms(0, light);
            pass.bindFragmentSamplers(shadowSampler, shadowMap);
            pass.bindVertexBuffer(0, props);
            pass.draw(BlockoutMesh.vertexCount());
            pass.bindPipeline(boardPipeline);
            pass.pushVertexUniforms(0, concat(viewProjection, BoardLayout.HALF_WIDTH, BoardLayout.HALF_DEPTH, 0, 0));
            pass.pushFragmentUniforms(0, concat(light, surface));
            pass.bindFragmentSamplers(shadowSampler, shadowMap);
            pass.draw(6);
        }
    }

    @Override
    public void dispose() {
        closeTargets();
        if (postChain != null) {
            postChain.close();
            postChain = null;
        }
        if (particlePass != null) {
            particlePass.close();
            particlePass = null;
        }
        if (ribbonPass != null) {
            ribbonPass.close();
            ribbonPass = null;
        }
        if (decalPass != null) {
            decalPass.close();
            decalPass = null;
        }
        if (rowEffectPass != null) {
            rowEffectPass.close();
            rowEffectPass = null;
        }
        if (signPass != null) {
            signPass.close();
            signPass = null;
        }
        if (groundPass != null) {
            groundPass.close();
            groundPass = null;
        }
        if (faces != null) {
            faces.close();
            faces = null;
        }
        if (videos != null) {
            videos.close();
            videos = null;
        }
        owned.close();
        instanceBuffer = null;
        meshUploaded = false;
        device = null;
    }

    /// The lit shaders' `Rig` (`lighting.hlsli`): the rig, the eye with the time, the shadow map's
    /// view-projection and its parameters, and up to [PointLights#MAX] of `points` (ADR 0064).
    float[] lightUniforms(Vec3 eye, float seconds, List<PointLight> points) {
        var out = new float[LightRig.FLOATS + 4 + 16 + 4 + 4 + 8 * PointLights.MAX];
        rig.put(out, 0);
        int at = LightRig.FLOATS;
        out[at++] = eye.x();
        out[at++] = eye.y();
        out[at++] = eye.z();
        out[at++] = seconds;
        System.arraycopy(lightViewProjection, 0, out, at, 16);
        at += 16;
        out[at++] = 1f / quality.shadowSize();
        out[at++] = SHADOW_BIAS;
        out[at++] = SHADOW_STRENGTH;
        at++;
        int count = Math.min(points.size(), PointLights.MAX);
        out[at] = count;
        at += 4;
        for (int i = 0; i < count; i++) {
            var point = points.get(i);
            int position = at + 4 * i;
            int colour = at + 4 * (PointLights.MAX + i);
            out[position] = point.position().x();
            out[position + 1] = point.position().y();
            out[position + 2] = point.position().z();
            out[position + 3] = point.radius();
            out[colour] = point.colour().x();
            out[colour + 1] = point.colour().y();
            out[colour + 2] = point.colour().z();
        }
        return out;
    }

    private Shader shader(Shaders which) {
        return owned.own(device.createShader(which.load()));
    }

    private void closeTargets() {
        for (var texture : new GpuTexture[]{multisampledColour, sceneDepth}) {
            if (texture != null && !texture.isClosed()) {
                texture.close();
            }
        }
        multisampledColour = null;
        sceneDepth = null;
    }

    static float[] concat(float[] head, float... tail) {
        var out = new float[head.length + tail.length];
        System.arraycopy(head, 0, out, 0, head.length);
        System.arraycopy(tail, 0, out, head.length, tail.length);
        return out;
    }
}
