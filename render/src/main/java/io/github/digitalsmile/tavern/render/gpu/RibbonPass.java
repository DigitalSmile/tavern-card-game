package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.VertexAttribute;
import dev.goldberry.gpu.VertexBufferLayout;
import dev.goldberry.gpu.VertexFormat;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.RibbonPath;
import io.github.digitalsmile.tavern.render.vfx.RibbonStrip;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.function.Function;

/// The effects' ribbons on the GPU (ADR 0064): each frame's strips ([RibbonStrip]) uploaded into one
/// vertex buffer, grown as needed (256 vertices at least), and drawn after the
/// particles, added to the HDR scene and tested against its depth without writing it.
final class RibbonPass extends VertexStreamPass {

    private static final int STRIDE = RibbonStrip.FLOATS * Float.BYTES;
    private static final int MINIMUM = 256;

    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    RibbonPass(GpuDevice device, Function<Shaders, Shader> shaders, TextureFormat colour, TextureFormat depthFormat,
               int samples) {
        super(device, shaders, Shaders.RIBBON_VERTEX, Shaders.RIBBON_FRAGMENT,
                VertexBufferLayout.perVertex(0, STRIDE,
                        VertexAttribute.of(0, VertexFormat.FLOAT3, 0),
                        VertexAttribute.of(1, VertexFormat.FLOAT4, 12),
                        VertexAttribute.of(2, VertexFormat.FLOAT2, 28)),
                Shape.VERTICES, new Storage.Growing(STRIDE, MINIMUM), colour, depthFormat, samples);
    }

    /// Builds this frame's strips of `paths` seen from `eye`, ready for [#upload].
    void prepare(List<RibbonPath> paths, Vec3 eye) {
        var floats = RibbonStrip.build(paths, eye);
        int count = floats.length / RibbonStrip.FLOATS;
        if (count == 0) {
            stream(0, null);
            return;
        }
        var data = ByteBuffer.allocate(floats.length * Float.BYTES).order(ByteOrder.nativeOrder());
        data.asFloatBuffer().put(floats);
        stream(count, data);
    }
}
