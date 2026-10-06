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
import dev.goldberry.gpu.GpuResource;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import io.github.digitalsmile.gwent.render.vfx.DecalMark;
import io.github.digitalsmile.gwent.render.vfx.Decals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/// The marks on the table on the GPU (ADR 0064): up to [Decals#MAX] instances of a quad lying just
/// over the play surface, drawn after the board and before the signs and the cards, "over" the lit
/// board and tested against the scene's depth without writing it.
final class DecalPass implements AutoCloseable {

    private final List<GpuResource> owned = new ArrayList<>();
    private final GraphicsPipeline pipeline;
    private final GpuBuffer instances;
    private int count;
    private ByteBuffer data;

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    DecalPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
              int samples) {
        var layout = VertexBufferLayout.perInstance(0, DecalMark.STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT4, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT4, 16));
        pipeline = own(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.DECAL_VERTEX),
                        shaders.apply(Shaders.DECAL_FRAGMENT), colour)
                .vertexBuffer(layout)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(new DepthTest(depthFormat, CompareOp.LESS_OR_EQUAL, false))
                .blend(BlendMode.PREMULTIPLIED_OVER)
                .samples(samples)
                .build()));
        instances = own(device.createBuffer(BufferUsage.VERTEX, Decals.MAX * DecalMark.STRIDE));
    }

    /// Takes this frame's `marks` (at most [Decals#MAX]), ready for [#upload].
    void prepare(List<DecalMark> marks) {
        count = Math.min(marks.size(), Decals.MAX);
        if (count == 0) {
            data = null;
            return;
        }
        data = ByteBuffer.allocate(count * DecalMark.STRIDE).order(ByteOrder.nativeOrder());
        for (int i = 0; i < count; i++) {
            marks.get(i).put(data);
        }
        data.flip();
    }

    boolean hasUpload() {
        return data != null;
    }

    void upload(CopyPass copy) {
        if (data != null) {
            copy.upload(instances, 0, data);
        }
    }

    /// Draws this frame's marks through `viewProjection` (rows).
    void draw(RenderPass pass, float[] viewProjection) {
        if (count == 0) {
            return;
        }
        pass.bindPipeline(pipeline);
        pass.bindVertexBuffer(0, instances);
        pass.pushVertexUniforms(0, viewProjection);
        pass.draw(6, count, 0, 0);
    }

    @Override
    public void close() {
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
