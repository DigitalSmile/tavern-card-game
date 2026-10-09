package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;

/// Scoia'tael cards of the "Elven Vanguard" starter deck: Elves that strike from the right row
/// (`Deploy (Melee)` / `Deploy (Ranged)`) and punish or reward movement (Guerilla Tactics, the
/// Vrihedd units, Dol Blathanna Sentry, Milva; reaction `UNIT_MOVED`). Each entry quotes the card
/// text it implements. Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
public final class ScoiataelStarterCards {

    public static final int GUERILLA_TACTICS = 200167;
    public static final int VRIHEDD_DRAGOON = 142205;
    public static final int VRIHEDD_BRIGADE = 142302;
    public static final int VRIHEDD_OFFICER = 142303;
    public static final int DOL_BLATHANNA_BOWMAN = 142314;
    public static final int HAWKER_HEALER = 142301;
    public static final int DOL_BLATHANNA_ARCHER = 142310;
    public static final int ELVEN_WARDANCER = 142313;
    public static final int BLUE_MOUNTAIN_ELITE = 142316;
    public static final int WAYLAY = 142308;
    public static final int DOL_BLATHANNA_SENTRY = 200039;
    public static final int VRIHEDD_VANGUARD = 142309;
    public static final int MALENA = 142210;
    public static final int CIARAN_AEP_EASNILLEN = 142206;
    public static final int IDA_EMEAN_AEP_SIVNEY = 142202;
    public static final int MILVA = 142104;
    public static final int YAEVINN = 142203;
    public static final int ISENGRIM_FAOILTIARNA = 142102;
    public static final int TORUVIEL = 142204;
    public static final int MILAEN = 200030;

    static final String ELF = "Elf";
    /// Step of the melee half of a `Deploy (Melee)` / `Deploy (Ranged)` card.
    static final int MELEE_STEP = 1;
    /// Step of the ranged half.
    static final int RANGED_STEP = 2;
    /// The rows of the board as a line: own ranged (0), own melee (1), enemy melee (2), enemy ranged (3).
    private static final int ROW_LINE_END = 3;

    private ScoiataelStarterCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(leaders(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> leaders() {
        return List.of(
                // Order: Move a unit to the other row. If it's an enemy, damage it by 1; if it's an ally, boost it
                // by 3. Charges: 3
                card(GUERILLA_TACTICS, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> moveAndStrike(ctx, target, 1, 3))));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Deploy: Move a unit to the other row. If it's an enemy, damage it by 1. If it's allied, boost it
                // by 2.
                card(VRIHEDD_DRAGOON, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> moveAndStrike(ctx, target, 1, 2))),
                // Deploy: Damage an enemy unit by 2. Whenever moved, damage a random enemy unit by 2.
                card(VRIHEDD_BRIGADE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .whenever(Reaction.UNIT_MOVED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 2));
                            }
                        })),
                // Deploy (Melee): Damage an enemy unit by 2. Deploy (Ranged): Boost an allied unit by 2. Bonded:
                // Combine both abilities instead.
                card(VRIHEDD_OFFICER, CardScript.builder()
                        .deploy(ctx -> {
                            if (Conditions.bonded(ctx)) {
                                ctx.choose(MELEE_STEP);
                                ctx.choose(RANGED_STEP);
                            } else {
                                chooseByRow(ctx);
                            }
                        })
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .choice(RANGED_STEP, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 2))),
                // Deploy: Damage an enemy unit by 1 for each row that separates it from this unit.
                card(DOL_BLATHANNA_BOWMAN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, rowsBetween(ctx, target)))),
                // Deploy (Melee): Boost an allied unit by 2. Deploy (Ranged): Heal an allied unit by 4.
                card(HAWKER_HEALER, CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 2))
                        .choice(RANGED_STEP, Targets::alliedUnit, (ctx, target) -> ctx.heal(target, 4))),
                // Deploy (Melee): Damage an enemy unit by 3. Deploy (Ranged): Damage 2 units by 1. Deathblow: Spawn
                // an Elven Deadeye on this row.
                card(DOL_BLATHANNA_ARCHER, CardScript.builder()
                        .deploy(ctx -> {
                            if (onMelee(ctx)) {
                                ctx.choose(MELEE_STEP);
                            } else {
                                ctx.chooseUpTo(RANGED_STEP, 2);
                            }
                        })
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .choice(RANGED_STEP, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> ctx.row().ifPresent(row -> ctx.spawn(ELVEN_DEADEYE, ctx.side(), row)))),
                // Deploy: Damage an enemy unit by 1. If Elven Wardancer is already boosted, damage by 3 instead.
                card(ELVEN_WARDANCER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) ->
                                ctx.damage(target, Board.isBoosted(ctx.state(), ctx.self()) ? 3 : 1))),
                // Deploy (Ranged): Damage an enemy unit by 3 if it is the only unit on its row.
                card(BLUE_MOUNTAIN_ELITE, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (rowOf(ctx, target).size() == 1) {
                                ctx.damage(target, 3);
                            }
                        })),
                // Damage an enemy unit by 3 and Spawn an Elven Deadeye on a random allied row
                card(WAYLAY, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.spawn(ELVEN_DEADEYE, ctx.side(), Targets.randomRow(ctx));
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))),
                // Melee: Whenever an enemy unit moves, damage it by 1. Ranged: Whenever an allied unit moves, boost
                // it by 1.
                card(DOL_BLATHANNA_SENTRY, CardScript.builder()
                        .whenever(Reaction.UNIT_MOVED, (ctx, side, unit, _) -> {
                            if (ctx.zone() == Zone.MELEE && side == ctx.enemy()) {
                                ctx.damage(unit, 1);
                            } else if (ctx.zone() == Zone.RANGED && side == ctx.side()) {
                                ctx.boost(unit, 1);
                            }
                        })),
                // Deploy (Melee): Boost self by 1 for each Elf in your hand. Deploy (Ranged): Boost self by 1 for
                // each Elf on this row.
                card(VRIHEDD_VANGUARD, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), elves(ctx, onMelee(ctx) ? ctx.hand() : ctx.thisRow())))));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Zeal. Order: Move a unit to the other row. Cooldown: 1
                card(MALENA, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, ScoiataelStarterCards::moveToOtherRow)),
                // Deploy: Lock a unit and move it to the other row.
                card(CIARAN_AEP_EASNILLEN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            moveToOtherRow(ctx, target);
                        })),
                // Deploy (Melee): Purify a unit. Deploy (Ranged): Give an allied unit Vitality (3).
                card(IDA_EMEAN_AEP_SIVNEY, CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::anyUnit, (ctx, target) -> ctx.purify(target))
                        .choice(RANGED_STEP, Targets::alliedUnit, (ctx, target) -> ctx.giveVitality(target, 3))),
                // Immunity. Whenever an allied unit moves, boost self by 1.
                card(MILVA, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .whenever(Reaction.UNIT_MOVED, (ctx, side, _, _) -> {
                            if (side == ctx.side()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Damage an enemy unit by the number of Elves on this row.
                card(YAEVINN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, elves(ctx, ctx.thisRow())))),
                // Deploy: Boost all allied Elves by 1. Whenever you play an Elf, boost self by 1.
                card(ISENGRIM_FAOILTIARNA, CardScript.builder()
                        .deploy(ctx -> ctx.allyUnits().stream().filter(id -> ctx.state().hasCategory(id, ELF))
                                .forEach(id -> ctx.boost(id, 1)))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, ELF)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Melee): Damage the units on each end of an enemy row by 2. Deploy (Ranged): Damage all
                // units on an enemy row by 1. If you control an Elven Deadeye, combine both abilities instead.
                card(TORUVIEL, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, code) -> {
                            boolean both = Conditions.controls(ctx, ELVEN_DEADEYE);
                            var units = ctx.unitsOn(code);
                            if (!units.isEmpty() && (both || onMelee(ctx))) {
                                ctx.damage(units.getFirst(), 2);
                                if (units.size() > 1) {
                                    ctx.damage(units.getLast(), 2);
                                }
                            }
                            if (both || !onMelee(ctx)) {
                                units.forEach(id -> ctx.damage(id, 1));
                            }
                        })),
                // Deploy (Melee): Damage an enemy unit by 4. Deploy (Ranged): Damage 4 enemy units by 1.
                card(MILAEN, CardScript.builder()
                        .deploy(ctx -> {
                            if (onMelee(ctx)) {
                                ctx.choose(MELEE_STEP);
                            } else {
                                ctx.chooseUpTo(RANGED_STEP, 4);
                            }
                        })
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 4))
                        .choice(RANGED_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))));
    }

    /// Whether the card is on the melee row (`Deploy (Melee)`).
    static boolean onMelee(EffectContext ctx) {
        return ctx.row().orElseThrow() == Row.MELEE;
    }

    /// `Deploy (Melee): …` / `Deploy (Ranged): …` as the same question with two answers: asks
    /// [#MELEE_STEP] on the melee row, [#RANGED_STEP] on the ranged row.
    static void chooseByRow(EffectContext ctx) {
        ctx.choose(onMelee(ctx) ? MELEE_STEP : RANGED_STEP);
    }

    /// "Move a unit to the other row": the other row of the target's own side.
    static void moveToOtherRow(EffectContext ctx, int target) {
        Board.rowOf(ctx.state(), target).ifPresent(row -> ctx.move(target, row.other()));
    }

    /// "Move a unit to the other row. If it's an enemy, damage it by `damage`; if it's an ally, boost it
    /// by `boost`." The damage or boost follows even when the move fizzles on a full row.
    private static void moveAndStrike(EffectContext ctx, int target, int damage, int boost) {
        moveToOtherRow(ctx, target);
        if (ctx.state().sideOf(target) == ctx.side()) {
            ctx.boost(target, boost);
        } else {
            ctx.damage(target, damage);
        }
    }

    /// The units on `target`'s row.
    private static List<Integer> rowOf(EffectContext ctx, int target) {
        return Board.row(ctx.state(), ctx.state().sideOf(target), Board.rowOf(ctx.state(), target).orElseThrow());
    }

    /// Elves among `ids` ("each Elf in your hand", "the number of Elves on this row").
    static int elves(EffectContext ctx, List<Integer> ids) {
        return (int) ids.stream().filter(id -> ctx.state().hasCategory(id, ELF)).count();
    }

    /// "Each row that separates it from this unit": the four rows form a line (own ranged, own melee,
    /// enemy melee, enemy ranged), and the rows strictly between the card's and the target's count. An
    /// enemy melee unit is 0 rows from the card's melee row and 1 from its ranged row; an enemy ranged
    /// unit 1 and 2.
    private static int rowsBetween(EffectContext ctx, int target) {
        int own = linePosition(ctx, ctx.side(), ctx.row().orElseThrow());
        int theirs = linePosition(ctx, ctx.state().sideOf(target), Board.rowOf(ctx.state(), target).orElseThrow());
        return Math.max(0, Math.abs(own - theirs) - 1);
    }

    /// Position of `row` of `side` on the line, seen from the card's controller.
    private static int linePosition(EffectContext ctx, int side, Row row) {
        int fromEnd = row == Row.MELEE ? 1 : 0;
        return side == ctx.side() ? fromEnd : ROW_LINE_END - fromEnd;
    }
}
