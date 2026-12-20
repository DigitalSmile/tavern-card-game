package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.EnumMap;
import java.util.Map;

/// The Provision allowance's numbers (game-flow 4.4, ADR 0183): where each entrant starts, what a Series and a
/// Cup won add, and the ceiling. The allowance lasts for the Run and never falls.
///
/// @param person     a person's starting allowance: `S − 20`
/// @param characters a Character's by Tier, T1 to T4: `S − 20`, `S − 12`, `S − 5`, `S`; a T5 starts at the
///                   player's
/// @param perSeries  what each Series won adds: 2
/// @param perCup     what winning a Cup adds besides: 4
/// @param ceiling    the most it grows to: `S + 10`
public record AllowanceRules(int person, Map<StrengthTier, Integer> characters, int perSeries, int perCup,
                             int ceiling) {

    public AllowanceRules {
        characters = Map.copyOf(new EnumMap<>(characters));
        for (var tier : StrengthTier.values()) {
            if (tier != StrengthTier.T5 && !characters.containsKey(tier)) {
                throw new IllegalArgumentException("no starting allowance for " + tier);
            }
        }
        if (perSeries < 0 || perCup < 0) {
            throw new IllegalArgumentException("an allowance never falls");
        }
    }

    /// Game-flow 4.4's, from the base `S` of `rules`.
    public static AllowanceRules standard(RuleSet rules) {
        int s = rules.baseProvisions();
        return new AllowanceRules(s - 20, Map.of(StrengthTier.T1, s - 20, StrengthTier.T2, s - 12,
                StrengthTier.T3, s - 5, StrengthTier.T4, s), 2, 4, s + 10);
    }

    /// Where a Character of `tier` starts, the player's allowance being `player`.
    public int start(StrengthTier tier, int player) {
        return tier == StrengthTier.T5 ? player : characters.get(tier);
    }

    /// `allowance` after `seriesWon` Series won and, when `cupWon`, a Cup: up to the ceiling, never down.
    public int grown(int allowance, int seriesWon, boolean cupWon) {
        int raised = allowance + perSeries * seriesWon + (cupWon ? perCup : 0);
        return Math.max(allowance, Math.min(ceiling, raised));
    }
}
