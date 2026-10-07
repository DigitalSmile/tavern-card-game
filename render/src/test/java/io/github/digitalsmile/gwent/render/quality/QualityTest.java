package io.github.digitalsmile.gwent.render.quality;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QualityTest {

    @Test
    void theTiersSwitchTheFeaturesOfTheDesignSystem() {
        var low = Quality.of(Tier.LOW);
        assertEquals(1, low.samples(), "no MSAA on Low");
        assertEquals(1024, low.shadowSize());
        assertFalse(low.bloom(), "no bloom on Low");
        var medium = Quality.of(Tier.MEDIUM);
        assertEquals(4, medium.samples());
        assertEquals(Quality.SHADOW_SIZE, medium.shadowSize());
        assertTrue(medium.bloom());
        var high = Quality.of(Tier.HIGH);
        assertEquals(4096, high.shadowSize(), "4096² shadows on High");
        assertTrue(high.bloom());
        assertEquals(medium, Quality.standard());
        assertEquals(1, medium.particleShare());
        assertEquals(0.25f, low.particleShare(), "a quarter of the particles on Low");
        assertFalse(low.lights(), "no point lights on Low");
        assertTrue(medium.lights());
        assertFalse(medium.distortion(), "distortion is High's");
        assertTrue(high.distortion());
        assertTrue(Quality.standard().withDistortion(true).distortion());
        assertFalse(Quality.standard().withLights(false).lights());
        assertFalse(low.depthOfField(), "Low dims the board without blurring it");
        assertTrue(medium.depthOfField());
        assertTrue(high.depthOfField());
        assertFalse(medium.chromatic(), "chromatic impulses are High's");
        assertTrue(high.chromatic());
        assertTrue(Quality.of(Tier.LOW).withDepthOfField(true).depthOfField());
        assertTrue(Quality.standard().withChromatic(true).chromatic());
        assertEquals(2, low.videos(), "premium on Low: the hovered card and one more");
        assertEquals(8, medium.videos());
        assertEquals(Quality.VIDEOS, high.videos());
        assertEquals(3, Quality.standard().withVideos(3).videos());
        assertThrows(IllegalArgumentException.class, () -> Quality.standard().withVideos(Quality.VIDEOS + 1));
    }

    @Test
    void eachFeatureIsAlsoSwitchedAlone() {
        var quality = Quality.of(Tier.HIGH).withSamples(8).withBloom(false);
        assertEquals(Tier.HIGH, quality.tier());
        assertEquals(8, quality.samples());
        assertEquals(4096, quality.shadowSize());
        assertFalse(quality.bloom());
    }

    @Test
    void tiersParseInAnyCase() {
        assertEquals(Tier.LOW, Tier.parse("low"));
        assertEquals(Tier.MEDIUM, Tier.parse(" Medium "));
        assertEquals(Tier.HIGH, Tier.parse("HIGH"));
        assertEquals(Quality.of(Tier.HIGH), Quality.parse("high"));
        for (var tier : Tier.values()) {
            assertEquals(tier, Tier.parse(tier.word()));
        }
        assertThrows(IllegalArgumentException.class, () -> Tier.parse("ultra"));
    }

    @Test
    void badFeaturesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Quality.standard().withSamples(3));
        assertThrows(IllegalArgumentException.class, () -> new Quality(Tier.LOW, 1, 1000, false, 1024, false, false, false, false, 2));
        assertThrows(IllegalArgumentException.class, () -> new Quality(Tier.LOW, 1, 128, false, 1024, false, false, false, false, 2));
        assertThrows(IllegalArgumentException.class, () -> new Quality(Tier.LOW, 1, 1024, false, 10, false, false, false, false, 2));
    }
}
