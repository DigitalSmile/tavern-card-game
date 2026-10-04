package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Northern Realms cards of M2 slice 14 (ADR 0024): the Crimson Curse set's unscripted Northern
/// Realms cards (Cintrian Envoy, a "you may" choice, waits for optional choices).
public final class NorthernRealmsCrimsonCurseCards {

    public static final int QUEEN_ADALIA = 202250;
    public static final int WINDHALM_OF_ATTRE = 202254;

    private static final int WINDHALM_BOOST = 2;
    private static final int WINDHALM_GRACE = 10;

    private NorthernRealmsCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Spawn and play a base copy of a bronze non-Neutral unit from your hand, then give it a
                // Shield.
                card(QUEEN_ADALIA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                        && s.def(id).faction() != Faction.NEUTRAL),
                                (ctx, unit) -> ctx.createAndPlay(ctx.state().def(unit).id(), -1, Status.SHIELD))),
                // Shield. At the end of your turn, if this unit has Shield, boost it by 2. Order (Grace 10): Gain a
                // Shield.
                card(WINDHALM_OF_ATTRE, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .turnEnd(ctx -> {
                            if (ctx.state().hasStatus(ctx.self(), Status.SHIELD)) {
                                ctx.boost(ctx.self(), WINDHALM_BOOST);
                            }
                        })
                        .order(OrderSpec.once(), Abilities.grace(WINDHALM_GRACE),
                                ctx -> ctx.give(ctx.self(), Status.SHIELD))));
    }
}
