package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Neutral cards. Each entry quotes the card text it implements.
public final class NeutralCards {

    public static final int GERALT_OF_RIVIA = 112103;
    public static final int YENNEFER_CONJURER = 112113;
    public static final int CYPRIAN_WILEY = 112214;
    public static final int GAUNTER_ODIMM = 132215;
    public static final int WOLF_PACK = 132403;
    public static final int DORREGARAY_OF_VOLE = 200087;
    public static final int WATCHMAN = 201661;
    public static final int SCOUT = 201704;
    public static final int SAER_QUAN = 202483;
    public static final int STAMMELFORDS_TREMORS = 113204;
    public static final int ALZURS_THUNDER = 113301;
    public static final int SWALLOW = 113310;
    public static final int DIMERITIUM_SHACKLES = 113319;
    public static final int WOLFSBANE = 200226;
    public static final int BONE_TALISMAN = 201598;
    public static final int BEKKERS_ROCKSLIDE = 201634;
    public static final int SPORES = 201744;
    public static final int PIERCING_MISSILE = 202411;
    public static final int PACT = 202598;
    public static final int WILL_O_THE_WISP = 202599;
    public static final int CIRI_DASH = 112110;
    public static final int GERALT_AARD = 112111;
    public static final int OLGIERD_VON_EVEREC = 112207;
    public static final int FRANCIS_BEDLAM = 112213;
    public static final int PELLAR = 202216;
    public static final int SIEGFRIED_OF_DENESLE = 202595;
    public static final int MARLENE_DE_TRASTAMARA = 202597;
    public static final int FORTUNE_TELLER = 202602;
    public static final int MERIGOLDS_HAILSTORM = 113202;
    public static final int DIMERITIUM_BOMB = 113205;
    public static final int MANTICORE_VENOM = 113306;
    public static final int ARTEFACT_COMPRESSION = 200053;
    public static final int CROWS_EYE = 200224;
    public static final int MAHAKAM_ALE = 200519;
    public static final int GOLDEN_FROTH = 201749;
    public static final int MOON_DUST = 202209;
    public static final int THAW = 202213;
    public static final int UNDYING_THIRST = 202227;
    public static final int JOHNNY = 112211;
    public static final int SARAH = 112212;
    public static final int PEASANT_MILITIA = 201753;
    public static final int ALZURS_DOUBLE_CROSS = 113209;
    public static final int MARCHING_ORDERS = 200019;
    public static final int ROYAL_DECREE = 200154;
    public static final int TACTICAL_ADVANTAGE = 202140;
    public static final int CRYSTAL_SKULL = 202493;
    public static final int CEREMONIAL_DAGGER = 202500;

    private NeutralCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Destroy an enemy unit with 9 or more power.
                card(GERALT_OF_RIVIA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))),
                // Zeal. Order: Deal 1 damage to the highest-power enemy unit(s). Cooldown: 1
                card(YENNEFER_CONJURER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), ctx -> Board.highestPower(ctx.state(), ctx.enemyUnits())
                                .forEach(id -> ctx.damage(id, 1)))),
                // Deploy: Banish a unit with power 4 or less.
                card(CYPRIAN_WILEY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::anyUnit, (s, id) -> s.power(id) <= 4),
                                (ctx, target) -> ctx.banish(target))),
                // Deploy: Give an enemy unit Doomed. Order: Destroy a Doomed enemy unit.
                card(GAUNTER_ODIMM, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.DOOMED))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets.where(Targets::enemyUnit, (s, id) -> s.hasStatus(id, Status.DOOMED)),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy: Boost self by 1 for each allied unit on this row.
                card(WOLF_PACK, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(),
                                (int) ctx.thisRow().stream().filter(id -> id != ctx.self()).count()))),
                // Deploy: Lock a unit.
                card(DORREGARAY_OF_VOLE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Shield. Order: Give an allied unit a Shield.
                card(WATCHMAN, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.SHIELD))),
                // Deploy: Move a unit to the other row.
                card(SCOUT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> Board.rowOf(ctx.state(), target)
                                .ifPresent(row -> ctx.move(target, row.other())))),
                // Deploy: Damage an enemy unit by the number of units you control.
                card(SAER_QUAN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.allyUnits().size()))),
                // Damage all enemy units by 1.
                card(STAMMELFORDS_TREMORS, CardScript.builder()
                        .deploy(ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))),
                // Damage a unit by 5.
                card(ALZURS_THUNDER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 5))),
                // Boost a unit by 6.
                card(SWALLOW, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.boost(target, 6))),
                // Lock a unit and damage it by 3.
                card(DIMERITIUM_SHACKLES, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })),
                // Set an enemy unit's power to 1.
                card(WOLFSBANE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.setPower(target, 1))),
                // Boost all allied units by 1.
                card(BONE_TALISMAN, CardScript.builder()
                        .deploy(ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 1)))),
                // Damage a unit by 8.
                card(BEKKERS_ROCKSLIDE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 8))),
                // Reset the power of a unit.
                card(SPORES, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.reset(target))),
                // Damage an enemy unit by 4, ignoring its Armor.
                card(PIERCING_MISSILE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damageIgnoringArmor(target, 4))),
                // Boost a unit by 6 and give it Doomed.
                card(PACT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.boost(target, 6);
                            ctx.give(target, Status.DOOMED);
                        })),
                // Destroy a Doomed unit.
                card(WILL_O_THE_WISP, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::anyUnit, (s, id) -> s.hasStatus(id, Status.DOOMED)),
                                (ctx, target) -> ctx.destroy(target))),
                // Timer 4: Draw a card.
                card(CIRI_DASH, CardScript.builder()
                        .timer(4, ctx -> ctx.draw(ctx.side()))),
                // Deploy (Melee): Damage 3 enemy units by 2, then move them to the Ranged row.
                card(GERALT_AARD, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.chooseUpTo(1, 3)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            ctx.move(target, Row.RANGED);
                        })),
                // Order: Heal self. Cooldown: 1
                card(OLGIERD_VON_EVEREC, CardScript.builder()
                        .order(OrderSpec.cooldown(1), ctx -> ctx.heal(ctx.self()))),
                // At the end of your turn, boost the lowest-power unit in your hand by 1.
                card(FRANCIS_BEDLAM, CardScript.builder()
                        .turnEnd(ctx -> Board.lowestPower(ctx.state(), Board.handUnits(ctx.state(), ctx.side()))
                                .stream().findFirst().ifPresent(id -> ctx.boost(id, 1)))),
                // Deploy: Purify a unit.
                card(PELLAR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.purify(target))),
                // Deploy: Purify all other units.
                card(SIEGFRIED_OF_DENESLE, CardScript.builder()
                        .deploy(ctx -> ctx.otherUnits().forEach(ctx::purify))),
                // Doomed. Order: If not Doomed, gain Resilience.
                card(MARLENE_DE_TRASTAMARA, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .order(OrderSpec.once(), ctx -> {
                            if (!ctx.state().hasStatus(ctx.self(), Status.DOOMED)) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                            }
                        })),
                // Deploy (Melee): Give Doomed to a unit. Deploy (Ranged): Give Veil to a unit.
                card(FORTUNE_TELLER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElse(Row.MELEE) == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.DOOMED))
                        .choice(2, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.VEIL))),
                // Damage 5 enemy units by 2.
                card(MERIGOLDS_HAILSTORM, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 5))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Damage a unit by 4 and give it Veil.
                card(DIMERITIUM_BOMB, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.damage(target, 4);
                            ctx.give(target, Status.VEIL);
                        })),
                // Damage 3 enemy units by 3.
                card(MANTICORE_VENOM, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 3))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))),
                // Lock a unit and reset its power.
                card(ARTEFACT_COMPRESSION, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.reset(target);
                        })),
                // Purify an allied unit and boost it by 4.
                card(CROWS_EYE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.boost(target, 4);
                        })),
                // Boost a unit by 5 and remove its Lock.
                card(MAHAKAM_ALE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.remove(target, Status.LOCK);
                        })),
                // Boost 3 adjacent units by 2.
                card(GOLDEN_FROTH, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.boost(id, 2));
                        })),
                // Purify a unit and damage it by 4.
                card(MOON_DUST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.damage(target, 4);
                        })),
                // Boost an allied unit by 5 and give it Veil.
                card(THAW, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.give(target, Status.VEIL);
                        })),
                // Give an enemy unit Bleeding (6).
                card(UNDYING_THIRST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 6))),
                // Whenever you play a special card, damage a random enemy unit by 2.
                card(JOHNNY, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 2));
                            }
                        })),
                // Whenever you play a special card, boost a random allied unit by 2.
                card(SARAH, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.allyUnits()).ifPresent(id -> ctx.boost(id, 2));
                            }
                        })),
                // Whenever you play a unit with Deploy, boost self by 1.
                card(PEASANT_MILITIA, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).keywords().contains("deploy")) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Play the highest-power unit from your deck.
                card(ALZURS_DOUBLE_CROSS, CardScript.builder()
                        .deploy(ctx -> Board.highestPower(ctx.state(), Targets.deckUnits(ctx)).stream().findFirst()
                                .ifPresent(ctx::playFromDeck))),
                // Play the lowest-power unit from your deck.
                card(MARCHING_ORDERS, CardScript.builder()
                        .deploy(ctx -> Board.lowestPower(ctx.state(), Targets.deckUnits(ctx)).stream().findFirst()
                                .ifPresent(ctx::playFromDeck))),
                // Play a unit from your deck.
                card(ROYAL_DECREE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::deckUnits, (ctx, target) -> ctx.playFromDeck(target))),
                // Order: Boost an allied unit by 5.
                card(TACTICAL_ADVANTAGE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 5))),
                // Order: Boost an allied unit by 4 and give it Veil.
                card(CRYSTAL_SKULL, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.VEIL);
                        })),
                // Order: Damage an enemy unit by 3 and give it Bleeding (2).
                card(CEREMONIAL_DAGGER, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 3);
                            ctx.giveBleeding(target, 2);
                        })));
    }
}
