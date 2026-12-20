package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;

/// How each Tier's Deck builder builds (game-flow 2.3 and 3.3, ADR 0181): whether it builds at all, how much
/// the Character's taste weighs against the ratings, how large its Unbound pool is, and how many swaps its
/// search pass tries and tech slots it fills (ADR 0187).
public enum DeckBuilding {
    /// T1: never rebuilds, plays its Predefined deck.
    T1(false, 0, 4, 0, 0),
    /// T2: the greedy pass alone.
    T2(true, 1.0, 8, 0, 0),
    /// T3: "Greedy + search, 20 candidates".
    T3(true, 0.6, 12, 20, 0),
    /// T4: "Greedy + search, 60 candidates, tech slots".
    T4(true, 0.3, 16, 60, 3),
    /// T5: no deck of its own; it mirrors the player.
    T5(false, 0, 0, 0, 0);

    /// What a taste weight of 1 is worth in rating points: the ratings span about ±20 for most cards.
    public static final double TASTE_SCALE = 20;

    private final boolean builds;
    private final double mu;
    private final int pool;
    private final int candidates;
    private final int techSlots;

    DeckBuilding(boolean builds, double mu, int pool, int candidates, int techSlots) {
        this.builds = builds;
        this.mu = mu;
        this.pool = pool;
        this.candidates = candidates;
        this.techSlots = techSlots;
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

    /// The swaps the search pass tries; 0 for a Tier without one (game-flow 3.3: "T3 and up").
    public int candidates() {
        return candidates;
    }

    /// The cards at most chosen against the player's known deck (game-flow 3.3: "Up to three cards", T4).
    public int techSlots() {
        return techSlots;
    }
}
