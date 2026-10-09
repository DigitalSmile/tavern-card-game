package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;

/// The Monsters keywords as script pieces (the Monsters starter deck): Thrive, Consume and
/// Dominance. Definitions follow the client's keyword glossary (dump 14.4.0).
public final class MonstersKeywords {

    private MonstersKeywords() {
    }

    /// `Thrive`: adds "boost self by 1 whenever you play a unit with higher power" to `script`. The
    /// played unit's power is compared with this unit's current power when the play is reacted to,
    /// before the played unit's Deploy.
    public static CardScript.Builder thrive(CardScript.Builder script) {
        return script.whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
            if (player == ctx.side() && ctx.state().power(unit) > ctx.state().power(ctx.self())) {
                ctx.boost(ctx.self(), 1);
            }
        });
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
            ctx.boost(ctx.self(), state.def(target).power());
        }
    }

    /// `Dominance`: the controller has the highest-power unit on the battlefield, or one of them on
    /// a tie.
    public static boolean dominance(EffectContext ctx) {
        return Board.highestPower(ctx.state(), ctx.allUnits()).stream()
                .anyMatch(id -> ctx.state().sideOf(id) == ctx.side());
    }
}
