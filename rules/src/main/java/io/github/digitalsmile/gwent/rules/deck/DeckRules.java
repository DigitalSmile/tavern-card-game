package io.github.digitalsmile.gwent.rules.deck;

import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.util.Objects;

/// The deck building rules one entrant's deck is checked against (game-flow 3.2 and 4.4, ADR 0180): how it
/// may mix factions, and its Provision allowance. The provision limit is the allowance plus the leader
/// ability's bonus; outside a Modern Run everyone's allowance is the rule set's base `S`.
///
/// @param offFaction how the deck may mix factions
/// @param allowance  the entrant's Provision allowance, before the leader bonus
public record DeckRules(OffFaction offFaction, int allowance) {

    public DeckRules {
        Objects.requireNonNull(offFaction, "offFaction");
        if (allowance <= 0) {
            throw new IllegalArgumentException("a Provision allowance of " + allowance);
        }
    }

    /// Classic's, and every deck's before Modern: one faction plus Neutral, at `rules`' base.
    public static DeckRules classic(RuleSet rules) {
        return new DeckRules(OffFaction.NONE, rules.baseProvisions());
    }

    /// Modern's outside a Run: any mix of factions, at `rules`' base (game-flow 4.4: "Outside a Run … everyone
    /// plays at `S`").
    public static DeckRules modern(RuleSet rules) {
        return new DeckRules(OffFaction.FREE, rules.baseProvisions());
    }

    /// These rules with the allowance `value`.
    public DeckRules withAllowance(int value) {
        return new DeckRules(offFaction, value);
    }
}
