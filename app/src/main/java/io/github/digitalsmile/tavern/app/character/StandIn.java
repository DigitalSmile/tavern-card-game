package io.github.digitalsmile.tavern.app.character;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;

/// The Character who sits across the table for a plain AI (ADR 0162): free play's Tiers and the
/// autoplay have no Character, yet every match shows one, its avatar and its voice. The AI still plays
/// as its Tier; the Character is its face. One of the roster's Characters of the opponent deck's
/// faction, every Character when none plays it (Neutral), picked by the match's seed.
public final class StandIn {

    private StandIn() {
    }

    /// The Character standing in for an AI playing `faction` in the match of `seed`; empty for an
    /// empty roster.
    public static Optional<CharacterProfile> of(Roster roster, Faction faction, long seed) {
        Objects.requireNonNull(roster, "roster");
        Objects.requireNonNull(faction, "faction");
        var candidates = roster.of(faction);
        if (candidates.isEmpty()) {
            candidates = roster.all();
        }
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(candidates.get(new SplittableRandom(seed).nextInt(candidates.size())));
    }
}
