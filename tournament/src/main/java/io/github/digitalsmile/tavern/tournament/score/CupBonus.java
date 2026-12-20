package io.github.digitalsmile.tavern.tournament.score;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;

import java.util.List;

/// The Cup bonus (game-flow 4.1): 500 × `T̄` for the winner, 200 × `T̄` for the finalist or runner-up,
/// 100 × `T̄` for a semi-finalist, `T̄` the mean `T` of the field's Characters.
public final class CupBonus {

    private CupBonus() {
    }

    /// The field's `T̄`.
    public static double meanTier(List<CharacterProfile> field) {
        if (field.isEmpty()) {
            throw new IllegalArgumentException("a field of no Characters");
        }
        return field.stream().mapToDouble(character -> character.tier().scoreFactor()).average().orElseThrow();
    }

    /// The bonus of `placing` in a field of `meanTier`.
    public static int points(Placing placing, double meanTier) {
        int base = switch (placing) {
            case WINNER -> 500;
            case FINALIST -> 200;
            case SEMIFINALIST -> 100;
            case NONE -> 0;
        };
        return (int) Math.round(base * meanTier);
    }
}
