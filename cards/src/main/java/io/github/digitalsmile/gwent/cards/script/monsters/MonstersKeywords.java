package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScript.Availability;
import io.github.digitalsmile.gwent.rules.script.Choice;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

/// The Monsters keywords as script pieces (the Monsters starter deck and base set): Thrive, Consume,
/// Dominance, Predator, Might and Drain; Sabbath (Price of Power, slice 3d). Definitions follow the client's keyword glossary (dump
/// 14.4.0).
public final class MonstersKeywords {

    /// `Order (Dominance)`: usable while the unit's side has the highest-power unit on the battlefield, or
    /// one of them on a tie.
    public static final Availability DOMINANCE = (state, self) -> Board.highestPower(state, Board.units(state))
            .stream().anyMatch(id -> state.sideOf(id) == state.sideOf(self));

    /// `Might`: "a unit with 10 or more power on each of your rows".
    private static final int MIGHT_POWER = 10;
    /// `Sabbath`: "at least one of your rows has a total of 25 or more points".
    private static final int SABBATH_POINTS = 25;

    private MonstersKeywords() {
    }

    /// `Thrive`: adds "boost self by 1 whenever you play a unit with higher power" to `script`. The
    /// played unit's power is compared with this unit's current power when the play is reacted to,
    /// before the played unit's Deploy.
    public static CardScript.Builder thrive(CardScript.Builder script) {
        return thrive(script, 1, _ -> {
        });
    }

    /// `Thrive amount` with "whenever this unit's Thrive is triggered, `triggered`" (Phooca's Thrive 2,
    /// Koshchey, Kikimore Queen): the boost by `amount`, then `triggered`.
    public static CardScript.Builder thrive(CardScript.Builder script, int amount, Ability triggered) {
        return script.whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
            if (player == ctx.side() && ctx.state().power(unit) > ctx.state().power(ctx.self())) {
                triggerThrive(ctx, amount, triggered);
            }
        });
    }

    /// "Trigger own Thrive": boosts this unit by `amount`, then runs its "whenever this unit's Thrive is
    /// triggered" ability `triggered`.
    public static void triggerThrive(EffectContext ctx, int amount, Ability triggered) {
        ctx.boost(ctx.self(), amount);
        triggered.run(ctx);
    }

    /// `Consume`: destroys `target` and boosts this unit by its power. A unit in a graveyard is
    /// Banished instead and counts with its base power. A Doomed unit on the board is destroyed
    /// (and banished by its Doomed) and counts with its current power all the same.
    public static void consume(EffectContext ctx, int target) {
        var state = ctx.state();
        if (Board.isOnBoard(state, target)) {
            int power = state.power(target);
            ctx.destroy(target);
            ctx.boost(ctx.self(), power);
        } else {
            ctx.banish(target);
            ctx.boost(ctx.self(), state.basePower(target));
        }
    }

    /// `Dominance`: the controller has the highest-power unit on the battlefield, or one of them on
    /// a tie.
    public static boolean dominance(EffectContext ctx) {
        return Board.highestPower(ctx.state(), ctx.allUnits()).stream()
                .anyMatch(id -> ctx.state().sideOf(id) == ctx.side());
    }

    /// `Predator`: `base` narrowed to the units with power lower than this unit's.
    public static Choice.Targets predator(Choice.Targets base) {
        return ctx -> base.list(ctx).stream()
                .filter(id -> ctx.state().power(id) < ctx.state().power(ctx.self())).toList();
    }

    /// `Might`: the controller has a unit with 10 or more power on each of their rows.
    public static boolean might(EffectContext ctx) {
        for (var row : Row.values()) {
            if (Board.row(ctx.state(), ctx.side(), row).stream()
                    .noneMatch(id -> ctx.state().power(id) >= MIGHT_POWER)) {
                return false;
            }
        }
        return true;
    }

    /// `Sabbath`: one of the controller's rows has a total of 25 or more points (its units' power).
    public static boolean sabbath(EffectContext ctx) {
        for (var row : Row.values()) {
            if (Board.row(ctx.state(), ctx.side(), row).stream().mapToInt(ctx.state()::power).sum() >= SABBATH_POINTS) {
                return true;
            }
        }
        return false;
    }

    /// `Drain`: damages `target` by `amount` ignoring its armor, then boosts this unit by the damage
    /// dealt (no more than the target's power).
    public static void drain(EffectContext ctx, int target, int amount) {
        int dealt = Math.min(amount, ctx.state().power(target));
        ctx.damageIgnoringArmor(target, amount);
        if (dealt > 0) {
            ctx.boost(ctx.self(), dealt);
        }
    }

    /// Whether `id`'s card really has a Deathwish ability (its script, not its keyword tag) that could
    /// be triggered: not a Locked unit's, as a Lock disables its Deathwish.
    public static boolean hasDeathwish(EffectContext ctx, int id) {
        return !ctx.state().hasStatus(id, Status.LOCK)
                && ctx.script(id).map(s -> s.has(Trigger.DEATHWISH)).orElse(false);
    }
}
