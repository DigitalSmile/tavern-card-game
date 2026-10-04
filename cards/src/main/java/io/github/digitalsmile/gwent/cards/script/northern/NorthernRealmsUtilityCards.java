package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.function.BiPredicate;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Northern Realms cards of M2 batch 6: cooldown reduction and Resupply, gaining charges, plays
/// from the deck, Transform. Each entry quotes the card text it implements.
public final class NorthernRealmsUtilityCards {

    public static final int WINCH = 201659;
    public static final int SIEGE_SUPPORT = 122309;
    public static final int REINFORCED_BALLISTA = 122302;
    public static final int CARROBALLISTA = 202510;
    public static final int KERACK_FRIGATE = 202650;
    public static final int VOLUNTEER = 202654;
    public static final int FOLTESTS_PRIDE = 201748;
    public static final int BATTERING_RAM = 200049;
    public static final int WAR_CHARIOT = 202505;
    public static final int RIVIAN_PIKEMAN = 202154;
    public static final int LYRIAN_ARBALEST = 202155;
    public static final int CINTRIAN_SPELLWEAVER = 202256;
    public static final int VYSOGOTA_OF_CORVO = 202150;
    public static final int CURSED_KNIGHT = 201625;
    public static final int GRIFFIN_WITCHER_ADEPT = 202829;
    public static final int BOTCHLING = 122401;
    public static final int LUBBERKIN = 122402;
    public static final int VERNON_ROCHE = 122102;
    public static final int JOHN_NATALIS = 122103;
    public static final int REINFORCEMENTS = 123201;
    public static final int REAVER_SCOUT = 203157;

    private NorthernRealmsUtilityCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Boost an allied unit by 5 and reduce its Cooldown by 3.
                card(WINCH, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.reduceCooldown(target, 3);
                        })),
                // Deploy (Melee): Reduce the Cooldown of an allied unit by 1. Deploy (Ranged): Boost an allied
                // unit by 1. Order: Give an allied unit Zeal.
                card(SIEGE_SUPPORT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.reduceCooldown(target, 1))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(3))
                        .choice(3, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.ZEAL))),
                // Formation. Resupply. Order: Damage a unit by 1. Cooldown: 1.
                card(REINFORCED_BALLISTA, Abilities.resupply(CardScript.builder()
                                .deploy(Abilities.formation())
                                .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                                .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1)))),
                // Resupply. Order (Ranged): Damage an enemy unit by 2. Cooldown: 3. Crew: At the end of your
                // turn, gain 1 Armor.
                card(CARROBALLISTA, Abilities.resupply(CardScript.builder()
                        .order(OrderSpec.cooldown(3), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .turnEnd(ctx -> {
                            if (Conditions.crew(ctx)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        }))),
                // Resupply. Order: Spawn a Volunteer on this row. Cooldown: 2. Crew: Set the Cooldown to 1.
                card(KERACK_FRIGATE, Abilities.resupply(CardScript.builder()
                        .order(OrderSpec.cooldown(2), ctx -> {
                            ctx.row().ifPresent(row -> ctx.spawn(VOLUNTEER, ctx.state().sideOf(ctx.self()), row));
                            if (Conditions.crew(ctx)) {
                                ctx.reduceCooldown(ctx.self(), 1);
                            }
                        }))),
                // Doomed.
                card(VOLUNTEER, CardScript.builder().statuses(Status.DOOMED)),
                // Resupply. Zeal. Order: Damage an enemy unit by 2 and its adjacent units by 1. Cooldown: 4.
                // Crew: Set the Cooldown to 2.
                card(FOLTESTS_PRIDE, Abilities.resupply(CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(4), ctx -> {
                            ctx.choose(1);
                            if (Conditions.crew(ctx)) {
                                ctx.reduceCooldown(ctx.self(), 2);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.damage(id, 1));
                        }))),
                // Resupply. Order (Melee): Move self to the Ranged row. Order (Ranged): Move self to the Melee
                // row, then damage the highest-power enemy unit by 3. Crew: Choose the enemy unit to damage.
                // Cooldown: 2.
                card(BATTERING_RAM, Abilities.resupply(CardScript.builder()
                        .order(OrderSpec.cooldown(2), ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                ctx.move(ctx.self(), Row.RANGED);
                                return;
                            }
                            ctx.move(ctx.self(), Row.MELEE);
                            if (Conditions.crew(ctx)) {
                                ctx.choose(1);
                            } else {
                                Targets.highestEnemy(ctx).ifPresent(id -> ctx.damage(id, 3));
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3)))),
                // Resupply. Zeal. Order (Melee): Give an enemy unit Bleeding (4). Order (Ranged): Move an enemy
                // unit to the other row. Crew: Combine both Order abilities instead. Cooldown: 3.
                card(WAR_CHARIOT, Abilities.resupply(CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(3), ctx -> {
                            boolean crew = Conditions.crew(ctx);
                            var row = ctx.row().orElseThrow();
                            if (crew || row == Row.MELEE) {
                                ctx.choose(1);
                            }
                            if (crew || row == Row.RANGED) {
                                ctx.choose(2);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 4))
                        .choice(2, Targets::enemyUnit,
                                (ctx, target) -> ctx.move(target, Board.rowOf(ctx.state(), target).orElseThrow().other())))),
                // Order: Damage an enemy unit by 2. Deathblow: Reduce the Cooldown of each unit on this row by 1.
                // Inspired: Always trigger the Deathblow ability.
                card(RIVIAN_PIKEMAN, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            if (Abilities.inspired(ctx)) {
                                reduceRowCooldowns(ctx);
                            }
                        })
                        .deathblow((ctx, _) -> {
                            if (!Abilities.inspired(ctx)) {
                                reduceRowCooldowns(ctx);
                            }
                        })),
                // Order: Damage a unit by 1. Charge: 1. Whenever you play a card with an Order, gain 1 Charge.
                card(LYRIAN_ARBALEST, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, chargeWhen((ctx, card) -> ctx.state().def(card).keywords().contains("order")))
                        .whenever(Reaction.ARTIFACT_PLAYED,
                                chargeWhen((ctx, card) -> ctx.state().def(card).keywords().contains("order")))),
                // Order: Damage a unit by 1. Charge: 1. Whenever you play a Mage or a Spell, gain 1 Charge.
                card(CINTRIAN_SPELLWEAVER, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, chargeWhen((ctx, card) -> ctx.state().def(card).categories().contains("Mage")))
                        .whenever(Reaction.SPECIAL_PLAYED,
                                chargeWhen((ctx, card) -> ctx.state().def(card).categories().contains("Spell")))),
                // Zeal. Order (Ranged): Boost a unit by 1. Charge: 1. Whenever either player plays a card, gain 1 Charge.
                card(VYSOGOTA_OF_CORVO, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(1), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.boost(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, _, _, _) -> ctx.gainCharges(ctx.self(), 1))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, _, _, _) -> ctx.gainCharges(ctx.self(), 1))
                        .whenever(Reaction.ARTIFACT_PLAYED, (ctx, _, _, _) -> ctx.gainCharges(ctx.self(), 1))),
                // Deploy: Transform an allied unit that is not a Cursed Knight into a Cursed Knight without
                // changing its power.
                card(CURSED_KNIGHT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> s.def(id).id() != CURSED_KNIGHT), (ctx, target) -> {
                            int power = ctx.state().power(target);
                            ctx.transform(target, CURSED_KNIGHT);
                            ctx.setPower(target, power);
                        })),
                // Shield. Order: Transform an allied Witcher into a base copy of Griffin Witcher Adept.
                card(GRIFFIN_WITCHER_ADEPT, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, Targets.category("Witcher")),
                                (ctx, target) -> ctx.transform(target, GRIFFIN_WITCHER_ADEPT))),
                // At the end of your turn, damage the highest-power enemy unit by 1. Order: Transform into Lubberkin.
                card(BOTCHLING, CardScript.builder()
                        .turnEnd(ctx -> Targets.highestEnemy(ctx).ifPresent(id -> ctx.damage(id, 1)))
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), LUBBERKIN))),
                // At the end of your turn, boost the lowest-power allied unit by 1. Order: Transform into Botchling.
                card(LUBBERKIN, CardScript.builder()
                        .turnEnd(ctx -> Board.lowestPower(ctx.state(), ctx.allyUnits()).stream().findFirst()
                                .ifPresent(id -> ctx.boost(id, 1)))
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), BOTCHLING))),
                // Disloyal. Deploy: Play the top 2 cards from your deck.
                card(VERNON_ROCHE, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> {
                            var deck = ctx.deck();
                            for (int i = 0; i < 2 && i < deck.size(); i++) {
                                ctx.playFromDeck(deck.get(deck.size() - 1 - i));
                            }
                        })),
                // Deploy (Melee): Play a Warfare card from your deck.
                card(JOHN_NATALIS, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category("Warfare")), (ctx, target) -> ctx.playFromDeck(target))),
                // Spawn and play a base copy of a bronze allied unit.
                card(REINFORCEMENTS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, Targets::bronze),
                                (ctx, target) -> ctx.createAndPlay(ctx.state().def(target).id()))),
                // Order: Spawn and play a base copy of an allied Bronze Soldier, excluding self.
                card(REAVER_SCOUT, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> Targets.bronze(s, id)
                                        && s.def(id).categories().contains("Soldier")),
                                (ctx, target) -> ctx.createAndPlay(ctx.state().def(target).id()))));
    }

    private static void reduceRowCooldowns(EffectContext ctx) {
        ctx.thisRow().forEach(id -> ctx.reduceCooldown(id, 1));
    }

    /// "Whenever you play a card that …, gain 1 Charge."
    private static ReactionAbility chargeWhen(BiPredicate<EffectContext, Integer> test) {
        return (ctx, player, subject, _) -> {
            if (player == ctx.side() && test.test(ctx, subject)) {
                ctx.gainCharges(ctx.self(), 1);
            }
        };
    }
}
