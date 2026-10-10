package io.github.digitalsmile.gwent.roster.build;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;

/// How each Tier's Deck builder builds (game-flow 2.3 and 3.3, ADR 0181): whether it builds at all, how much
/// the Character's taste weighs against the ratings, and how large its Unbound pool is.
public enum DeckBuilding {
    /// T1: never rebuilds, plays its Predefined deck.
    T1(false, 0, 4),
    T2(true, 1.0, 8),
    T3(true, 0.6, 12),
    T4(true, 0.3, 16),
    /// T5: no deck of its own; it mirrors the player.
    T5(false, 0, 0);

    /// What a taste weight of 1 is worth in rating points: the ratings span about ±20 for most cards.
    public static final double TASTE_SCALE = 20;

    private final boolean builds;
    private final double mu;
    private final int pool;

    DeckBuilding(boolean builds, double mu, int pool) {
        this.builds = builds;
        this.mu = mu;
        this.pool = pool;
    }

    /// The building of `tier`.
    public static DeckBuilding of(StrengthTier tier) {
        return valueOf(tier.name());
    }

    /// Whether the Tier's Characters build their decks; a T1 plays its Predefined deck.
    public boolean builds() {
        return builds;
    }

    /// `μ`: falls with Tier, so a T2 deck stays close to its archetype and a T4 deck mixes more freely.
    public double mu() {
        return mu;
    }

    /// The Unbound pool's size at the start of a Run.
    public int pool() {
        return pool;
    }
}
