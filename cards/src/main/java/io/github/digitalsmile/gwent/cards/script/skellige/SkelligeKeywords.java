package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript.Availability;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.List;

/// The Skellige keywords of the starter deck as script pieces: `Bloodthirst n` (at least `n`
/// damaged enemy units) and `Berserk n` (whenever own power is `n` or lower). A unit is damaged when
/// its power is below its base power.
public final class SkelligeKeywords {

    private SkelligeKeywords() {
    }

    /// Whether the unit's power is below its base power.
    public static boolean damaged(GameState state, int id) {
        return state.power(id) < state.def(id).power();
    }

    /// How far a unit's power is below its base power ("the amount it is already damaged"), 0 if not
    /// damaged.
    public static int damage(GameState state, int id) {
        return Math.max(0, state.def(id).power() - state.power(id));
    }

    /// The damaged enemy units, in board order.
    public static List<Integer> damagedEnemies(EffectContext ctx) {
        return ctx.enemyUnits().stream().filter(id -> damaged(ctx.state(), id)).toList();
    }

    /// `Bloodthirst n`: the opponent controls at least `n` damaged units.
    public static boolean bloodthirst(EffectContext ctx, int n) {
        return damagedEnemies(ctx).size() >= n;
    }

    /// `Berserk n` as a reaction to this unit's own damage: runs `ability` whenever damage leaves the
    /// unit's power at `n` or lower (register it for [Reaction#UNIT_DAMAGED]).
    public static ReactionAbility berserk(int n, Ability ability) {
        return (ctx, _, unit, _) -> {
            if (unit == ctx.self() && ctx.state().power(ctx.self()) <= n) {
                ability.run(ctx);
            }
        };
    }

    /// `Order (Berserk n)`: the Order is usable only while the unit's power is `n` or lower.
    public static Availability berserkOrder(int n) {
        return (state, self) -> state.power(self) <= n;
    }
}
