package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Northern Realms cards of the Iron Judgment set (ADR 0028).
public final class NorthernRealmsIronJudgmentCards {

    public static final int SHANI = 122106;
    public static final int TROLLOLOLO = 122209;
    public static final int DONIMIR_OF_TROY = 202418;
    public static final int RADOVIDS_ROYAL_GUARDS = 202421;
    public static final int REDANIAN_ELITE = 122317;
    public static final int REDANIAN_ARCHER = 202422;
    public static final int REDANIAN_KNIGHT = 122308;
    public static final int MAD_CHARGE = 202420;
    public static final int PHILIPPA_BLIND_FURY = 202417;
    public static final int VOYMIR = 202419;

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
                        .orderTarget(OrderSpec.cooldown(SHANI_COOLDOWN),
                                ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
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
                card(DONIMIR_OF_TROY, CardScript.builder().statuses(Status.DEFENDER, Status.SHIELD)),
                // Formation. Order: Boost an allied unit by 2. Inspired: Give it 2 Armor.
                card(RADOVIDS_ROYAL_GUARDS, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> {
                            boolean inspired = Abilities.inspired(ctx);
                            ctx.boost(target, 2);
                            if (inspired) {
                                ctx.gainArmor(target, 2);
                            }
                        })),
                // Deploy: Boost self by 6. Exposed: Reset own power.
                card(REDANIAN_ELITE, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 6))
                        .exposed(ctx -> ctx.reset(ctx.self()))),
                // Zeal. Order (Ranged): Damage an enemy unit by 1. Charge: 1.
                // Barricade: At the end of your turn, gain 1 Charge.
                card(REDANIAN_ARCHER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.charges(1), Abilities.ON_RANGED, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 1))
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })),
                // Barricade (Ranged): At the end of your turn, boost self by 1. Exposed: Move self to the
                // Melee row, then damage the highest-power enemy unit by 2. Grace 8: Boost adjacent units by 1.
                card(REDANIAN_KNIGHT, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx) && ctx.row().equals(Optional.of(Row.RANGED))) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })
                        .exposed(ctx -> {
                            ctx.move(ctx.self(), Row.MELEE);
                            Targets.highestEnemy(ctx).ifPresent(id -> ctx.damage(id, 2));
                        })
                        .grace(8, ctx -> ctx.adjacent().forEach(id -> ctx.boost(id, 1)))),
                // Boost an allied unit by 5 and give it 2 Armor. If it's a Knight, also give it Vitality (2).
                card(MAD_CHARGE, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.gainArmor(target, 2);
                            if (ctx.state().hasCategory(target, "Knight")) {
                                ctx.giveVitality(target, 2);
                            }
                        })),
                // Deploy: Damage an enemy unit by 4, then damage a random enemy unit by 3, then 2, then 1.
                card(PHILIPPA_BLIND_FURY, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 4);
                            for (int amount = 3; amount >= 1; amount--) {
                                int hit = amount;
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, hit));
                            }
                        })),
                // Deploy: Boost an allied unit and all its copies by 1 and give them 1 Armor.
                card(VOYMIR, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> ctx.allyUnits().stream()
                                .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                .forEach(id -> {
                                    ctx.boost(id, 1);
                                    ctx.gainArmor(id, 1);
                                }))));
    }
}
