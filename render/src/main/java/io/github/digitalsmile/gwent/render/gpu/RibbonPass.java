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
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.vfx.RibbonPath;
import io.github.digitalsmile.gwent.render.vfx.RibbonStrip;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/// The effects' ribbons on the GPU (ADR 0064): each frame's strips ([RibbonStrip]) uploaded into one
/// vertex buffer, grown as needed, and drawn after the particles, added to the HDR scene and tested
/// against its depth without writing it.
final class RibbonPass implements AutoCloseable {

    private static final int STRIDE = RibbonStrip.FLOATS * Float.BYTES;

    private final GpuDevice device;
    private final List<GpuResource> owned = new ArrayList<>();
    private final GraphicsPipeline pipeline;
    private GpuBuffer vertices;
    private int capacity;
    private int count;
    private ByteBuffer data;

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    RibbonPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
               int samples) {
        this.device = device;
        var layout = VertexBufferLayout.perVertex(0, STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT4, 12),
                VertexAttribute.of(2, VertexFormat.FLOAT2, 28));
        pipeline = own(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.RIBBON_VERTEX),
                        shaders.apply(Shaders.RIBBON_FRAGMENT), colour)
                .vertexBuffer(layout)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(new DepthTest(depthFormat, CompareOp.LESS_OR_EQUAL, false))
                .blend(BlendMode.PREMULTIPLIED_OVER)
                .samples(samples)
                .build()));
    }

    /// Builds this frame's strips of `paths` seen from `eye`, ready for [#upload].
    void prepare(List<RibbonPath> paths, Vec3 eye) {
        var floats = RibbonStrip.build(paths, eye);
        count = floats.length / RibbonStrip.FLOATS;
        if (count == 0) {
            data = null;
            return;
        }
        data = ByteBuffer.allocate(floats.length * Float.BYTES).order(ByteOrder.nativeOrder());
        data.asFloatBuffer().put(floats);
        if (count > capacity) {
            if (vertices != null) {
                owned.remove(vertices);
                vertices.close();
            }
            capacity = Math.max(256, Integer.highestOneBit(count - 1) << 1);
            vertices = own(device.createBuffer(BufferUsage.VERTEX, capacity * STRIDE));
        }
    }

    /// Whether this frame has bytes to upload.
    boolean hasUpload() {
        return data != null;
    }

    void upload(CopyPass copy) {
        if (data != null) {
            copy.upload(vertices, 0, data);
        }
    }

    /// Draws this frame's strips through `viewProjection` (rows).
    void draw(RenderPass pass, float[] viewProjection) {
        if (count == 0) {
            return;
        }
        pass.bindPipeline(pipeline);
        pass.bindVertexBuffer(0, vertices);
        pass.pushVertexUniforms(0, viewProjection);
        pass.draw(count);
    }

    @Override
    public void close() {
        for (var resource : owned.reversed()) {
            if (!resource.isClosed()) {
                resource.close();
            }
        }
        owned.clear();
        vertices = null;
    }

    private <T extends GpuResource> T own(T resource) {
        owned.add(resource);
        return resource;
    }
}
