package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.BlendMode;
import dev.goldberry.gpu.BufferUsage;
import dev.goldberry.gpu.CompareOp;
import dev.goldberry.gpu.CopyPass;
import dev.goldberry.gpu.CullMode;
import dev.goldberry.gpu.DepthTest;
import dev.goldberry.gpu.FrontFace;
import dev.goldberry.gpu.GpuBuffer;
import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GraphicsPipeline;
import dev.goldberry.gpu.PipelineSpec;
import dev.goldberry.gpu.RenderPass;
import dev.goldberry.gpu.Shader;
import dev.goldberry.gpu.TextureFormat;
import dev.goldberry.gpu.VertexBufferLayout;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.Function;

/// A pass that streams one vertex buffer each frame: a subclass's `prepare` packs the frame's
/// elements and hands them to [#stream], [#upload] sends them in the frame's copy pass, and [#draw]
/// draws them with one pipeline through the view-projection, both faces, blended premultiplied over
/// the HDR scene and tested against its depth without writing it. With no elements there is nothing
/// to upload or draw.
///
/// The buffer is either made with the pipeline at a fixed size ([Storage.Fixed]) or grown as the
/// elements need ([Storage.Growing], a [GrowableVertexBuffer]); both belong to the pass's
/// [GpuOwner], after the pipeline.
abstract sealed class VertexStreamPass implements AutoCloseable permits DecalPass, RibbonPass, RowEffectPass {

    /// How the elements are drawn.
    enum Shape {
        /// Each element is an instance of a quad, two triangles of six vertices.
        QUADS,
        /// Each element is a vertex of a triangle list.
        VERTICES
    }

    /// Where the elements go.
    sealed interface Storage {

        /// One buffer of `bytes`, made with the pipeline.
        record Fixed(int bytes) implements Storage {
        }

        /// A buffer of `stride`-byte elements grown to hold the frame's, room for `minimum` at least.
        record Growing(int stride, int minimum) implements Storage {
        }
    }

    private final GpuOwner owned = new GpuOwner();
    private final GraphicsPipeline pipeline;
    private final Shape shape;
    private final GrowableVertexBuffer growing;
    private GpuBuffer buffer;
    private int count;
    private ByteBuffer data;

    /// @param shaders     makes (and keeps) the renderer's shaders
    /// @param vertex      the vertex shader
    /// @param fragment    the fragment shader
    /// @param layout      the buffer's layout, at slot 0
    /// @param colour      the scene's colour format
    /// @param depthFormat the scene's depth format
    /// @param samples     the scene's samples per pixel
    VertexStreamPass(GpuDevice device, Function<Shaders, Shader> shaders, Shaders vertex, Shaders fragment,
                     VertexBufferLayout layout, Shape shape, Storage storage, TextureFormat colour,
                     TextureFormat depthFormat, int samples) {
        this.shape = Objects.requireNonNull(shape, "shape");
        pipeline = owned.own(device.createPipeline(PipelineSpec.builder(shaders.apply(vertex),
                        shaders.apply(fragment), colour)
                .vertexBuffer(layout)
                .cull(CullMode.NONE, FrontFace.COUNTER_CLOCKWISE)
                .depthTest(new DepthTest(depthFormat, CompareOp.LESS_OR_EQUAL, false))
                .blend(BlendMode.PREMULTIPLIED_OVER)
                .samples(samples)
                .build()));
        switch (storage) {
            case Storage.Fixed(int bytes) -> {
                buffer = owned.own(device.createBuffer(BufferUsage.VERTEX, bytes));
                growing = null;
            }
            case Storage.Growing(int stride, int minimum) ->
                    growing = new GrowableVertexBuffer(device, owned, stride, minimum);
        }
    }

    /// Takes this frame's `count` elements, packed in `data` from its position to its limit, ready for
    /// [#upload]; `data` is not read for none. A growing buffer grows here.
    protected final void stream(int count, ByteBuffer data) {
        this.count = count;
        if (count == 0) {
            this.data = null;
            return;
        }
        this.data = data;
        if (growing != null) {
            buffer = growing.holding(count);
        }
    }

    /// Whether this frame has bytes to upload.
    final boolean hasUpload() {
        return data != null;
    }

    /// Sends this frame's bytes, in the frame's copy pass.
    final void upload(CopyPass copy) {
        if (data != null) {
            copy.upload(buffer, 0, data);
        }
    }

    /// Draws this frame's elements through `viewProjection` (rows).
    final void draw(RenderPass pass, float[] viewProjection) {
        if (count == 0) {
            return;
        }
        pass.bindPipeline(pipeline);
        pass.bindVertexBuffer(0, buffer);
        pass.pushVertexUniforms(0, viewProjection);
        switch (shape) {
            case QUADS -> pass.draw(6, count, 0, 0);
            case VERTICES -> pass.draw(count);
        }
    }

    @Override
    public final void close() {
        owned.close();
    }
}
