package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import io.github.digitalsmile.tavern.render.weather.RowVolume;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.function.Function;

/// The rows' weather volumes on the GPU (ADR 0069): up to [#MAX] volumes of [RowVolume#LAYERS]
/// quads each, drawn after the cards and before the particles, "over" the scene, tested against its
/// depth without writing it.
final class RowEffectPass extends VertexStreamPass {

    /// The volumes drawn at most: four rows, each with a weather coming and one going.
    static final int MAX = 8;

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    RowEffectPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
                  int samples) {
        super(device, shaders, Shaders.ROW_EFFECT_VERTEX, Shaders.ROW_EFFECT_FRAGMENT,
                VertexBufferLayout.perInstance(0, RowVolume.STRIDE,
                        VertexAttribute.of(0, VertexFormat.FLOAT4, 0),
                        VertexAttribute.of(1, VertexFormat.FLOAT4, 16),
                        VertexAttribute.of(2, VertexFormat.FLOAT4, 32),
                        VertexAttribute.of(3, VertexFormat.FLOAT4, 48)),
                Shape.QUADS, new Storage.Fixed(MAX * RowVolume.LAYERS * RowVolume.STRIDE), colour, depthFormat,
                samples);
    }

    /// Takes this frame's `volumes` (at most [#MAX]), lowest layers first, ready for [#upload].
    void prepare(List<RowVolume> volumes) {
        int shown = Math.min(volumes.size(), MAX);
        int count = shown * RowVolume.LAYERS;
        if (count == 0) {
            stream(0, null);
            return;
        }
        var data = ByteBuffer.allocate(count * RowVolume.STRIDE).order(ByteOrder.nativeOrder());
        for (int layer = 0; layer < RowVolume.LAYERS; layer++) {
            for (int i = 0; i < shown; i++) {
                volumes.get(i).put(data, layer);
            }
        }
        stream(count, data.flip());
    }
}
