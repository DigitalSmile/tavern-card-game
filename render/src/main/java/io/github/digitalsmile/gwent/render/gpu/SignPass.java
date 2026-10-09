package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.BlendMode;
import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.CompareOp;
import dev.goldberry.gpu.CopyPass;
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
import io.github.digitalsmile.gwent.render.board.art.BoardArtProvider;
import io.github.digitalsmile.gwent.render.board.art.TablePicture;
import io.github.digitalsmile.gwent.render.sign.DigitQuad;
import io.github.digitalsmile.gwent.render.sign.SignArrangement;
import io.github.digitalsmile.gwent.render.sign.SignMesh;
import io.github.digitalsmile.gwent.render.sign.SignProp;
import io.github.digitalsmile.gwent.render.sign.SignShape;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;

/// Draws the board's signs (ADR 0056) for the [BoardRenderer]: the props of a
/// [SignArrangement.Signs], lit and shadowed, grouped by shape so each shape is one instanced draw,
/// and the digits of their counts, blended over everything from the face array's digit layer.
///
/// The table objects' pictures (ADR 0119) are one texture array, a layer per [TablePicture], with its
/// mip chain. It is cleared black at first, so the shader always has it bound; once a
/// [BoardArtProvider] hands the pictures over they are uploaded and [#hasPictures] says so. The
/// standing sprites cast no shadow: a quad's shadow would be its square, not the crown's.
final class SignPass implements AutoCloseable {

    /// The unit square's two triangles, x and y from 0 to 1, counter-clockwise facing +z.
    private static final float[] SQUARE = {0, 0, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1};
    private static final int MINIMUM = 32;
    /// The pictures' format: read as stored, the scene being display-referred (ADR 0118).
    static final TextureFormat PICTURES = TextureFormat.B8G8R8A8_UNORM;
    /// The signs lie at a slant to the camera, as the far rows' faces do.
    static final float ANISOTROPY = 8;

    private final GpuDevice device;
    private final List<GpuResource> resources = new ArrayList<>();
    private final GraphicsPipeline signPipeline;
    private final GraphicsPipeline shadowPipeline;
    private final GraphicsPipeline labelPipeline;
    private final GpuBuffer mesh;
    private final GpuBuffer square;
    private GpuBuffer props;
    private GpuBuffer digits;
    private int propCapacity;
    private int digitCapacity;
    private boolean meshUploaded;
    private List<Group> groups = List.of();
    private int digitCount;
    private ByteBuffer propData;
    private ByteBuffer digitData;
    private final GpuTexture pictures;
    private final GpuSampler pictureSampler;
    private boolean picturesCleared;
    private boolean picturesUploaded;

    /// One shape's instances: `count` of them from `first` in the instance buffer.
    private record Group(SignShape shape, int first, int count) {
    }

    /// @param shaders       makes the shaders
    /// @param depthFragment the shadow pass's fragment shader, which writes nothing
    /// @param depthFormat   the scene's and the shadow map's depth format
    /// @param colour        the colour target's format
    /// @param samples       samples per pixel
    SignPass(GpuDevice device, Function<Shaders, Shader> shaders, Shader depthFragment, TextureFormat depthFormat,
             TextureFormat colour, int samples) {
        this.device = device;
        var vertex = shaders.apply(Shaders.SIGN_VERTEX);
        var signMesh = VertexBufferLayout.perVertex(0, SignMesh.STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT3, 12),
                VertexAttribute.of(2, VertexFormat.FLOAT, 24),
                VertexAttribute.of(3, VertexFormat.FLOAT2, 28),
                VertexAttribute.of(4, VertexFormat.FLOAT, 36));
        var signInstances = VertexBufferLayout.perInstance(1, SignProp.STRIDE,
                VertexAttribute.of(5, VertexFormat.FLOAT4, 0),
                VertexAttribute.of(6, VertexFormat.FLOAT4, 16),
                VertexAttribute.of(7, VertexFormat.FLOAT4, 32),
                VertexAttribute.of(8, VertexFormat.FLOAT4, 48),
                VertexAttribute.of(9, VertexFormat.FLOAT4, 64),
                VertexAttribute.of(10, VertexFormat.FLOAT4, 80),
                VertexAttribute.of(11, VertexFormat.FLOAT4, 96));
        var depth = DepthTest.less(depthFormat);
        signPipeline = keep(device.createPipeline(PipelineSpec.builder(vertex, shaders.apply(Shaders.SIGN_FRAGMENT), colour)
                .vertexBuffer(signMesh)
                .vertexBuffer(signInstances)
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(depth)
                .samples(samples)
                .build()));
        shadowPipeline = keep(device.createPipeline(PipelineSpec.depthOnly(vertex, depthFragment, depth)
                .vertexBuffer(signMesh)
                .vertexBuffer(signInstances)
                .cull(CullMode.BACK, FrontFace.COUNTER_CLOCKWISE)
                .build()));
        var corners = VertexBufferLayout.perVertex(0, 8, VertexAttribute.of(0, VertexFormat.FLOAT2, 0));
        var quads = VertexBufferLayout.perInstance(1, DigitQuad.STRIDE,
                VertexAttribute.of(1, VertexFormat.FLOAT4, 0),
                VertexAttribute.of(2, VertexFormat.FLOAT4, 16),
                VertexAttribute.of(3, VertexFormat.FLOAT4, 32),
                VertexAttribute.of(4, VertexFormat.FLOAT4, 48),
                VertexAttribute.of(5, VertexFormat.FLOAT4, 64));
        // Tested against the scene's depth so a card over a sign hides its count, but not written:
        // the digits are transparent around their glyphs.
        labelPipeline = keep(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.LABEL_VERTEX),
                        shaders.apply(Shaders.LABEL_FRAGMENT), colour)
                .vertexBuffer(corners)
                .vertexBuffer(quads)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(new DepthTest(depthFormat, CompareOp.LESS_OR_EQUAL, false))
                .blend(BlendMode.PREMULTIPLIED_OVER)
                .samples(samples)
                .build()));
        mesh = keep(device.createBuffer(BufferUsage.VERTEX, SignMesh.vertexCount() * SignMesh.STRIDE));
        square = keep(device.createBuffer(BufferUsage.VERTEX, SQUARE.length * Float.BYTES));
        pictures = keep(device.createTexture(TextureSpec.array(PICTURES, TablePicture.SIZE, TablePicture.SIZE,
                TablePicture.values().length, EnumSet.of(TextureUsage.COLOR_TARGET, TextureUsage.SAMPLER)).withMipChain()));
        pictureSampler = keep(device.createSampler(SamplerSpec.trilinear().withAnisotropy(ANISOTROPY)));
    }

    /// Starts a frame: clears the pictures' array the first time, and uploads the table objects'
    /// pictures once `provider` has them. Outside any pass of `frame`.
    void pictures(GpuFrame frame, BoardArtProvider provider) {
        if (!picturesCleared) {
            for (int layer = 0; layer < pictures.layers(); layer++) {
                frame.renderPass(pictures.layer(layer), Load.clear(0, 0, 0, 0), _ -> {
                });
            }
            frame.generateMipmaps(pictures);
            picturesCleared = true;
        }
        if (picturesUploaded) {
            return;
        }
        provider.table().ifPresent(found -> {
            frame.copyPass(copy -> {
                for (var picture : TablePicture.values()) {
                    copy.upload(pictures.view(0, picture.layer()), found.get(picture.layer()).texels());
                }
            });
            frame.generateMipmaps(pictures);
            picturesUploaded = true;
        });
    }

    /// Whether the table objects' pictures are on the GPU, so the signs may wear them.
    boolean hasPictures() {
        return picturesUploaded;
    }

    /// Takes `signs` for this frame: their instances grouped by shape, ready for [#upload].
    void prepare(SignArrangement.Signs signs) {
        var sorted = signs.props().stream().sorted(Comparator.comparing(SignProp::shape)).toList();
        var grouped = new ArrayList<Group>();
        for (int i = 0; i < sorted.size(); ) {
            int first = i;
            var shape = sorted.get(i).shape();
            while (i < sorted.size() && sorted.get(i).shape() == shape) {
                i++;
            }
            grouped.add(new Group(shape, first, i - first));
        }
        groups = grouped;
        propData = null;
        if (!sorted.isEmpty()) {
            var data = ByteBuffer.allocate(sorted.size() * SignProp.STRIDE).order(ByteOrder.nativeOrder());
            sorted.forEach(prop -> prop.put(data));
            propData = data.flip();
        }
        digitCount = signs.digits().size();
        digitData = null;
        if (digitCount > 0) {
            var data = ByteBuffer.allocate(digitCount * DigitQuad.STRIDE).order(ByteOrder.nativeOrder());
            signs.digits().forEach(quad -> quad.put(data));
            digitData = data.flip();
        }
    }

    /// Whether [#upload] has anything to send: the meshes the first time, then the frame's instances.
    boolean hasUpload() {
        return !meshUploaded || propData != null || digitData != null;
    }

    /// Sends the meshes once and the prepared instances, in the frame's copy pass.
    void upload(CopyPass copy) {
        if (!meshUploaded) {
            copy.upload(mesh, 0, SignMesh.vertices());
            var corners = ByteBuffer.allocate(SQUARE.length * Float.BYTES).order(ByteOrder.nativeOrder());
            for (float value : SQUARE) {
                corners.putFloat(value);
            }
            copy.upload(square, 0, corners.flip());
            meshUploaded = true;
        }
        if (propData != null) {
            copy.upload(propsFor(propData.remaining() / SignProp.STRIDE), 0, propData);
            propData = null;
        }
        if (digitData != null) {
            copy.upload(digitsFor(digitCount), 0, digitData);
            digitData = null;
        }
    }

    /// The props into the shadow map, through the key light's `lightViewProjection`.
    void shadows(RenderPass pass, float[] lightViewProjection) {
        if (groups.isEmpty()) {
            return;
        }
        pass.bindPipeline(shadowPipeline);
        pass.pushVertexUniforms(0, lightViewProjection);
        draw(pass, false);
    }

    /// The props, lit by `light` (the `Rig`) and shadowed by `shadowMap`.
    void props(RenderPass pass, float[] viewProjection, float[] light, GpuSampler shadowSampler, GpuTexture shadowMap) {
        if (groups.isEmpty()) {
            return;
        }
        pass.bindPipeline(signPipeline);
        pass.pushVertexUniforms(0, viewProjection);
        pass.pushFragmentUniforms(0, light);
        pass.bindFragmentSamplers(List.of(new SamplerBinding(shadowMap, shadowSampler),
                new SamplerBinding(pictures, pictureSampler)));
        draw(pass, true);
    }

    /// The counts' digits from `layer` of the face array; nothing while the layer is not resident.
    void digits(RenderPass pass, float[] viewProjection, GpuSampler sampler, GpuTexture faces, int layer) {
        if (digitCount == 0 || layer < 0) {
            return;
        }
        pass.bindPipeline(labelPipeline);
        pass.pushVertexUniforms(0, viewProjection);
        pass.pushFragmentUniforms(0, layer, 0, 0, 0);
        pass.bindFragmentSamplers(sampler, faces);
        pass.bindVertexBuffer(0, square);
        pass.bindVertexBuffer(1, digits);
        pass.draw(SQUARE.length / 2, digitCount, 0, 0);
    }

    /// Every group; the sprites only `withSprites`.
    private void draw(RenderPass pass, boolean withSprites) {
        pass.bindVertexBuffer(0, mesh);
        for (var group : groups) {
            if (group.shape() == SignShape.SPRITE && !withSprites) {
                continue;
            }
            var range = SignMesh.range(group.shape());
            pass.bindVertexBuffer(1, props, group.first() * SignProp.STRIDE);
            pass.draw(range.count(), group.count(), range.first(), 0);
        }
    }

    private GpuBuffer propsFor(int count) {
        if (count > propCapacity || props == null) {
            props = replace(props, propCapacity = capacity(count), SignProp.STRIDE);
        }
        return props;
    }

    private GpuBuffer digitsFor(int count) {
        if (count > digitCapacity || digits == null) {
            digits = replace(digits, digitCapacity = capacity(count), DigitQuad.STRIDE);
        }
        return digits;
    }

    private GpuBuffer replace(GpuBuffer old, int capacity, int stride) {
        if (old != null) {
            resources.remove(old);
            old.close();
        }
        return keep(device.createBuffer(BufferUsage.VERTEX, capacity * stride));
    }

    /// Room for `count`, doubled so a growing table reallocates rarely.
    private static int capacity(int count) {
        return Math.max(MINIMUM, Integer.highestOneBit(Math.max(1, count - 1)) << 1);
    }

    private <T extends GpuResource> T keep(T resource) {
        resources.add(resource);
        return resource;
    }

    @Override
    public void close() {
        for (var resource : resources.reversed()) {
            if (!resource.isClosed()) {
                resource.close();
            }
        }
        resources.clear();
    }
}
