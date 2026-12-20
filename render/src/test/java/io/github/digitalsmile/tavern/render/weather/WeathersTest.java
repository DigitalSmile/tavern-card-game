package io.github.digitalsmile.tavern.render.weather;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeathersTest {

    @Test
    void aWeatherFadesInAndOut() {
        var weathers = new Weathers();
        assertTrue(weathers.set(Map.of(Lane.PLAYER_MELEE, Weather.FOG), 10));
        assertFalse(weathers.set(Map.of(Lane.PLAYER_MELEE, Weather.FOG), 11), "no change");
        assertEquals(Optional.of(Weather.FOG), weathers.of(Lane.PLAYER_MELEE));
        assertEquals(0.5f, weathers.volumes(10 + Weathers.FADE / 2).getFirst().amount(), 1e-5);
        assertEquals(1, weathers.volumes(20).getFirst().amount(), 1e-6);
        assertTrue(weathers.set(Map.of(), 30));
        assertEquals(Optional.empty(), weathers.of(Lane.PLAYER_MELEE));
        assertEquals(0.5f, weathers.volumes(30 + Weathers.FADE / 2).getFirst().amount(), 1e-5, "fading out");
        assertTrue(weathers.volumes(30 + Weathers.FADE).isEmpty());
        weathers.set(Map.of(), 31);
        assertTrue(weathers.volumes(30.1).isEmpty(), "gone once faded");
    }

    @Test
    void anotherWeatherOnTheRowCrossFades() {
        var weathers = new Weathers();
        weathers.set(Map.of(Lane.OPPONENT_RANGED, Weather.RAIN), 0);
        weathers.set(Map.of(Lane.OPPONENT_RANGED, Weather.STORM), 5);
        var volumes = weathers.volumes(5 + Weathers.FADE / 4);
        assertEquals(List.of(Weather.RAIN, Weather.STORM), volumes.stream().map(RowVolume::weather).toList());
        assertEquals(Weather.STORM.code(), weathers.ground(5 + Weathers.FADE * 0.75)[0], "the stronger one's ground");
        assertEquals(Weather.RAIN.code(), weathers.ground(5 + Weathers.FADE * 0.25)[0]);
    }

    @Test
    void theGroundListsEveryRowWithItsZ() {
        var weathers = new Weathers();
        weathers.set(Map.of(Lane.PLAYER_RANGED, Weather.FROST), 0);
        var ground = weathers.ground(2);
        assertEquals(Weathers.GROUND_FLOATS, ground.length);
        for (int i = 0; i < Weathers.ROWS.size(); i++) {
            assertEquals(BoardLayout.laneZ(Weathers.ROWS.get(i)), ground[4 * i + 3]);
        }
        assertEquals(0, ground[0], "no weather on the opponent's ranged row");
        assertEquals(Weather.FROST.code(), ground[12]);
        assertEquals(1, ground[13]);
        assertEquals(2, ground[14], "its age");
    }

    @Test
    void particlesFallEverySoOftenThinnedWhileFadingAndWithoutABacklog() {
        var weathers = new Weathers();
        weathers.set(Map.of(Lane.PLAYER_MELEE, Weather.RAIN), 0);
        var every = Weather.RAIN.preset().every();
        var full = Weather.RAIN.preset().fall().orElseThrow().count();
        assertTrue(weathers.due(0).isEmpty(), "nothing at its very start");
        var early = weathers.due(every);
        assertEquals(1, early.size());
        assertTrue(early.getFirst().emitter().count() < full, "thinned while fading in");
        assertTrue(early.getFirst().origin().y() > 1, "rain starts over the row");
        assertEquals(BoardLayout.laneZ(Lane.PLAYER_MELEE), early.getFirst().origin().z());
        var later = weathers.due(1);
        assertTrue(later.size() >= 7, "every " + every + " s: " + later.size());
        assertEquals(full, later.getLast().emitter().count());
        assertTrue(weathers.due(1).isEmpty(), "taken out");
        assertTrue(weathers.due(100).size() <= (int) Math.ceil(Weathers.BACKLOG / every) + 1, "no catching up");
    }

    @Test
    void aGasRisesFromItsRow() {
        var weathers = new Weathers();
        weathers.set(Map.of(Lane.OPPONENT_MELEE, Weather.DRAGONS_DREAM), 0);
        var bursts = weathers.due(2);
        assertFalse(bursts.isEmpty());
        assertTrue(bursts.getFirst().origin().y() < 0.1f);
    }

    @Test
    void aStrikeBurstsOverItsRowAndFlashesItsLight() {
        var weathers = new Weathers();
        weathers.strike(Lane.PLAYER_RANGED, Weather.DRAGONS_DREAM, 5);
        var due = weathers.due(5);
        assertEquals(1, due.size());
        assertEquals(Weather.DRAGONS_DREAM.preset().strike(), due.getFirst().emitter());
        var lights = weathers.lights(5);
        assertEquals(1, lights.size(), "the ignition's light, though the dream has run out");
        assertTrue(lights.getFirst().brightness() > 0);
        assertTrue(weathers.lights(5 + Weathers.STRIKE).isEmpty(), "over");
    }

    @Test
    void litWeathersLightTheirRowsAndStormsFlicker() {
        var weathers = new Weathers();
        weathers.set(Map.of(Lane.PLAYER_MELEE, Weather.CATACLYSM, Lane.OPPONENT_MELEE, Weather.STORM,
                Lane.PLAYER_RANGED, Weather.RAIN), 0);
        var steady = weathers.lights(2).stream().filter(light -> light.position().z() > 0).toList();
        assertEquals(1, steady.size(), "the cataclysm's; rain has none");
        float flashes = 0;
        int dark = 0;
        for (double t = 1; t < 20; t += 0.01) {
            var storm = weathers.lights(t).stream().filter(light -> light.position().z() < 0).toList();
            if (storm.isEmpty()) {
                dark++;
            } else {
                flashes = Math.max(flashes, storm.getFirst().brightness());
            }
        }
        assertTrue(flashes > 0 && dark > 1000, "lightning comes and goes: " + dark + " dark steps");
    }

    @Test
    void lightningIsAFlashInEachPeriod() {
        int lit = 0;
        for (double t = 0; t < Weathers.LIGHTNING_PERIOD * 10; t += 0.005) {
            if (Weathers.lightning(t, 42) > 0) {
                lit++;
            }
        }
        double share = lit * 0.005 / (Weathers.LIGHTNING_PERIOD * 10);
        assertTrue(share > 0.05 && share < 0.1, "about one flash of " + Weathers.FLASH + " s a period: " + share);
        assertEquals(Weathers.lightning(7.3, 42), Weathers.lightning(7.3, 42), "the same every time");
        assertEquals(0, Weathers.lightning(-1, 42));
    }

    @Test
    void frostLiesOnTheCardsOfItsRowOnly() {
        var weathers = new Weathers();
        weathers.set(Map.of(Lane.PLAYER_MELEE, Weather.FROST, Lane.PLAYER_RANGED, Weather.FOG), 0);
        assertEquals(Weather.FROST.preset().frost(), weathers.frost(Lane.PLAYER_MELEE, 5), 1e-6);
        assertEquals(0, weathers.frost(Lane.PLAYER_RANGED, 5));
        assertEquals(0, weathers.frost(Lane.OPPONENT_MELEE, 5));
        weathers.clear();
        assertEquals(0, weathers.frost(Lane.PLAYER_MELEE, 5));
        assertTrue(weathers.volumes(5).isEmpty());
    }

    @Test
    void aVolumeIsLaidOutForItsShader() {
        var volume = new RowVolume(Lane.OPPONENT_RANGED, Weather.FOG, 0.5f, 2, 0.25f);
        var out = ByteBuffer.allocate(RowVolume.STRIDE);
        volume.put(out, 2);
        out.flip();
        assertEquals(0, out.getFloat());
        assertEquals(BoardLayout.laneZ(Lane.OPPONENT_RANGED), out.getFloat());
        assertEquals(BoardLayout.ROW_HALF_WIDTH + RowVolume.MARGIN_X, out.getFloat());
        assertEquals(BoardLayout.ROW_HALF_DEPTH + RowVolume.MARGIN_Z, out.getFloat());
        assertEquals(2, out.getFloat(), "its layer");
        assertEquals(Weather.FOG.code(), out.getFloat());
        assertEquals(0.5f, out.getFloat());
        assertEquals(2, out.getFloat());
        out.position(44);
        assertEquals(Weather.FOG.preset().density(), out.getFloat());
        assertEquals(Weather.FOG.preset().glow(), out.getFloat());
        assertEquals(0.25f, out.getFloat(), "its flash");
        assertThrows(IllegalArgumentException.class, () -> new RowVolume(Lane.PLAYER_HAND, Weather.FOG, 1, 0, 0));
    }
}
