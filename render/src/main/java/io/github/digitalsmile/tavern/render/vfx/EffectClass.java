package io.github.digitalsmile.tavern.render.vfx;

/// The effect classes of design system 6.2 that the board plays (ADR 0063): the fallback look of
/// every card's moment, until a card has an entry of its own (design system 6.5).
public enum EffectClass {
    /// A card lands on a row: dust from under its edges, the table shaken by its colour, a gold
    /// card's foil swept.
    DEPLOY,
    /// Sparks at the target, a hit flash in the damage colour, the card jolted.
    DAMAGE,
    /// Motes rising over the card, a sweep up it in the boost colour.
    BOOST,
    /// As a boost, white-green and slower.
    HEAL,
    /// A steel shimmer over the card.
    ARMOR_GAIN,
    /// Steel shards and a metallic burst; the card jolted.
    ARMOR_BREAK,
    /// An ember dissolve from the edges, embers and ash rising.
    DESTROY,
    /// A white dissolve, no trail.
    BANISH,
    /// A card forms out of light: a reverse dissolve and a flash.
    SPAWN,
    /// A card arrives from the deck and lands lighter than a deploy.
    SUMMON,
    /// A card comes back from the graveyard: a ghost-green reverse dissolve and motes.
    RESURRECT,
    /// A card slides between rows: dust where it arrives.
    MOVE,
    /// A card pulled across the centre line to the other side: a trail behind it, the board's light
    /// flickering (ADR 0064).
    SEIZE,
    /// A pulse ring from the card whose Order is used.
    ORDER,
    /// A card becomes another: a flash.
    TRANSFORM,
    /// A leader's ability (ADR 0067): a flare from the leader's slot, the screen's vignette pulsing
    /// and its colours split for a moment.
    LEADER,
    /// A Shield raised (ADR 0068; design system 6.3): a golden sweep and flash.
    SHIELD,
    /// A Shield taking a hit: it flashes and shatters into golden shards.
    SHIELD_BREAK,
    /// Lock's chains snapping across the card: a steel flash, a jolt, a few shards.
    LOCK,
    /// Poison taking hold: a green flash and bubbles rising.
    POISON,
    /// A Bleeding tick: red droplets falling off the card.
    BLEEDING,
    /// A Vitality tick: a green pulse.
    VITALITY,
    /// A Veil drawn over the card: a violet sweep.
    VEIL,
    /// A special card resolving (ADR 0070): a flash and a glow of its flavor, a light.
    CAST,
    /// A unit's Deathwish firing as it goes (ADR 0070): wisps of its flavor rising, a glow.
    DEATHWISH,
    /// A passive ability acting on its own, at a turn's end or start or a Timer (ADR 0070): a
    /// short pulse of its flavor and a small ring.
    TICK
}
