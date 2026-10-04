package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Northern Realms cards of M2 slice 16 (ADR 0028): the Iron Judgment set's unscripted Northern
/// Realms cards.
public final class NorthernRealmsIronJudgmentCards {

    public static final int SHANI = 122106;
    public static final int TROLLOLOLO = 122209;
    public static final int DONIMIR_OF_TROY = 202418;

    private static final String HUMAN = "Human";
    private static final int SHANI_COOLDOWN = 7;

    private NorthernRealmsIronJudgmentCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Zeal. Order: Summon a bronze Human unit from your graveyard to this row and give it Doomed.
                // Cooldown: 7
                card(SHANI, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(SHANI_COOLDOWN), ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
                                && Targets.bronze(s, id) && s.hasCategory(id, HUMAN)), (ctx, unit) -> {
                            ctx.summonFrom(unit, Zone.GRAVEYARD, ctx.row().orElseThrow(), -1);
                            ctx.give(unit, Status.DOOMED);
                        })),
                // Zeal. Order: Lose all Armor, then boost self by that amount. Whenever an allied unit uses its
                // Order, gain 1 Armor.
                card(TROLLOLOLO, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            int armor = ctx.state().armor(ctx.self());
                            ctx.loseArmor(ctx.self(), armor);
                            ctx.boost(ctx.self(), armor);
                        })
                        .whenever(Reaction.ORDER_USED, (ctx, player, card, _) -> {
                            if (player == ctx.side() && card != ctx.self() && ctx.state().zoneOf(card).isRow()
                                    && Targets.unit(ctx.state(), card)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })),
                // Defender. Shield.
                card(DONIMIR_OF_TROY, CardScript.builder().statuses(Status.DEFENDER, Status.SHIELD)));
    }
}
