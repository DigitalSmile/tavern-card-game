package io.github.digitalsmile.gwent.render.particle;

import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;

/// The bursts the board makes so far (ADR 0061). The VFX library's effect classes (design system
/// 6.2) will be made of emitters like these.
public final class Bursts {

    /// The deploy impact's dust (design system 6.2): kicked out from under a card's edges as it
    /// lands, low and slow, settling back. Lit like the table, partly covering it.
    private static final Emitter DEPLOY_DUST = new Emitter(EmitterShape.FRAME, CardMesh.WIDTH, CardMesh.HEIGHT, 48,
            Range.of(0.45f, 0.9f), Range.of(0.35f, 0.9f), Range.of(0.05f, 0.35f), 0.08f, 0.9f, 3.0f,
            Range.of(0.05f, 0.11f), 2.6f, new Vec3(0.36f, 0.30f, 0.22f), 0.45f);

    private Bursts() {
    }

    /// The dust of a card landing on a row; a gold card kicks up more of it, as its shake is
    /// stronger (bronze 0.01 wu, gold 0.025 wu).
    public static Emitter deployDust(boolean gold) {
        return gold ? DEPLOY_DUST.withCount(80) : DEPLOY_DUST;
    }
}
