package io.github.digitalsmile.gwent.app.premium;

import dev.goldberry.gpu.video.ColorMatrix;
import dev.goldberry.gpu.video.PlaneLayout;
import dev.goldberry.gpu.video.VideoImage;
import dev.goldberry.media.codec.PixelFormat;
import dev.goldberry.media.codec.VideoFrame;
import dev.goldberry.media.picture.VideoPicture;
import dev.goldberry.media.picture.VideoPlanes;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PicturesTest {

    @Test
    void planesStayPlanesWithTheirLayoutMatrixAndRange() {
        var planes = new VideoPlanes(PixelFormat.I420, 4, 2,
                List.of(ByteBuffer.allocateDirect(8), ByteBuffer.allocateDirect(2), ByteBuffer.allocateDirect(2)),
                List.of(4, 2, 2), VideoFrame.ColorMatrix.BT709, true, 0);

        var image = assertInstanceOf(VideoImage.Planes.class, Pictures.image(planes));

        assertEquals(PlaneLayout.I420, image.layout());
        assertEquals(ColorMatrix.BT709, image.matrix());
        assertTrue(image.fullRange());
        assertEquals(List.of(4, 2, 2), image.strides());
        assertEquals(4, image.width());
        assertEquals(2, image.height());
    }

    @Test
    void aConvertedPictureIsBgra() {
        var image = assertInstanceOf(VideoImage.Bgra.class,
                Pictures.image(new VideoPicture(2, 2, 8, ByteBuffer.allocateDirect(16), 0)));
        assertEquals(8, image.stride());
    }

    @Test
    void everyFormatAndMatrixHasItsCounterpart() {
        for (var format : PixelFormat.values()) {
            assertEquals(format.name(), Pictures.layout(format).name());
        }
        for (var matrix : VideoFrame.ColorMatrix.values()) {
            assertEquals(matrix.name(), Pictures.matrix(matrix).name());
        }
    }
}
