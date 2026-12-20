package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Bursts;
import io.github.digitalsmile.tavern.render.vfx.Anchor;
import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectPlaybackTest {

    private static final Effect BURST = new Effect(EffectClass.DEPLOY, Flavor.PHYSICAL,
            List.of(new Layer.Burst(Bursts.deployDust(false), 0.1f, 0.5)));

    @Test
    void aBurstOverACardIsDueAtItsTimeWhereTheCardIsThen() {
        var playback = new EffectPlayback();
        playback.play(BURST, 7, VfxCue.NO_SOURCE, 1, 2);
        int[] asked = {0};
        var at = new Vec3(1, 0, 2);
        assertEquals(List.of(), playback.due(1.9, () -> {
            asked[0]++;
            return Map.of(7, CardPose.of(at, 0));
        }));
        assertEquals(0, asked[0], "where the cards are is not asked before a burst over one is due");
        var due = playback.due(2, () -> {
            asked[0]++;
            return Map.of(7, CardPose.of(at, 0));
        });
        assertEquals(1, asked[0]);
        assertEquals(1, due.size());
        assertTrue(due.getFirst().origin().near(at.plus(new Vec3(0, 0.1f, 0)), 1e-6f), due.toString());
        assertEquals(List.of(), playback.due(3, Map::of), "taken once");
    }

    @Test
    void aBurstOverACardNotThereIsDropped() {
        var playback = new EffectPlayback();
        playback.play(BURST, 7, VfxCue.NO_SOURCE, 0, 1);
        assertEquals(List.of(), playback.due(1, Map::of));
        assertEquals(List.of(), playback.due(2, () -> Map.of(7, CardPose.of(Vec3.ZERO, 0))), "dropped, not kept");
    }

    @Test
    void aSourceLayerWithoutASourceIsNotPlayedAndEachBurstHasItsOwnSeed() {
        var playback = new EffectPlayback();
        var onSource = new Effect(EffectClass.DAMAGE, Flavor.FIRE,
                List.of(new Layer.Burst(Bursts.deployDust(false), 0, 0, Anchor.SOURCE)));
        playback.play(onSource, 7, VfxCue.NO_SOURCE, 0, 1);
        assertEquals(List.of(), playback.due(1, () -> Map.of(7, CardPose.of(Vec3.ZERO, 0))));
        playback.emit(Bursts.deployDust(false), Vec3.ZERO, 0);
        playback.emit(Bursts.deployDust(false), Vec3.ZERO, 0);
        var due = playback.due(0, Map::of);
        assertEquals(2, due.size());
        assertNotEquals(due.get(0).seed(), due.get(1).seed());
    }

    @Test
    void clearingStopsTheShakeButKeepsTheFocus() {
        var playback = new EffectPlayback();
        playback.play(new Effect(EffectClass.DAMAGE, Flavor.PHYSICAL, List.of(new Layer.Shake(0.1f, 0, 1))), 1,
                VfxCue.NO_SOURCE, 0, 1);
        assertTrue(playback.focus(true, 0));
        assertNotEquals(Vec3.ZERO, playback.shake(0.5));
        playback.clear();
        assertEquals(Vec3.ZERO, playback.shake(0.5));
        assertTrue(playback.focus(1) > 0, "the focus stays");
    }
}
