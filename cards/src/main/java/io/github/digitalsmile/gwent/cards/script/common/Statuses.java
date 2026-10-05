package io.github.digitalsmile.gwent.cards.script.common;

import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.state.GameState;

/// Status counts for texts like "a unit with a status" or "once for each status it has" (ADR 0036).
/// The status flags always count. Bleeding and Vitality (one signed counter) count as one more
/// status only with rule variant `BLEEDING_AND_VITALITY_ARE_STATUSES`. Cards whose own text or an
/// earlier decision already counts them (Imposter, Deithwen Arbalest, Redanian Secret Service) don't
/// use this.
public final class Statuses {

    private Statuses() {
    }

    /// How many statuses the unit has.
    public static int count(GameState state, int id) {
        return Integer.bitCount(state.statuses(id)) + (bleedingOrVitality(state, id) ? 1 : 0);
    }

    /// Whether the unit has a status.
    public static boolean any(GameState state, int id) {
        return count(state, id) > 0;
    }

    /// Whether the unit's Bleeding or Vitality counts as a status under the current rules.
    public static boolean bleedingOrVitality(GameState state, int id) {
        return state.rules().has(RuleVariant.BLEEDING_AND_VITALITY_ARE_STATUSES) && state.vitality(id) != 0;
    }
}
