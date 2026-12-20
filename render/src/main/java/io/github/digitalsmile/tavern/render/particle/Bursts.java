package io.github.digitalsmile.tavern.render.particle;

import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.math.Vec3;

/// The emitters the board's effects are made of (ADR 0061, ADR 0063): the VFX library's effect
/// classes (design system 6.2) compose them with card-surface tracks and shakes. Additive ones have
/// an opacity of 0; dust and ash cover.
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

    /// A lighter puff of the same dust: a summoned card landing, a card arriving on another row.
    public static Emitter lightDust() {
        return DEPLOY_DUST.withCount(22);
    }

    /// Hot sparks thrown up and out from a point, falling fast: a hit.
    public static Emitter sparks(Vec3 colour, int count) {
        return new Emitter(EmitterShape.POINT, 0, 0, count, Range.of(0.25f, 0.5f), Range.of(0.6f, 1.6f),
                Range.of(0.4f, 1.4f), 0.3f, 3.5f, 2.0f, Range.of(0.025f, 0.05f), 0.4f, colour, 0);
    }

    /// Motes rising slowly over a card's face, buoyant: a boost, a heal, a card formed.
    public static Emitter motes(Vec3 colour, int count, Range life) {
        return new Emitter(EmitterShape.DISC, CardMesh.WIDTH, CardMesh.HEIGHT, count, life, Range.of(0, 0.05f),
                Range.of(0.25f, 0.55f), 0.05f, -0.2f, 0.5f, Range.of(0.04f, 0.08f), 0.5f, colour, 0);
    }

    /// Embers rising from a card's edges as it burns away: a destroy.
    public static Emitter embers(int count) {
        return new Emitter(EmitterShape.FRAME, CardMesh.WIDTH, CardMesh.HEIGHT, count, Range.of(0.6f, 1.2f),
                Range.of(0.05f, 0.25f), Range.of(0.3f, 0.9f), 0.15f, -0.4f, 1.0f, Range.of(0.03f, 0.06f), 0.3f,
                new Vec3(3.0f, 1.1f, 0.25f), 0);
    }

    /// Dark ash drifting up from a card's edges, growing and covering: a destroy.
    public static Emitter ash(int count) {
        return new Emitter(EmitterShape.FRAME, CardMesh.WIDTH, CardMesh.HEIGHT, count, Range.of(0.8f, 1.4f),
                Range.of(0.05f, 0.2f), Range.of(0.2f, 0.5f), 0.1f, -0.1f, 1.5f, Range.of(0.05f, 0.1f), 1.8f,
                new Vec3(0.08f, 0.07f, 0.06f), 0.6f);
    }

    /// A ring of light expanding from around a card over the table: an Order used.
    public static Emitter ring(Vec3 colour, int count) {
        return new Emitter(EmitterShape.RING, CardMesh.WIDTH * 0.8f, CardMesh.WIDTH * 0.8f, count, Range.of(0.35f, 0.45f),
                Range.of(1.2f, 1.4f), Range.of(0), 0, 0, 3.0f, Range.of(0.05f, 0.07f), 0.6f, colour, 0);
    }

    /// Steel shards thrown off a point, falling: armor broken.
    public static Emitter shards(int count) {
        return shards(new Vec3(1.6f, 1.7f, 1.9f), count);
    }

    /// Shards of `colour` thrown off a point, falling: armor broken, a Shield shattered (ADR 0068).
    public static Emitter shards(Vec3 colour, int count) {
        return new Emitter(EmitterShape.POINT, 0, 0, count, Range.of(0.35f, 0.6f), Range.of(0.8f, 1.8f),
                Range.of(0.5f, 1.2f), 0.3f, 4.0f, 1.0f, Range.of(0.03f, 0.05f), 0.5f, colour, 0.2f);
    }

    /// Droplets of `colour` running off a card's face and falling to the table, partly covering it:
    /// a Bleeding tick (ADR 0068; design system 6.3).
    public static Emitter droplets(Vec3 colour, int count) {
        return new Emitter(EmitterShape.DISC, CardMesh.WIDTH * 0.8f, CardMesh.HEIGHT * 0.8f, count,
                Range.of(0.45f, 0.75f), Range.of(0, 0.15f), Range.of(0.1f, 0.4f), 0.05f, 3.0f, 0.5f,
                Range.of(0.025f, 0.045f), 0.6f, colour, 0.7f);
    }
}
