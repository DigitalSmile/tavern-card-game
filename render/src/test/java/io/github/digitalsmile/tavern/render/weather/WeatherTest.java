package io.github.digitalsmile.tavern.render.weather;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeatherTest {

    @Test
    void everyWeatherHasAPresetAndItsOwnCode() {
        var codes = new HashSet<Integer>();
        for (var weather : Weather.values()) {
            assertTrue(codes.add(weather.code()), weather + "'s code");
            assertTrue(weather.code() >= 1 && weather.code() <= 7, "the shaders' codes run 1 to 7");
            assertSame(weather.preset(), weather.preset(), "made once");
        }
    }

    @Test
    void thePresetsFollowTheDesign() {
        assertTrue(Weather.FROST.preset().frost() > 0.5f, "frost on cards");
        for (var weather : Weather.values()) {
            if (weather != Weather.FROST) {
                assertEquals(0, weather.preset().frost(), weather + " lays no frost");
            }
        }
        assertTrue(Weather.FOG.preset().density() > Weather.RAIN.preset().density(), "fog is the thick one");
        assertTrue(Weather.FOG.preset().fall().isEmpty(), "fog has no particles");
        assertTrue(Weather.RAIN.preset().fall().orElseThrow().stretch() > 0, "rain falls in streaks");
        assertTrue(Weather.STORM.preset().flicker() && Weather.STORM.preset().lit(), "lightning flashes with a light");
        assertFalse(Weather.RAIN.preset().lit(), "rain has no light of its own");
        assertTrue(Weather.CATACLYSM.preset().light().x() > Weather.CATACLYSM.preset().light().z() * 5, "a red light");
        assertTrue(Weather.DRAGONS_DREAM.preset().strike().count() >= 100, "an ignition burst");
        assertTrue(Weather.BLOOD_MOON.preset().light().x() > Weather.BLOOD_MOON.preset().light().y() * 5, "a red moon");
        assertTrue(Weather.BLOOD_MOON.preset().glow() > Weather.CATACLYSM.preset().glow(), "its volume glows");
        assertTrue(Weather.DRAGONS_DREAM.preset().fall().orElseThrow().rise().min() > 0, "its gas rises");
    }
}
