package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.AddressMode;
import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.CullMode;
import dev.goldberry.gpu.DepthTest;
import dev.goldberry.gpu.FrontFace;
import dev.goldberry.gpu.GpuBuffer;
import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.GpuResource;
import dev.goldberry.gpu.GpuSampler;
import dev.goldberry.gpu.GpuTexture;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.SamplerBinding;
import dev.goldberry.gpu.SamplerSpec;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.TextureSpec;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import io.github.digitalsmile.gwent.render.board.RailMesh;
import io.github.digitalsmile.gwent.render.board.art.BoardArtProvider;
import io.github.digitalsmile.gwent.render.board.art.BoardKey;
import io.github.digitalsmile.gwent.render.board.art.BoardPicture;
import io.github.digitalsmile.gwent.render.board.art.BoardPictures;
import io.github.digitalsmile.gwent.render.board.art.GroundMapping;
import io.github.digitalsmile.gwent.render.board.art.TableBoards;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/// A table with art on the GPU (ADR 0117): each half's ground plate ([GroundMapping]) and its rail
/// ([RailMesh]) in its board's frame material, both with their normal maps, lit by the rig and
/// receiving the shadows. It takes the place of the blockout's surface and frame once both halves'
/// boards are on the GPU; until then the renderer draws the blockout.
///
/// A board's pictures come from a [BoardArtProvider], one board uploaded a frame; the GPU fills
/// their mips, and they are read trilinearly
/// with [#ANISOTROPY] (GB-027 to GB-031 fixed, ADR 0108). At most [#RESIDENT] boards are kept.
final class GroundPass implements AutoCloseable {

    /// The colour pictures' format. The scene is display-referred (`post_final`): the lit shaders,
    /// the colour tokens and the cards' faces are tuned in the values the screen shows, so a painted
    /// plate is read as it is stored, like a face, and shows as painted. An sRGB format would turn its
    /// values into linear light and draw it far darker (ADR 0118).
    static final TextureFormat COLOUR_TEXELS = TextureFormat.B8G8R8A8_UNORM;
    /// The normal maps' format: vectors, not colours.
    static final TextureFormat NORMAL_TEXELS = TextureFormat.B8G8R8A8_UNORM;
    /// The ground seen at a slant towards the far rows wants the most a driver gives.
    static final float ANISOTROPY = 16;
    /// Boards kept on the GPU: both halves of this match and of the one before.
    static final int RESIDENT = 4;

    private final GpuDevice device;
    private final List<GpuResource> owned = new ArrayList<>();
    private final GraphicsPipeline groundPipeline;
    private final GraphicsPipeline railPipeline;
    private final GpuBuffer rail;
    private final GpuSampler plateSampler;
    private final GpuSampler materialSampler;
    /// In the order they were last drawn.
    private final Map<BoardKey, Board> boards = new LinkedHashMap<>(8, 0.75f, true);
    private Optional<TableBoards> table = Optional.empty();
    private boolean railUploaded;

    /// One board on the GPU.
    private record Board(GpuTexture ground, GpuTexture groundNormal, GpuTexture frame, GpuTexture frameNormal,
                         float tile) {

        void close() {
            for (var texture : List.of(ground, groundNormal, frame, frameNormal)) {
                if (!texture.isClosed()) {
                    texture.close();
                }
            }
        }
    }

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    GroundPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
               int samples) {
        this.device = device;
        var depth = DepthTest.less(depthFormat);
        groundPipeline = own(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.GROUND_VERTEX),
                        shaders.apply(Shaders.GROUND_FRAGMENT), colour)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(depth)
                .samples(samples)
                .build()));
        var railLayout = VertexBufferLayout.perVertex(0, RailMesh.STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT3, 12),
                VertexAttribute.of(2, VertexFormat.FLOAT3, 24),
                VertexAttribute.of(3, VertexFormat.FLOAT3, 36),
                VertexAttribute.of(4, VertexFormat.FLOAT2, 48));
        railPipeline = own(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.RAIL_VERTEX),
                        shaders.apply(Shaders.RAIL_FRAGMENT), colour)
                .vertexBuffer(railLayout)
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(depth)
                .samples(samples)
                .build()));
        rail = own(device.createBuffer(BufferUsage.VERTEX, RailMesh.vertexCount() * RailMesh.STRIDE));
        plateSampler = own(device.createSampler(SamplerSpec.trilinear().withAnisotropy(ANISOTROPY)));
        materialSampler = own(device.createSampler(SamplerSpec.trilinear().withAddressMode(AddressMode.REPEAT)
                .withAnisotropy(ANISOTROPY)));
    }

    /// Starts a frame on `table` (empty for the blockout): uploads the first of its boards `provider`
    /// has decoded and the GPU has not. Outside any pass of `frame`.
    void prepare(GpuFrame frame, Optional<TableBoards> table, BoardArtProvider provider) {
        this.table = table;
        if (table.isEmpty()) {
            return;
        }
        if (!railUploaded) {
            frame.copyPass(copy -> copy.upload(rail, 0, RailMesh.vertices()));
            railUploaded = true;
        }
        table.get().distinct()
                .filter(key -> !boards.containsKey(key))
                .flatMap(key -> provider.take(key).stream())
                .findFirst()
                .ifPresent(pictures -> upload(frame, pictures));
    }

    /// Whether both halves of the table are on the GPU, so [#draw] draws them.
    boolean ready() {
        return table.isPresent() && boards.containsKey(table.get().near()) && boards.containsKey(table.get().far());
    }

    /// How many boards are on the GPU.
    int resident() {
        return boards.size();
    }

    /// Draws both halves' ground and rail through `viewProjection` (rows), lit by `light` (the rig's
    /// uniforms) with the board's `surface` uniforms after it (lanes, extent, weather; as
    /// `board.frag`'s), darkened by `shadowMap`. Nothing unless [#ready].
    void draw(RenderPass pass, float[] viewProjection, float[] light, float[] surface, GpuSampler shadowSampler,
              GpuTexture shadowMap) {
        if (!ready()) {
            return;
        }
        var near = boards.get(table.get().near());
        var far = boards.get(table.get().far());
        var shadow = new SamplerBinding(shadowMap, shadowSampler);
        pass.bindPipeline(groundPipeline);
        pass.pushFragmentUniforms(0, BoardRenderer.concat(light, surface));
        // A venue, or a faction against itself, is one board on both halves: the side is the loop's.
        for (int i = 0; i < 2; i++) {
            var half = i == 0 ? near : far;
            pass.pushVertexUniforms(0, BoardRenderer.concat(viewProjection, i == 0 ? 1 : -1, GroundMapping.WIDTH,
                    GroundMapping.DEPTH, 0));
            pass.bindFragmentSamplers(List.of(new SamplerBinding(half.ground(), plateSampler),
                    new SamplerBinding(half.groundNormal(), plateSampler), shadow));
            pass.draw(6);
        }
        pass.bindPipeline(railPipeline);
        pass.bindVertexBuffer(0, rail);
        pass.pushVertexUniforms(0, viewProjection);
        for (int i = 0; i < 2; i++) {
            var half = i == 0 ? near : far;
            pass.pushFragmentUniforms(0, BoardRenderer.concat(light, 1 / half.tile(), 0, 0, 0));
            pass.bindFragmentSamplers(List.of(new SamplerBinding(half.frame(), materialSampler),
                    new SamplerBinding(half.frameNormal(), materialSampler), shadow));
            pass.draw(RailMesh.HALF_VERTICES, 1, i * RailMesh.HALF_VERTICES, 0);
        }
    }

    private void upload(GpuFrame frame, BoardPictures pictures) {
        var board = new Board(texture(pictures.ground(), COLOUR_TEXELS), texture(pictures.groundNormal(), NORMAL_TEXELS),
                texture(pictures.frame(), COLOUR_TEXELS), texture(pictures.frameNormal(), NORMAL_TEXELS),
                pictures.frameTile());
        frame.copyPass(copy -> {
            copy.upload(board.ground().level(0), pictures.ground().texels());
            copy.upload(board.groundNormal().level(0), pictures.groundNormal().texels());
            copy.upload(board.frame().level(0), pictures.frame().texels());
            copy.upload(board.frameNormal().level(0), pictures.frameNormal().texels());
        });
        for (var texture : List.of(board.ground(), board.groundNormal(), board.frame(), board.frameNormal())) {
            frame.generateMipmaps(texture);
        }
        boards.put(pictures.key(), board);
        var shown = table.map(TableBoards::distinct).orElseThrow().toList();
        var iterator = boards.entrySet().iterator();
        while (boards.size() > RESIDENT && iterator.hasNext()) {
            var entry = iterator.next();
            if (!shown.contains(entry.getKey())) {
                entry.getValue().close();
                iterator.remove();
            }
        }
    }

    private GpuTexture texture(BoardPicture picture, TextureFormat format) {
        return device.createTexture(TextureSpec.renderTarget(format, picture.width(), picture.height()).withMipChain());
    }

    @Override
    public void close() {
        boards.values().forEach(Board::close);
        boards.clear();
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
