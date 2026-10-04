package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.rules.card.Faction.NORTHERN_REALMS;


/// Northern Realms cards with the keywords of M2 batch 4: Deathblow, Duel, Grace, Exposed,
/// Barricade, Crew, Adrenaline, Bonded, Devotion, Create. Each entry quotes the card text it implements.
public final class NorthernRealmsKeywordCards {

    public static final int KAEDWENI_REVENANT = 201624;
    public static final int FORBIDDEN_MAGIC = 201628;
    public static final int BOILING_OIL = 202511;
    public static final int CINTRIAN_KNIGHT = 202259;
    public static final int SELTKIRK_OF_GULET = 201618;
    public static final int BERNARD_LOREDO = 203259;
    public static final int VANDERGRIFT = 201620;
    public static final int REDANIAN_ELITE = 122317;
    public static final int REDANIAN_ARCHER = 202422;
    public static final int REDANIAN_KNIGHT = 122308;
    public static final int SIEGE_TOWER = 122304;
    public static final int REINFORCED_TREBUCHET = 122315;
    public static final int SIEGE_LADDER = 202507;
    public static final int ODRIN = Conditions.ODRIN;
    public static final int GRIFFIN_WITCHER = 202826;
    public static final int CINTRIAN_ENCHANTRESS = 202257;
    public static final int KERACK_MARINE = 202652;
    public static final int ZORIA_RUNESTONE = 201582;

    private NorthernRealmsKeywordCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Damage a unit by 1. Deathblow: Spawn a base copy of Kaedweni Revenant on this row.
                card(KAEDWENI_REVENANT, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> ctx.row().ifPresent(row ->
                                ctx.spawn(KAEDWENI_REVENANT, ctx.state().sideOf(ctx.self()), row)))),
                // Damage an enemy unit by 2. Deathblow: Spawn a Kaedweni Revenant on a random allied row.
                card(FORBIDDEN_MAGIC, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> ctx.random(List.of(Row.MELEE.ordinal(), Row.RANGED.ordinal()))
                                .ifPresent(row -> ctx.spawn(KAEDWENI_REVENANT, ctx.side(), Row.values()[row])))),
                // Damage an enemy unit by 5. Deathblow: Purify adjacent units.
                card(BOILING_OIL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 5))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(ctx::purify))),
                // Deploy: Damage an enemy by 2. Deathblow: Gain Vitality (2). Grace 6: Boost self by 2.
                card(CINTRIAN_KNIGHT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> ctx.giveVitality(ctx.self(), 2))
                        .grace(6, ctx -> ctx.boost(ctx.self(), 2))),
                // Order (Melee): Duel an enemy unit.
                card(SELTKIRK_OF_GULET, CardScript.builder()
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.duel(target))),
                // Order: Duel a random enemy unit.
                card(BERNARD_LOREDO, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.random(ctx.enemyUnits()).ifPresent(ctx::duel))),
                // Resilience. Shield. Grace 12: Gain Resilience.
                card(VANDERGRIFT, CardScript.builder()
                        .statuses(Status.RESILIENCE, Status.SHIELD)
                        .grace(12, ctx -> ctx.give(ctx.self(), Status.RESILIENCE))),
                // Deploy: Boost self by 6. Exposed: Reset own power.
                card(REDANIAN_ELITE, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 6))
                        .exposed(ctx -> ctx.reset(ctx.self()))),
                // Zeal. Order (Ranged): Damage an enemy unit by 1. Charge: 1.
                // Barricade: At the end of your turn, gain 1 Charge.
                card(REDANIAN_ARCHER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(1), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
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
                // Zeal. Order: Gain Vitality (2). Crew: Boost self by 2 instead. Cooldown: 2.
                card(SIEGE_TOWER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(2), ctx -> {
                            if (Conditions.crew(ctx)) {
                                ctx.boost(ctx.self(), 2);
                            } else {
                                ctx.giveVitality(ctx.self(), 2);
                            }
                        })),
                // Ranged: At the end of your turn, damage a random enemy unit on the Ranged row by 1.
                // Crew: Damage a random enemy unit by 1 instead.
                card(REINFORCED_TREBUCHET, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (!ctx.row().equals(Optional.of(Row.RANGED))) {
                                return;
                            }
                            var targets = Conditions.crew(ctx) ? ctx.enemyUnits()
                                    : Board.row(ctx.state(), ctx.enemy(), Row.RANGED);
                            ctx.random(targets).ifPresent(id -> ctx.damage(id, 1));
                        })),
                // Zeal. Order: Move an allied unit to the other row. Crew: Also boost it by 2.
                card(SIEGE_LADDER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            Board.rowOf(ctx.state(), target).ifPresent(row -> ctx.move(target, row.other()));
                            if (Conditions.crew(ctx)) {
                                ctx.boost(target, 2);
                            }
                        })),
                // Odrin is a one man Crew. (Conditions.crew counts a neighbouring Odrin as a crew.)
                card(ODRIN, CardScript.builder()),
                // Order (Melee): Damage an enemy unit by 1. Cooldown: 1. Adrenaline 3: At the end of your
                // turn, damage a random enemy unit by 3 and Lock self.
                card(GRIFFIN_WITCHER, CardScript.builder()
                        .order(OrderSpec.cooldown(1), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .turnEnd(ctx -> {
                            if (Conditions.adrenaline(ctx, 3)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 3));
                                ctx.give(ctx.self(), Status.LOCK);
                            }
                        })),
                // Deploy (Ranged): Give an allied unit Vitality (2). Bonded: Give it Vitality (4) instead.
                card(CINTRIAN_ENCHANTRESS, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets::alliedUnit,
                                (ctx, target) -> ctx.giveVitality(target, Conditions.bonded(ctx) ? 4 : 2))),
                // Zeal. Order: Boost an allied unit by 2. Devotion: Boost by 4 instead.
                card(KERACK_MARINE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, Conditions.devotion(ctx) ? 4 : 2))),
                // Create and play a bronze Northern Realms card.
                card(ZORIA_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(NORTHERN_REALMS))),
                                EffectContext::createAndPlay)));
    }
}
