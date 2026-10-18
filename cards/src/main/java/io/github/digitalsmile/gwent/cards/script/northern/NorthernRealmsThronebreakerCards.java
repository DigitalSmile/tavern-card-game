package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// The Northern Realms card of the Thronebreaker set (ADR 0032).
public final class NorthernRealmsThronebreakerCards {

    public static final int REYNARD_ODO = 202112;

    private static final int REYNARD_GRACE = 12;

    private NorthernRealmsThronebreakerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Whenever you play a unit, boost it by 1. Order (Grace 12): Boost all boosted allied units by 1.
                card(REYNARD_ODO, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side()) {
                                ctx.boost(unit, 1);
                            }
                        })
                        .graceOrder(REYNARD_GRACE, OrderSpec.once(), ctx -> ctx.allyUnits().stream()
                                .filter(id -> Board.isBoosted(ctx.state(), id)).forEach(id -> ctx.boost(id, 1)))));
    }
}
