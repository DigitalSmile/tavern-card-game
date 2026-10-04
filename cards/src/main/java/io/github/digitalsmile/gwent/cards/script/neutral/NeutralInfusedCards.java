package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Neutral cards of M2 slice 9 (ADR 0019): alchemy and curses that Infuse.
public final class NeutralInfusedCards {

    public static final int TRIAL_OF_THE_GRASSES = 200078;
    public static final int TAINTED_ALE = 200530;
    public static final int SANGREAL = 202202;
    public static final int ELTIBALD = 203171;

    private static final String WITCHER = "Witcher";

    private NeutralInfusedCards() {
    }

    public static List<ScriptedCard> all() {
        ReactionAbility cursedPlayed = (ctx, player, card, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(card, "Cursed")) {
                ctx.reduceCooldown(ctx.self(), 1);
            }
        };
        return List.of(
                // Set a unit's power to 13. If it's not a Witcher, damage it by 6 and Infuse it with the Witcher
                // category first.
                card(TRIAL_OF_THE_GRASSES, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            if (!ctx.state().hasCategory(target, WITCHER)) {
                                ctx.infuseCategory(target, WITCHER);
                                ctx.damage(target, 6);
                            }
                            ctx.setPower(target, 13);
                        })),
                // Zeal. Order: Damage an enemy unit by 2 and Infuse it with "Whenever this unit receives a
                // boost, damage self by 1".
                card(TAINTED_ALE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            ctx.infuse(target, Infusions.BOOST_PAIN);
                        })),
                // Purify and boost a unit by 12, then Infuse it with "Once both players have passed, damage
                // self by 12".
                card(SANGREAL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.boost(target, 12);
                            ctx.infuse(target, Infusions.SANGREAL_DOOM);
                        })),
                // Zeal. Order: Infuse an enemy unit with "Whenever your opponent plays a card, damage self by
                // 1". Cooldown: 3. Whenever you play a Cursed card, reduce the Cooldown by 1.
                card(ELTIBALD, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.infuse(target, Infusions.ELTIBALD_CURSE))
                        .whenever(Reaction.UNIT_PLAYED, cursedPlayed)
                        .whenever(Reaction.SPECIAL_PLAYED, cursedPlayed)
                        .whenever(Reaction.ARTIFACT_PLAYED, cursedPlayed)));
    }
}
