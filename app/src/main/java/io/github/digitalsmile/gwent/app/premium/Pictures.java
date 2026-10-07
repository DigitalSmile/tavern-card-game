package io.github.digitalsmile.gwent.app.premium;

import dev.goldberry.gpu.video.ColorMatrix;
import dev.goldberry.gpu.video.PlaneLayout;
import dev.goldberry.gpu.video.VideoImage;
import dev.goldberry.media.codec.PixelFormat;
import dev.goldberry.media.codec.VideoFrame;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.media.picture.VideoPicture;
import dev.goldberry.media.picture.VideoPlanes;

import java.nio.ByteBuffer;
import java.util.ArrayList;

/// A decoded [Picture] as the GPU's [VideoImage] (ADR 0072): planes as planes, a converted picture
/// as BGRA, the bytes borrowed, not copied. What Goldberry's own `video-view` does privately
/// (`GpuVideoPresenter.image`); GB-020 asks for it to be public, and this goes when it is.
public final class Pictures {

    private Pictures() {
    }

    /// `picture` in the GPU's vocabulary.
    public static VideoImage image(Picture picture) {
        return switch (picture) {
            case VideoPicture bgra -> new VideoImage.Bgra(bgra.width(), bgra.height(), bgra.stride(), bgra.pixels());
            case VideoPlanes planes -> {
                int count = planes.format().planes();
                var buffers = new ArrayList<ByteBuffer>(count);
                var strides = new ArrayList<Integer>(count);
                for (int plane = 0; plane < count; plane++) {
                    buffers.add(planes.plane(plane));
                    strides.add(planes.stride(plane));
                }
                yield new VideoImage.Planes(layout(planes.format()), planes.width(), planes.height(), buffers, strides,
                        matrix(planes.matrix()), planes.fullRange());
            }
        };
    }

    static PlaneLayout layout(PixelFormat format) {
        return switch (format) {
            case NV12 -> PlaneLayout.NV12;
            case I420 -> PlaneLayout.I420;
            case P010 -> PlaneLayout.P010;
            case I010 -> PlaneLayout.I010;
        };
    }

    static ColorMatrix matrix(VideoFrame.ColorMatrix matrix) {
        return switch (matrix) {
            case BT601 -> ColorMatrix.BT601;
            case BT709 -> ColorMatrix.BT709;
            case BT2020 -> ColorMatrix.BT2020;
        };
    }
}
