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
import io.github.digitalsmile.gwent.render.weather.RowVolume;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/// The rows' weather volumes on the GPU (ADR 0069): up to [#MAX] volumes of [RowVolume#LAYERS]
/// quads each, drawn after the cards and before the particles, "over" the scene, tested against its
/// depth without writing it.
final class RowEffectPass implements AutoCloseable {

    /// The volumes drawn at most: four rows, each with a weather coming and one going.
    static final int MAX = 8;

    private final List<GpuResource> owned = new ArrayList<>();
    private final GraphicsPipeline pipeline;
    private final GpuBuffer instances;
    private int count;
    private ByteBuffer data;

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    RowEffectPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
                  int samples) {
        var layout = VertexBufferLayout.perInstance(0, RowVolume.STRIDE,
                VertexAttribute.of(0, VertexFormat.FLOAT4, 0),
                VertexAttribute.of(1, VertexFormat.FLOAT4, 16),
                VertexAttribute.of(2, VertexFormat.FLOAT4, 32),
                VertexAttribute.of(3, VertexFormat.FLOAT4, 48));
        pipeline = own(device.createPipeline(PipelineSpec.builder(shaders.apply(Shaders.ROW_EFFECT_VERTEX),
                        shaders.apply(Shaders.ROW_EFFECT_FRAGMENT), colour)
                .vertexBuffer(layout)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(new DepthTest(depthFormat, CompareOp.LESS_OR_EQUAL, false))
                .blend(BlendMode.PREMULTIPLIED_OVER)
                .samples(samples)
                .build()));
        instances = own(device.createBuffer(BufferUsage.VERTEX, MAX * RowVolume.LAYERS * RowVolume.STRIDE));
    }

    /// Takes this frame's `volumes` (at most [#MAX]), lowest layers first, ready for [#upload].
    void prepare(List<RowVolume> volumes) {
        int shown = Math.min(volumes.size(), MAX);
        count = shown * RowVolume.LAYERS;
        if (count == 0) {
            data = null;
            return;
        }
        data = ByteBuffer.allocate(count * RowVolume.STRIDE).order(ByteOrder.nativeOrder());
        for (int layer = 0; layer < RowVolume.LAYERS; layer++) {
            for (int i = 0; i < shown; i++) {
                volumes.get(i).put(data, layer);
            }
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

    /// Draws this frame's volumes through `viewProjection` (rows).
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
