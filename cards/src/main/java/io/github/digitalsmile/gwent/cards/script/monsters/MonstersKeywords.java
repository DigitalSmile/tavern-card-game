package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScript.Availability;
import io.github.digitalsmile.gwent.rules.script.Choice;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersCursedToadCards.SIR_SCRATCH_A_LOT;

/// The Monsters keywords as script pieces (the Monsters starter deck and base set): Thrive, Consume,
/// Dominance, Predator, Might and Drain; Sabbath (Price of Power, slice 3d); Sir Scratch-a-Lot's widening of Thrive
/// (Cursed Toad, slice 3e). Definitions follow the client's keyword glossary (dump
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
    /// The dump's keyword key of Thrive.
    private static final String THRIVE = "thrive";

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
            if (triggersThrive(ctx.state(), ctx.self(), player, unit)) {
                triggerThrive(ctx, amount, triggered);
            }
        });
    }

    /// Whether `played`, a unit `player` just played, triggers the Thrive of the board unit `thriving`: it has higher
    /// power and its controller played it, or it was played onto the other side while `thriving`'s side controls Sir
    /// Scratch-a-Lot ("Units played on your opponent's side can trigger your Thrive abilities", slice 3e).
    public static boolean triggersThrive(GameState state, int thriving, int player, int played) {
        int side = state.sideOf(thriving);
        boolean yours = player == side || (Board.isOnBoard(state, played) && state.sideOf(played) != side
                && Board.units(state, side).stream().anyMatch(id -> state.def(id).id() == SIR_SCRATCH_A_LOT
                && !state.hasStatus(id, Status.LOCK)));
        return yours && state.power(played) > state.power(thriving);
    }

    /// Whether `id` is a unit with Thrive: a Thrive card (its keyword, and its script hears units played; a card
    /// that only names Thrive does not count) or one infused with it (Nekker Warrior, Orchard Mantrap).
    public static boolean thriveUnit(EffectContext ctx, int id) {
        var state = ctx.state();
        if (state.def(id).type() != CardType.UNIT) {
            return false;
        }
        return (state.infusions(id) & (1 << Infusions.THRIVE)) != 0 || (state.def(id).keywords().contains(THRIVE)
                && ctx.script(id).map(s -> s.reaction(Zone.MELEE, Reaction.UNIT_PLAYED).isPresent()).orElse(false));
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

    /// Whether `id` is a Deathwish unit whose Deathwish could run: its card's ([#hasDeathwish]) or one infused by
    /// Dagon: Promised (slice 3e). Not a Locked unit.
    public static boolean deathwishUnit(EffectContext ctx, int id) {
        return ctx.state().def(id).type() == CardType.UNIT && (hasDeathwish(ctx, id)
                || (!ctx.state().hasStatus(id, Status.LOCK) && (ctx.state().infusions(id) & (1 << Infusions.WORSHIP)) != 0));
    }

    /// Whether `id`'s card really has a Deathwish ability (its script, not its keyword tag) that could
    /// be triggered: not a Locked unit's, as a Lock disables its Deathwish.
    public static boolean hasDeathwish(EffectContext ctx, int id) {
        return !ctx.state().hasStatus(id, Status.LOCK)
                && ctx.script(id).map(s -> s.has(Trigger.DEATHWISH)).orElse(false);
    }
}
