package io.github.digitalsmile.tavern.render.card;

import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CardInstanceTest {

    private static final CardLook GOLD_RED = new CardLook(0xFF8000, true, 7);

    @Test
    void packsStrideBytesPerInstanceInOrder() {
        var first = new CardInstance(Mat4.translation(1, 2, 3), GOLD_RED, 1, 0);
        var second = new CardInstance(Mat4.identity(), new CardLook(0x000000, false, 70_000), 0, 0.5f);
        var packed = CardInstance.pack(List.of(first, second));
        assertEquals(2 * CardInstance.STRIDE, packed.remaining());

        float[] rows = {1, 0, 0, 1, 0, 1, 0, 2, 0, 0, 1, 3};
        for (var value : rows) {
            assertEquals(value, packed.getFloat());
        }
        assertEquals(1f, packed.getFloat());
        assertEquals(0x80 / 255f, packed.getFloat());
        assertEquals(0f, packed.getFloat());
        assertEquals(1f, packed.getFloat(), "gold");
        assertEquals(1f, packed.getFloat(), "hover");
        assertEquals(0f, packed.getFloat(), "selected");
        assertEquals(0f, packed.getFloat());
        assertEquals(7f, packed.getFloat(), "seed");

        packed.position(CardInstance.STRIDE + 48 + 12);
        assertEquals(0f, packed.getFloat(), "bronze");
        packed.position(CardInstance.STRIDE + 64 + 4);
        assertEquals(0.5f, packed.getFloat(), "selected");
        packed.position(CardInstance.STRIDE + 64 + 12);
        assertEquals(70_000 & 0xFFFF, packed.getFloat(), "the seed is kept exact in a float");
    }

    @Test
    void theMarkGoesIntoTheThirdParameter() {
        var marked = new CardInstance(Mat4.identity(), GOLD_RED, 0, 0, 1);
        var packed = CardInstance.pack(List.of(marked));
        packed.position(64 + 8);
        assertEquals(1f, packed.getFloat(), "mark");
        assertEquals(0f, new CardInstance(Mat4.identity(), GOLD_RED, 1, 1).mark(), "unmarked by default");
    }

    @Test
    void putWritesExactlyTheStride() {
        var out = ByteBuffer.allocate(200);
        new CardInstance(Mat4.identity(), GOLD_RED, 0, 0).put(out, _ -> -1);
        assertEquals(CardInstance.STRIDE, out.position());
    }

    @Test
    void faceKeysBecomeLayersAndNoFaceIsMinusOne() {
        var art = new CardInstance(Mat4.identity(), new CardLook(0x336699, false, 0, 41, 42), 0, 0);
        var plain = new CardInstance(Mat4.identity(), GOLD_RED, 0, 0);
        var packed = CardInstance.pack(List.of(art, plain), key -> key == 41 ? 3 : -1);
        packed.position(80);
        assertEquals(3f, packed.getFloat(), "the front's layer");
        assertEquals(-1f, packed.getFloat(), "a back not resident yet");
        packed.position(CardInstance.STRIDE + 80);
        assertEquals(-1f, packed.getFloat(), "no composed face");
        assertEquals(-1f, packed.getFloat());
        assertEquals(CardLook.NO_FACE, GOLD_RED.face());
    }

    @Test
    void theEffectsOnTheSurfaceComeLast() {
        var surface = new CardSurface(new Vec3(1, 2, 3), 0.5f, 0.25f, 0.75f, 0.4f, Vec3.ZERO);
        var packed = CardInstance.pack(List.of(new CardInstance(Mat4.identity(), GOLD_RED, 0, 0, 0, surface)));
        packed.position(96);
        float[] expected = {1, 2, 3, 0.5f, 0.75f, 0.4f, 0.25f, 0};
        for (float value : expected) {
            assertEquals(value, packed.getFloat());
        }
        packed.position(96 + 20);
        assertEquals(-1f, CardInstance.pack(List.of(new CardInstance(Mat4.identity(), GOLD_RED, 0, 0))).getFloat(96 + 20),
                "no sweep without effects");
    }

    @Test
    void anEmptyListPacksToNothing() {
        assertEquals(0, CardInstance.pack(List.of()).remaining());
    }

    @Test
    void aLookIsRgb() {
        assertThrows(IllegalArgumentException.class, () -> new CardLook(0x1000000, false, 0));
        var look = new CardLook(0x336699, false, 0);
        assertEquals(0x33 / 255f, look.red());
        assertEquals(0x66 / 255f, look.green());
        assertEquals(0x99 / 255f, look.blue());
    }

    @Test
    void aFrostedCardsFrostIsItsLastFloat() {
        var surface = CardSurface.NONE.withFrost(0.7f);
        assertSame(surface, surface.withFrost(0.7f));
        var packed = CardInstance.pack(List.of(new CardInstance(Mat4.identity(), new CardLook(0x102030, false, 1), 0, 0, 0,
                surface)));
        packed.position(128 - 4);
        assertEquals(0.7f, packed.getFloat());
        assertThrows(IllegalArgumentException.class, () -> CardSurface.NONE.withFrost(2));
    }

    @Test
    void aPremiumCardsVideoIsPackedOnlyWithItsOverlayThere() {
        var look = new CardLook(0x102030, true, 1, 41, 0).premium(new CardPremium(43, 9));
        var videos = new CardInstance.Videos() {
            @Override
            public int slot(long video) {
                return video == 9 ? 3 : -1;
            }

            @Override
            public float amount(long video) {
                return 0.5f;
            }
        };
        var card = new CardInstance(Mat4.identity(), look, 0, 0);

        assertEquals(List.of(7f, 3f, 0.5f, 1f), premium(CardInstance.pack(List.of(card), key -> (int) key - 36, videos)));
        assertEquals(List.of(-1f, -1f, 0f, 1f), premium(CardInstance.pack(List.of(card), key -> key == 43 ? -1 : 0, videos)),
                "no overlay layer yet: the still, its border foil");
        assertEquals(List.of(-1f, -1f, 0f, 1f), premium(CardInstance.pack(List.of(card), key -> 5, CardInstance.Videos.NONE)),
                "no slot: the still, its border foil");
        var plain = new CardInstance(Mat4.identity(), new CardLook(0x102030, true, 1, 41, 0), 0, 0);
        assertEquals(List.of(-1f, -1f, 0f, 0f), premium(CardInstance.pack(List.of(plain), key -> 5, videos)));
    }

    @Test
    void anOverlayAndAVideoGoTogether() {
        assertThrows(IllegalArgumentException.class, () -> new CardPremium(43, CardPremium.NO_VIDEO));
        assertThrows(IllegalArgumentException.class, () -> new CardPremium(CardLook.NO_FACE, 9));
        var look = new CardLook(0x102030, false, 1).premium(new CardPremium(43, 9));
        assertEquals(look.premium(), look.marks(CardMarks.PLAIN).premium(), "marks keep the video");
    }

    private static List<Float> premium(ByteBuffer packed) {
        packed.position(128);
        return List.of(packed.getFloat(), packed.getFloat(), packed.getFloat(), packed.getFloat());
    }
}
