package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import io.github.digitalsmile.tavern.render.vfx.DecalMark;
import io.github.digitalsmile.tavern.render.vfx.Decals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.function.Function;

/// The marks on the table on the GPU (ADR 0064): up to [Decals#MAX] instances of a quad lying just
/// over the play surface, drawn after the board and before the signs and the cards, "over" the lit
/// board and tested against the scene's depth without writing it.
final class DecalPass extends VertexStreamPass {

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    DecalPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
              int samples) {
        super(device, shaders, Shaders.DECAL_VERTEX, Shaders.DECAL_FRAGMENT,
                VertexBufferLayout.perInstance(0, DecalMark.STRIDE,
                        VertexAttribute.of(0, VertexFormat.FLOAT4, 0),
                        VertexAttribute.of(1, VertexFormat.FLOAT4, 16)),
                Shape.QUADS, new Storage.Fixed(Decals.MAX * DecalMark.STRIDE), colour, depthFormat, samples);
    }

    /// Takes this frame's `marks` (at most [Decals#MAX]), ready for [#upload].
    void prepare(List<DecalMark> marks) {
        int count = Math.min(marks.size(), Decals.MAX);
        if (count == 0) {
            stream(0, null);
            return;
        }
        var data = ByteBuffer.allocate(count * DecalMark.STRIDE).order(ByteOrder.nativeOrder());
        for (int i = 0; i < count; i++) {
            marks.get(i).put(data);
        }
        stream(count, data.flip());
    }
}
