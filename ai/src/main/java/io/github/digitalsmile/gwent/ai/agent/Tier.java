package io.github.digitalsmile.gwent.ai.agent;

import io.github.digitalsmile.gwent.rules.engine.Engine;

import java.util.Locale;

/// AI tiers of plan section 7 that exist so far.
public enum Tier implements AgentFactory {
    /// Random legal actions ([RandomAgent]).
    RANDOM,
    /// One-turn lookahead with rule-based pass and mulligan ([LookaheadAgent]).
    LOOKAHEAD;

    /// A new agent of this tier for a match run by `engine`.
    @Override
    public Agent create(Engine engine, long seed) {
        return switch (this) {
            case RANDOM -> new RandomAgent(seed);
            case LOOKAHEAD -> new LookaheadAgent(engine, seed);
        };
    }

    /// The plan's tier number: 0 or 1.
    public int number() {
        return ordinal();
    }

    /// `random`/`0` or `lookahead`/`1`, case-insensitive.
    public static Tier parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "0", "random" -> RANDOM;
            case "1", "lookahead" -> LOOKAHEAD;
            default -> throw new IllegalArgumentException("unknown AI tier '" + text + "' (random|0, lookahead|1)");
        };
    }
}
