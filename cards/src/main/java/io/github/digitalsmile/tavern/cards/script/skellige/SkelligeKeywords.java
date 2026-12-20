package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScript.Availability;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;

import java.util.List;

/// The Skellige keywords as script pieces: `Bloodthirst n` (at least `n` damaged enemy units),
/// `Berserk n` (whenever own power is `n` or lower), `Clash` (two units damage each other by their
/// power at once) and `Veteran` (ADR 0111). A unit is damaged when its power is below its base power.
public final class SkelligeKeywords {

    /// The dump's keyword key of Veteran.
    public static final String VETERAN = "veteran";

    /// The rounds whose start a Veteran sees from: the second and the third.
    private static final int VETERAN_FROM_ROUND = 2;

    private SkelligeKeywords() {
    }

    /// `Veteran`: adds "at the start of the second and third round, increase the base power of this
    /// unit by 1" to `script`, wherever the card is (not banished).
    public static CardScript.Builder veteran(CardScript.Builder script) {
        return script.roundStart(ctx -> {
            if (ctx.state().round() >= VETERAN_FROM_ROUND) {
                ctx.increaseBasePower(ctx.self(), 1);
            }
        });
    }

    /// `Devotion: Veteran`: [#veteran(CardScript.Builder)] that grows only while the controller's starting deck
    /// has no Neutral cards (checked at each round's start).
    public static CardScript.Builder devotionVeteran(CardScript.Builder script) {
        return script.roundStart(ctx -> {
            if (ctx.state().round() >= VETERAN_FROM_ROUND && Conditions.devotion(ctx)) {
                ctx.increaseBasePower(ctx.self(), 1);
            }
        });
    }

    /// Whether the card has the Veteran keyword.
    public static boolean veteran(GameView state, int id) {
        return state.def(id).keywords().contains(VETERAN);
    }

    /// "Trigger the Veteran ability" of `target`: its base power grows by 1, as at a round's start.
    public static void triggerVeteran(EffectContext ctx, int target) {
        if (veteran(ctx.state(), target)) {
            ctx.increaseBasePower(target, 1);
        }
    }

    /// Whether the unit's power is below its base power.
    public static boolean damaged(GameView state, int id) {
        return state.power(id) < state.basePower(id);
    }

    /// How far a unit's power is below its base power ("the amount it is already damaged"), 0 if not
    /// damaged.
    public static int damage(GameView state, int id) {
        return Math.max(0, state.basePower(id) - state.power(id));
    }

    /// How far a unit's power is above its base power ("own boost"), 0 if not boosted.
    public static int boost(GameView state, int id) {
        return Math.max(0, state.power(id) - state.basePower(id));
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

    /// `Order (Bloodthirst n)`: the Order is usable only while the opponent of the unit's side controls at least `n`
    /// damaged units.
    public static Availability bloodthirstOrder(int n) {
        return (state, self) -> Board.units(state, GameState.opponent(state.sideOf(self))).stream()
                .filter(id -> damaged(state, id)).count() >= n;
    }

    /// The damage of a Raid card of the controller: `damage` plus 1 for each Deploy of their Highland Warlords
    /// ("Increase the damage of your Raid cards by 1 for the rest of the game"; each Warlord counts its Deploys in
    /// its counter, wherever it is now).
    public static int raidDamage(EffectContext ctx, int damage) {
        var state = ctx.state();
        int bonus = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.def(id).id() == SkelligeCursedToadCards.HIGHLAND_WARLORD && state.owner(id) == ctx.side()) {
                bonus += state.counter(id);
            }
        }
        return damage + bonus;
    }

    /// `Order (Berserk n)`: the Order is usable only while the unit's power is `n` or lower.
    public static Availability berserkOrder(int n) {
        return (state, self) -> state.power(self) <= n;
    }

    /// `Clash`: `first` and `second` damage each other by their power, both by the power they had
    /// before either blow landed.
    public static void clash(EffectContext ctx, int first, int second) {
        int firstPower = ctx.state().power(first);
        int secondPower = ctx.state().power(second);
        ctx.damage(second, firstPower);
        ctx.damage(first, secondPower);
    }
}
