package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.WITCHER_STUDENT;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NORTHERN_REALMS;

/// Northern Realms cards that need only the engine's existing primitives (M2 batch 5), their
/// tokens included. Each entry quotes the card text it implements.
public final class NorthernRealmsStandardCards {

    public static final int POOR_FUCKING_INFANTRY = 200234;
    public static final int LEFT_FUCKING_FLANK = 202941;
    public static final int RIGHT_FUCKING_FLANK = 202942;
    public static final int DAMNED_SORCERESS = 201630;
    public static final int LYRIAN_SCYTHEMAN = 202161;
    public static final int CINTRIAN_ROYAL_GUARD = 202260;
    public static final int MAD_CHARGE = 202420;
    public static final int KERACK_CITY_GUARD = 202651;
    public static final int TARGET_PRACTICE = 202830;
    public static final int VES = 122204;
    public static final int DETHMOLD = 122207;
    public static final int PRINCE_STENNIS = 122208;
    public static final int VINCENT_MEIS = 200098;
    public static final int BLACK_RAYLA = 202113;
    public static final int ANNA_STRENGER = 202152;
    public static final int KING_ROEGNER = 202249;
    public static final int PRINCE_ANSEIS = 202251;
    public static final int VISSEGERD = 202252;
    public static final int COODCOODAK = 202253;
    public static final int PHILIPPA_BLIND_FURY = 202417;
    public static final int VOYMIR = 202419;
    public static final int WAR_ELEPHANT = 202503;
    public static final int EGMUND = 202648;
    public static final int COEN = 202824;
    public static final int THALER = 122203;

    private NorthernRealmsStandardCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Spawn a Left Fucking Flank and a Right Fucking Flank on each side of this unit.
                // Bonded: Also boost self by 3.
                unit(POOR_FUCKING_INFANTRY, "Poor Fucking Infantry", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            int side = ctx.state().sideOf(ctx.self());
                            int index = ctx.state().indexOf(ctx.self());
                            ctx.spawnAt(RIGHT_FUCKING_FLANK, side, row, index + 1);
                            ctx.spawnAt(LEFT_FUCKING_FLANK, side, row, index);
                            if (Conditions.bonded(ctx)) {
                                ctx.boost(ctx.self(), 3);
                            }
                        })),
                // Doomed.
                unit(LEFT_FUCKING_FLANK, "Left Fucking Flank", NORTHERN_REALMS, BRONZE, 1, 0, 0,
                        CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                unit(RIGHT_FUCKING_FLANK, "Right Fucking Flank", NORTHERN_REALMS, BRONZE, 1, 0, 0,
                        CardScript.builder().statuses(Status.DOOMED)),
                // Zeal. Order: Remove a unit's Shield, then boost self by 2. Cooldown: 1.
                unit(DAMNED_SORCERESS, "Damned Sorceress", NORTHERN_REALMS, BRONZE, 4, 0, 5, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::anyUnit, (s, id) -> s.hasStatus(id, Status.SHIELD)),
                                (ctx, target) -> {
                                    ctx.remove(target, Status.SHIELD);
                                    ctx.boost(ctx.self(), 2);
                                })),
                // Deploy: Boost self by 1 for each boosted unit on this row.
                unit(LYRIAN_SCYTHEMAN, "Lyrian Scytheman", NORTHERN_REALMS, BRONZE, 5, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), (int) ctx.thisRow().stream()
                                .filter(id -> Board.isBoosted(ctx.state(), id)).count()))),
                // Deploy: Boost self by 3 for each allied Cintrian Royal Guard.
                unit(CINTRIAN_ROYAL_GUARD, "Cintrian Royal Guard", NORTHERN_REALMS, BRONZE, 5, 0, 5, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 3 * (int) ctx.otherAllyUnits().stream()
                                .filter(id -> ctx.state().def(id).id() == CINTRIAN_ROYAL_GUARD).count()))),
                // Boost an allied unit by 5 and give it 2 Armor. If it's a Knight, also give it Vitality (2).
                special(MAD_CHARGE, "Mad Charge", NORTHERN_REALMS, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.gainArmor(target, 2);
                            if (ctx.state().def(target).categories().contains("Knight")) {
                                ctx.giveVitality(target, 2);
                            }
                        })),
                // Veil. Order: Move an enemy unit to the other row. At the end of your turn, if the Order is
                // not used, boost self by 1.
                unit(KERACK_CITY_GUARD, "Kerack City Guard", NORTHERN_REALMS, BRONZE, 3, 0, 5, CardScript.builder()
                        .statuses(Status.VEIL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.move(target, Board.rowOf(ctx.state(), target).orElseThrow().other()))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Boost an allied unit by 4. If there is a Witcher on the boosted unit's row, also Spawn a
                // Witcher Student on that row.
                special(TARGET_PRACTICE, "Target Practice", NORTHERN_REALMS, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            var row = Board.rowOf(ctx.state(), target).orElseThrow();
                            int side = ctx.state().sideOf(target);
                            if (Board.row(ctx.state(), side, row).stream()
                                    .anyMatch(id -> ctx.state().def(id).categories().contains("Witcher"))) {
                                ctx.spawn(WITCHER_STUDENT, side, row);
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. Order: Give an allied unit Zeal. Cooldown: 3.
                unit(VES, "Ves", NORTHERN_REALMS, GOLD, 7, 0, 7, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .order(OrderSpec.cooldown(3), ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.ZEAL))),
                // Zeal. Order: Boost all allied Mages by 1.
                unit(DETHMOLD, "Dethmold", NORTHERN_REALMS, GOLD, 6, 0, 8, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> Targets.alliedWithCategory(ctx, "Mage")
                                .forEach(id -> ctx.boost(id, 1)))),
                // Deploy (Melee): Boost an allied unit by 4. Deploy (Ranged): Boost 4 allied units by 1.
                unit(PRINCE_STENNIS, "Prince Stennis", NORTHERN_REALMS, GOLD, 4, 0, 8, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                ctx.choose(1);
                            } else {
                                ctx.chooseUpTo(2, 4);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 4))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Zeal. Order (Melee): Set the power of an unboosted enemy unit to 1.
                unit(VINCENT_MEIS, "Vincent Meis", NORTHERN_REALMS, GOLD, 4, 0, 6, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> !Board.isBoosted(s, id)),
                                (ctx, target) -> ctx.setPower(target, 1))),
                // Order (Melee): Damage a unit by 1. Inspired: Damage by 2 instead. Cooldown: 1.
                unit(BLACK_RAYLA, "Black Rayla", NORTHERN_REALMS, GOLD, 6, 0, 8, CardScript.builder()
                        .order(OrderSpec.cooldown(1), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit,
                                (ctx, target) -> ctx.damage(target, Abilities.inspired(ctx) ? 2 : 1))),
                // At the end of your turn, boost the unit to the right by 1. Inspired: Boost adjacent units
                // by 1 instead.
                unit(ANNA_STRENGER, "Anna Strenger", NORTHERN_REALMS, GOLD, 5, 0, 7, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Abilities.inspired(ctx)) {
                                ctx.adjacent().forEach(id -> ctx.boost(id, 1));
                            } else {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Deploy (Melee): Remove Shield from all units, then boost self by 3 for each Shield removed.
                unit(KING_ROEGNER, "King Roegner", NORTHERN_REALMS, GOLD, 4, 0, 8, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> {
                            var shielded = ctx.otherUnits().stream()
                                    .filter(id -> ctx.state().hasStatus(id, Status.SHIELD)).toList();
                            shielded.forEach(id -> ctx.remove(id, Status.SHIELD));
                            ctx.boost(ctx.self(), 3 * shielded.size());
                        }))),
                // Formation. Order: Damage an enemy unit by 4. Inspired: Duel an enemy unit instead.
                unit(PRINCE_ANSEIS, "Prince Anséis", NORTHERN_REALMS, GOLD, 4, 0, 10, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (Abilities.inspired(ctx)) {
                                ctx.duel(target);
                            } else {
                                ctx.damage(target, 4);
                            }
                        })),
                // Deploy: Gain Charges equal to the number of boosted allied units. Order: Damage an enemy
                // unit by 1. Charge: 1.
                unit(VISSEGERD, "Vissegerd", NORTHERN_REALMS, GOLD, 6, 2, 8, CardScript.builder()
                        .deploy(ctx -> ctx.gainCharges(ctx.self(), (int) ctx.otherAllyUnits().stream()
                                .filter(id -> Board.isBoosted(ctx.state(), id)).count()))
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Zeal. Order: Purify adjacent units.
                unit(COODCOODAK, "Coodcoodak", NORTHERN_REALMS, GOLD, 6, 0, 6, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.adjacent().forEach(ctx::purify))),
                // Deploy: Damage an enemy unit by 4, then damage a random enemy unit by 3, then 2, then 1.
                unit(PHILIPPA_BLIND_FURY, "Philippa: Blind Fury", NORTHERN_REALMS, GOLD, 1, 0, 9, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 4);
                            for (int amount = 3; amount >= 1; amount--) {
                                int hit = amount;
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, hit));
                            }
                        })),
                // Deploy: Boost an allied unit and all its copies by 1 and give them 1 Armor.
                unit(VOYMIR, "Voymir", NORTHERN_REALMS, GOLD, 5, 1, 7, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.allyUnits().stream()
                                .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                .forEach(id -> {
                                    ctx.boost(id, 1);
                                    ctx.gainArmor(id, 1);
                                }))),
                // Order: Damage adjacent units by 4, then boost self by 4 for each unit damaged.
                // Crew: Boost self by 8 instead. Cooldown: 6.
                unit(WAR_ELEPHANT, "War Elephant", NORTHERN_REALMS, GOLD, 8, 0, 11, CardScript.builder()
                        .order(OrderSpec.cooldown(6), ctx -> {
                            if (Conditions.crew(ctx)) {
                                ctx.boost(ctx.self(), 8);
                                return;
                            }
                            var adjacent = ctx.adjacent();
                            adjacent.forEach(id -> ctx.damage(id, 4));
                            ctx.boost(ctx.self(), 4 * adjacent.size());
                        })),
                // Veil. Zeal. Order (Melee): Damage an enemy unit by 3. At the end of your turn, if the Order
                // is not used, boost the unit to the right by 1.
                unit(EGMUND, "Egmund", NORTHERN_REALMS, GOLD, 5, 1, 7, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Zeal. Order: Boost all allied units with power equal to Coën by the amount of boost on Coën.
                unit(COEN, "Coën", NORTHERN_REALMS, GOLD, 2, 0, 7, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            int power = ctx.state().power(ctx.self());
                            int boost = power - ctx.state().def(ctx.self()).power();
                            ctx.otherAllyUnits().stream().filter(id -> ctx.state().power(id) == power)
                                    .forEach(id -> ctx.boost(id, boost));
                        })),
                // Formation. Order: If neither player has passed and your opponent's hand is not full, both
                // players draw a card.
                unit(THALER, "Thaler", NORTHERN_REALMS, GOLD, 7, 0, 7, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> {
                            var state = ctx.state();
                            if (!state.hasPassed(0) && !state.hasPassed(1)
                                    && state.zoneSize(ctx.enemy(), Zone.HAND) < state.rules().handLimit()) {
                                ctx.draw(ctx.side());
                                ctx.draw(ctx.enemy());
                            }
                        })));
    }
}
