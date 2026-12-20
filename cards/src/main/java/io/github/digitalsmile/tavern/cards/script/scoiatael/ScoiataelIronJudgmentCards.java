package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ZOLTAN_SCOUNDREL;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.ZOLTAN_CHIVAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MELEE_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.RANGED_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;

/// The Scoia'tael cards of the Iron Judgment set: Zoltan and his company of Rowdy Dwarves, the
/// Dwarves' Armor and the Dryad Enchantress. Tempering, which base set cards Spawn and play, is in
/// [ScoiataelTokenCards]. Each entry quotes the card text it implements.
/// Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
public final class ScoiataelIronJudgmentCards {

    public static final int ZOLTAN_WARRIOR = 202467;
    public static final int PERCIVAL_SCHUTTENBACH = 202468;
    public static final int MUNRO_BRUYS = 202469;
    public static final int FIGGIS_MERLUZZO = 202470;
    public static final int ZOLTANS_COMPANY = 202471;
    public static final int DWARVEN_CHARIOT = 202472;
    public static final int MINER = 202474;
    public static final int DRYAD_ENCHANTRESS = 202475;
    public static final int DWARF_BERSERKER = 202476;

    private static final String DWARF = "Dwarf";
    /// "Each Zoltan in your starting deck": the cards named Zoltan.
    private static final Set<Integer> ZOLTANS = Set.of(ZOLTAN_CHIVAY, ZOLTAN_WARRIOR, ZOLTAN_SCOUNDREL);
    private static final int WARRIOR_TARGETS = 2;
    private static final int WARRIOR_DAMAGE = 3;
    private static final int PERCIVAL_HARMONY = 2;
    private static final int MUNRO_COOLDOWN = 2;
    private static final int MUNRO_BARRICADE_COOLDOWN = 1;
    private static final int COMPANY_DWARVES = 2;
    private static final int CHARIOT_BOOST = 4;
    private static final int CHARIOT_ARMOR = 2;
    private static final int CHARIOT_DWARVES = 2;
    private static final int CHARIOT_COOLDOWN = 1;
    private static final int MINER_BOOST = 2;
    private static final int MINER_ARMOR = 4;
    private static final int ENCHANTRESS_ARMOR = 4;
    private static final int ENCHANTRESS_VITALITY = 4;
    /// Zoltan's Company's row question.
    private static final int ROW_STEP = 1;
    /// The question of an Order and of a card's own target.
    private static final int ORDER_STEP = 3;
    /// Zoltan: Warrior's "for each unit that survived" continuation.
    private static final int SURVIVED_STEP = 4;

    private ScoiataelIronJudgmentCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specials(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Spawn 2 Rowdy Dwarves on an allied row. Increase the number of Spawned Rowdy Dwarves by 1 for each
                // Zoltan in your starting deck. (Zoltan Chivay, Zoltan: Warrior and Zoltan: Scoundrel.)
                card(ZOLTANS_COMPANY, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(ROW_STEP))
                        .choice(ROW_STEP, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            var ref = RowRef.of(code);
                            int zoltans = (int) ctx.startingDeck(ctx.side()).stream()
                                    .filter(id -> ZOLTANS.contains(ctx.state().def(id).id())).count();
                            for (int i = 0; i < COMPANY_DWARVES + zoltans; i++) {
                                ctx.spawn(ROWDY_DWARF, ref.side(), ref.row());
                            }
                        })));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Deploy (Melee): Boost self by 4 and gain 2 Armor. Deploy (Ranged): Spawn 2 Rowdy Dwarves on your
                // Melee row. Order: Give an allied unit 1 Armor. Cooldown: 1
                card(DWARVEN_CHARIOT, CardScript.builder()
                        .deploy(ctx -> {
                            if (ScoiataelStarterCards.onMelee(ctx)) {
                                ctx.boost(ctx.self(), CHARIOT_BOOST);
                                ctx.gainArmor(ctx.self(), CHARIOT_ARMOR);
                            } else {
                                for (int i = 0; i < CHARIOT_DWARVES; i++) {
                                    ctx.spawn(ROWDY_DWARF, ctx.side(), Row.MELEE);
                                }
                            }
                        })
                        .order(OrderSpec.cooldown(CHARIOT_COOLDOWN), ctx -> ctx.choose(ORDER_STEP))
                        .choice(ORDER_STEP, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, 1))),
                // Order: Boost an allied unit by 2. If it's a Dwarf, also give it 4 Armor.
                card(MINER, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(ORDER_STEP))
                        .choice(ORDER_STEP, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, MINER_BOOST);
                            if (ctx.state().hasCategory(target, DWARF)) {
                                ctx.gainArmor(target, MINER_ARMOR);
                            }
                        })),
                // Symbiosis. Deploy (Melee): Give an allied unit 4 Armor. Deploy (Ranged): Give an allied unit
                // Vitality (4).
                card(DRYAD_ENCHANTRESS, ScoiataelKeywords.symbiosis(CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, ENCHANTRESS_ARMOR))
                        .choice(RANGED_STEP, Targets::alliedUnit,
                                (ctx, target) -> ctx.giveVitality(target, ENCHANTRESS_VITALITY)))),
                // Barricade: At the end of your turn, damage self by 1 then damage a random enemy unit by 1. (The
                // Armor counts at the start of the ability: the damage to self may take the last of it.)
                card(DWARF_BERSERKER, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.damage(ctx.self(), 1);
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 1));
                            }
                        })));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Deploy: Damage 2 enemy units by 3. For each unit that survived, Spawn a Rowdy Dwarf on this row.
                // Barricade: At the end of your turn, damage a random enemy unit by 1.
                card(ZOLTAN_WARRIOR, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(ORDER_STEP, WARRIOR_TARGETS))
                        .choice(ORDER_STEP, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, WARRIOR_DAMAGE);
                            ctx.then(SURVIVED_STEP, target);
                        })
                        .step(SURVIVED_STEP, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.memo())) {
                                ctx.row().ifPresent(row -> ctx.spawn(ROWDY_DWARF, ctx.side(), row));
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 1));
                            }
                        })),
                // Harmony 2.
                card(PERCIVAL_SCHUTTENBACH, ScoiataelKeywords.harmony(PERCIVAL_HARMONY, CardScript.builder())),
                // Zeal. Order: Transform 1 allied Rowdy Dwarf into a Dwarf Berserker. Cooldown: 2 Barricade: Set the
                // Cooldown to 1. (With Armor when the Order is used.)
                card(MUNRO_BRUYS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(MUNRO_COOLDOWN), ctx -> {
                            ctx.choose(ORDER_STEP);
                            if (Conditions.barricade(ctx)) {
                                ctx.reduceCooldown(ctx.self(), MUNRO_COOLDOWN - MUNRO_BARRICADE_COOLDOWN);
                            }
                        })
                        .choice(ORDER_STEP, ctx -> Targets.alliedUnit(ctx).stream()
                                        .filter(id -> ctx.state().def(id).id() == ROWDY_DWARF).toList(),
                                (ctx, dwarf) -> ctx.transform(dwarf, DWARF_BERSERKER))),
                // Defender. Order: Move self to the other row.
                card(FIGGIS_MERLUZZO, CardScript.builder()
                        .statuses(Status.DEFENDER)
                        .order(OrderSpec.once(), ScoiataelIronJudgmentCards::moveSelf)));
    }

    /// "Move self to the other row" from the row the card is on.
    private static void moveSelf(EffectContext ctx) {
        ctx.row().ifPresent(row -> ctx.move(ctx.self(), row.other()));
    }
}
