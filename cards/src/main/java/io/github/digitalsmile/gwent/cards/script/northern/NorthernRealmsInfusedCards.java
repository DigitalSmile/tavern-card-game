package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Northern Realms cards of M2 slice 9 (ADR 0019): knights who Infuse their companions.
public final class NorthernRealmsInfusedCards {

    public static final int KNIGHT_ERRANT = 203078;
    public static final int SQUIRE = 203079;

    private NorthernRealmsInfusedCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // At the end of your turn, boost self by 1 for each adjacent boosted unit and damage self by 1
                // for each adjacent damaged unit. Grace 9: Give adjacent units Shield, then Infuse them with
                // "Whenever this unit loses Shield, boost it by 2".
                card(KNIGHT_ERRANT, CardScript.builder()
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            int boosted = 0;
                            int damaged = 0;
                            for (int id : ctx.adjacent()) {
                                int base = state.def(id).power();
                                boosted += state.power(id) > base ? 1 : 0;
                                damaged += state.power(id) < base ? 1 : 0;
                            }
                            ctx.boost(ctx.self(), boosted);
                            if (damaged > 0) {
                                ctx.damage(ctx.self(), damaged);
                            }
                        })
                        .grace(9, ctx -> ctx.adjacent().forEach(id -> {
                            ctx.give(id, Status.SHIELD);
                            ctx.infuse(id, Infusions.SHIELD_GUARD);
                        }))),
                // Order: Boost the next unit you play by 2. If it is a Knight, also Infuse it with "At the end of
                // your turn, boost self by 1". (The counter marks the waiting boost.)
                card(SQUIRE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.addCounter(ctx.self(), 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player != ctx.side() || ctx.counter() == 0) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), -1);
                            ctx.boost(unit, 2);
                            if (ctx.state().hasCategory(unit, "Knight")) {
                                ctx.infuse(unit, Infusions.SQUIRE_DRILL);
                            }
                        })));
    }
}
