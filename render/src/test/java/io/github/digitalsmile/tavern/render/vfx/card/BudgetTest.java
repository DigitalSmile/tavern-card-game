package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Bursts;
import io.github.digitalsmile.tavern.render.vfx.DecalKind;
import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.EffectLibrary;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BudgetTest {

    private static final Vec3 WHITE = new Vec3(1, 1, 1);

    @Test
    void theClassEffectsKeepToEveryBudget() {
        for (var kind : EffectClass.values()) {
            assertEquals(List.of(), Budget.GOLD.check(EffectLibrary.of(kind, Flavor.FIRE, true)), kind.name());
        }
    }

    @Test
    void eachLimitIsReportedAndMarksOnTheTableDoNotCount() {
        var marked = new Effect(EffectClass.DESTROY, Flavor.FIRE, List.of(new Layer.Decal(DecalKind.SCORCH, 1, 0, 8),
                new Layer.Shake(0.01f, 0, 1.1)));
        assertEquals(List.of(), Budget.BRONZE.check(marked), "the scorch's 8 s block nothing");
        assertEquals(1.1, Budget.time(marked), 1e-9);
        var long_ = new Effect(EffectClass.DEPLOY, Flavor.FIRE, List.of(new Layer.Shake(0.01f, 0, 1.5)));
        assertEquals(1, Budget.BRONZE.check(long_).size());
        assertEquals(List.of(), Budget.GOLD.check(long_), "a gold card has 2 s");
        assertTrue(Budget.LEADER.seconds() > Budget.GOLD.seconds());
        var heavy = new Effect(EffectClass.DEPLOY, Flavor.FIRE, List.of(
                new Layer.Burst(Bursts.motes(WHITE, 1500, Bursts.deployDust(false).life()), 0, 0),
                new Layer.Burst(Bursts.sparks(WHITE, 600), 0, 0),
                new Layer.Light(WHITE, 1, 0, 0, 0.2), new Layer.Light(WHITE, 1, 0, 0, 0.2), new Layer.Light(WHITE, 1, 0, 0, 0.2),
                new Layer.Ripple(0.01f, 1, 0, 0.3), new Layer.Ripple(0.01f, 1, 0, 0.3)));
        assertEquals(3, Budget.GOLD.check(heavy).size(), "particles, lights and distortion: " + Budget.GOLD.check(heavy));
    }
}
