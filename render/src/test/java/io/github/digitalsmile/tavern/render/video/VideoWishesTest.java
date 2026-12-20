package io.github.digitalsmile.tavern.render.video;

import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.card.CardPremium;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VideoWishesTest {

    private static final CardLook PREMIUM = new CardLook(0x102030, true, 1, 41, 0).premium(new CardPremium(43, 9));
    private static final CardLook OTHER = new CardLook(0x102030, true, 1, 51, 0).premium(new CardPremium(53, 11));

    @Test
    void oneWishPerVideoAtItsNearestCopyFocusedWhenAnyCopyIs() {
        var far = new CardInstance(Mat4.translation(0, 0, -10), PREMIUM, 0, 0);
        var near = new CardInstance(Mat4.translation(0, 0, -4), PREMIUM, 0.9f, 0);
        var plain = new CardInstance(Mat4.identity(), new CardLook(0x102030, false, 2), 1, 0);
        var other = new CardInstance(Mat4.translation(3, 0, 0), OTHER, 0, 0);

        var wishes = VideoWishes.of(List.of(far, plain, near, other), Vec3.ZERO);

        assertEquals(List.of(new VideoWish(9, true, false, 4), new VideoWish(11, false, false, 3)), wishes);
    }

    @Test
    void anEffectOnACardFocusesItAndFrostDoesNot() {
        var struck = new CardSurface(Vec3.ZERO, 0.8f, 0, 0, -1, Vec3.ZERO);
        var frosted = CardSurface.NONE.withFrost(1);

        assertEquals(true, VideoWishes.of(List.of(new CardInstance(Mat4.identity(), PREMIUM, 0, 0, 0, struck)),
                Vec3.ZERO).getFirst().focused());
        assertEquals(false, VideoWishes.of(List.of(new CardInstance(Mat4.identity(), PREMIUM, 0, 0, 0, frosted)),
                Vec3.ZERO).getFirst().focused());
    }

    @Test
    void aWishNamesAVideoAndMergesOnlyItsOwn() {
        assertThrows(IllegalArgumentException.class, () -> new VideoWish(0, false, false, 1));
        assertThrows(IllegalArgumentException.class, () -> new VideoWish(9, false, false, -1));
        assertThrows(IllegalArgumentException.class, () -> new VideoWish(9, false, false, 1).merge(new VideoWish(11, false, false, 1)));
    }
}
