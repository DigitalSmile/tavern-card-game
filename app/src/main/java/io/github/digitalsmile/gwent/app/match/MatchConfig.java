package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.Tier;

import java.util.Objects;

/// How a match on the board is set up (ADR 0043): the seeds and the opponent's tier. The decks are
/// the frozen starter decks (ADR 0013), Northern Realms for the player and Nilfgaard for the AI.
///
/// @param matchSeed seed of the match PRNG: shuffles, coin flip, random effects
/// @param agentSeed seed of the opponent's own PRNG
/// @param tier      the opponent's AI tier
/// @param autoplay  whether an agent of the same tier plays the human's seat too
public record MatchConfig(long matchSeed, long agentSeed, Tier tier, boolean autoplay) {

    public MatchConfig {
        Objects.requireNonNull(tier, "tier");
    }

    /// A tier 1 match whose agent seed follows from the match seed, as the console derives it.
    public static MatchConfig tier1(long matchSeed) {
        return new MatchConfig(matchSeed, matchSeed * 0x9E3779B97F4A7C15L + 1, Tier.LOOKAHEAD, false);
    }

    public MatchConfig withTier(Tier value) {
        return new MatchConfig(matchSeed, agentSeed, value, autoplay);
    }

    public MatchConfig withAutoplay(boolean value) {
        return new MatchConfig(matchSeed, agentSeed, tier, value);
    }
}
