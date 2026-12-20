package io.github.digitalsmile.tavern.profile.record;

import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;

/// One Match the player played in a Tournament Run, as its ladders count it once the Run ends (game-flow
/// 4.1: "A finished Run adds its Score to the ladder of its Mode", ADR 0168).
///
/// @param faction the faction of the player's deck
/// @param points  the Match's Score
/// @param won     whether the player won it
public record RunMatch(Faction faction, int points, boolean won) {

    public RunMatch {
        Objects.requireNonNull(faction, "faction");
        if (points < 0) {
            throw new IllegalArgumentException("negative points: " + points);
        }
    }
}
