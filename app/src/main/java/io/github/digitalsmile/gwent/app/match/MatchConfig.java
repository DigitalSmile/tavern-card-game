package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.Tier;

import java.util.Objects;

/// How a match on the board is set up (ADR 0043): the seeds and the opponent, a tier or a Character
/// (ADR 0099).
///
/// @param matchSeed seed of the match PRNG: shuffles, coin flip, random effects
/// @param agentSeed seed of the opponent's own PRNG
/// @param opponent  who plays the opponent's Seat
/// @param autoplay  whether an agent of the same kind plays the human's Seat too
public record MatchConfig(long matchSeed, long agentSeed, Opponent opponent, boolean autoplay) {

    public MatchConfig {
        Objects.requireNonNull(opponent, "opponent");
    }

    /// A match against [Tier#LOOKAHEAD] whose agent seed follows from the match seed, as the console
    /// derives it; [#withOpponent] puts another opponent in its place.
    public static MatchConfig tier1(long matchSeed) {
        return new MatchConfig(matchSeed, matchSeed * 0x9E3779B97F4A7C15L + 1, Opponent.of(Tier.LOOKAHEAD), false);
    }

    public MatchConfig withOpponent(Opponent value) {
        return new MatchConfig(matchSeed, agentSeed, value, autoplay);
    }

    public MatchConfig withTier(Tier value) {
        return withOpponent(Opponent.of(value));
    }

    public MatchConfig withAutoplay(boolean value) {
        return new MatchConfig(matchSeed, agentSeed, opponent, value);
    }
}
