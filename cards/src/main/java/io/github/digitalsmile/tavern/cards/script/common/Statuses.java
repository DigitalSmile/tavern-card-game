package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.Optional;

/// Status reads for card texts: Bleeding and Frost as the scripts see them, and status counts for
/// texts like "a unit with a status" or "once for each status it has" (ADR 0036).
///
/// In the counts the status flags always count. Bleeding and Vitality (one signed counter) count as
/// one more status only with rule variant `BLEEDING_AND_VITALITY_ARE_STATUSES`. Cards whose own text
/// or an earlier decision already counts them (Imposter, Deithwen Arbalest, Redanian Secret Service)
/// don't use the counts.
public final class Statuses {

    private Statuses() {
    }

    /// How many statuses the unit has.
    public static int count(GameView state, int id) {
        return Integer.bitCount(state.statuses(id)) + (bleedingOrVitality(state, id) ? 1 : 0);
    }

    /// Whether the unit has a status.
    public static boolean any(GameView state, int id) {
        return count(state, id) > 0;
    }

    /// Whether the unit's Bleeding or Vitality counts as a status under the current rules.
    public static boolean bleedingOrVitality(GameView state, int id) {
        return state.rules().has(RuleVariant.BLEEDING_AND_VITALITY_ARE_STATUSES) && state.vitality(id) != 0;
    }

    /// Whether the unit has Bleeding: its signed Vitality counter is below 0.
    public static boolean bleeding(GameView state, int id) {
        return state.vitality(id) < 0;
    }

    /// The turns of Bleeding on the unit, 0 without Bleeding.
    public static int bleedingTurns(GameView state, int id) {
        return Math.max(0, -state.vitality(id));
    }

    /// Turns of Frost on `row` of `side`; 0 for another row effect or none.
    public static int frostTurns(GameView state, int side, Row row) {
        return state.rowEffect(side, row).equals(Optional.of(RowEffect.FROST)) ? state.rowEffectTurns(side, row) : 0;
    }
}
