package io.github.digitalsmile.tavern.ai.agent;

import io.github.digitalsmile.tavern.rules.engine.Engine;

import java.util.Locale;

/// The AI tiers of plan section 7 that free play's opponent bar and the command lines pick by name.
public enum Tier implements AgentFactory {
    /// Random legal actions ([RandomAgent]).
    RANDOM,
    /// One-turn lookahead with rule-based pass and mulligan ([LookaheadAgent]).
    LOOKAHEAD,
    /// The determinized tree search with its default budget ([SearchAgent], ADR 0103).
    SEARCH;

    /// A new agent of this tier for a match run by `engine`.
    @Override
    public Agent create(Engine engine, long seed) {
        return switch (this) {
            case RANDOM -> new RandomAgent(seed);
            case LOOKAHEAD -> new LookaheadAgent(engine, seed);
            case SEARCH -> new SearchAgent(engine, seed);
        };
    }

    /// The plan's tier number: 0, 1 or 2.
    public int number() {
        return ordinal();
    }

    /// `random`/`0`, `lookahead`/`1` or `search`/`2`, case-insensitive.
    public static Tier parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "0", "random" -> RANDOM;
            case "1", "lookahead" -> LOOKAHEAD;
            case "2", "search" -> SEARCH;
            default -> throw new IllegalArgumentException("unknown AI tier '" + text
                    + "' (random|0, lookahead|1, search|2)");
        };
    }
}
