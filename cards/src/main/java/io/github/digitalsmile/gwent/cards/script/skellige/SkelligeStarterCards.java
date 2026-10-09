package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.damagedEnemies;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;

/// Skellige cards of the "Raiders of An Craite" starter deck: Reckless Flurry and the base set
/// warriors that wound the enemy and themselves, then cash in on damaged units (Bloodthirst,
/// Berserk). Each entry quotes the card text it implements.
public final class SkelligeStarterCards {

    public static final int RECKLESS_FLURRY = 200161;
    public static final int AN_CRAITE_WARCRIER = 113313;
    public static final int HEYMAEY_SPEARMAIDEN = 200528;
    public static final int TUIRSEACH_AXEMAN = 152312;
    public static final int BROKVAR_ARCHER = 152315;
    public static final int TUIRSEACH_VETERAN = 200046;
    public static final int HEYMAEY_PROTECTOR = 200149;
    public static final int SAVAGE_BEAR = 152210;
    public static final int AN_CRAITE_WARRIOR = 152303;
    public static final int GUTTING_SLASH = 152316;
    public static final int MARDROEME = 113320;
    public static final int DRUMMOND_WARMONGER = 200036;
    public static final int DJENGE_FRETT = 152203;
    public static final int JUTTA_AN_DIMUN = 152208;
    public static final int BLUEBOY_LUGOS = 152201;
    public static final int DONAR_AN_HINDAR = 152204;
    public static final int MADMAN_LUGOS = 152106;
    public static final int HJALMAR_AN_CRAITE = 152101;
    public static final int HEMDALL = 152402;
    public static final int WILD_BOAR_OF_THE_SEA = 152109;

    private static final int FLURRY_DAMAGE = 4;
    private static final int VETERAN_BERSERK = 3;
    private static final int WARMONGER_BLOODTHIRST = 5;

    private SkelligeStarterCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Split 4 damage randomly between all enemy units, ignoring their Armor. Charges: 2
                card(RECKLESS_FLURRY, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.splitDamageIgnoringArmor(ctx.enemy(), FLURRY_DAMAGE))),
                // Bloodthirst 1: At the end of your turn, boost self by 1.
                card(AN_CRAITE_WARCRIER, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (bloodthirst(ctx, 1)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Damage an enemy unit by 2, then damage self by 2.
                card(HEYMAEY_SPEARMAIDEN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            ctx.damage(ctx.self(), 2);
                        })),
                // Deploy (Melee): Damage a unit by the amount it is already damaged
                card(TUIRSEACH_AXEMAN, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::anyUnit,
                                (ctx, target) -> ctx.damage(target, SkelligeKeywords.damage(ctx.state(), target)))),
                // Deploy (Ranged): Damage an enemy unit by the number of damaged units your opponent controls.
                card(BROKVAR_ARCHER, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            if (bloodthirst(ctx, 1)) {
                                ctx.choose(1);
                            }
                        }))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, damagedEnemies(ctx).size()))),
                // Deploy: Damage self by 3. Berserk 3: Heal self.
                card(TUIRSEACH_VETERAN, CardScript.builder()
                        .deploy(ctx -> ctx.damage(ctx.self(), 3))
                        .whenever(Reaction.UNIT_DAMAGED,
                                SkelligeKeywords.berserk(VETERAN_BERSERK, ctx -> ctx.heal(ctx.self())))),
                // Whenever an adjacent unit takes damage, boost self by 1.
                card(HEYMAEY_PROTECTOR, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (ctx.adjacent().contains(unit)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Gain 1 Charge for each Savage Bear in your graveyard. Zeal. Order: Give an enemy unit
                // Bleeding (2). Charge: 1
                card(SAVAGE_BEAR, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(ctx -> {
                            int bears = Targets.graveyard(ctx, ctx.side(), (s, id) -> s.def(id).id() == SAVAGE_BEAR).size();
                            if (bears > 0) {
                                ctx.gainCharges(ctx.self(), bears);
                            }
                        })
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 2))),
                // Deploy: Give an enemy unit Bleeding (3). If played from the graveyard, damage an enemy unit by 3
                // instead.
                card(AN_CRAITE_WARRIOR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (ctx.playedFrom().equals(Optional.of(Zone.GRAVEYARD))) {
                                ctx.damage(target, 3);
                            } else {
                                ctx.giveBleeding(target, 3);
                            }
                        })),
                // Damage a unit by 4. Bloodthirst 2: Damage by 6 instead.
                card(GUTTING_SLASH, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, raidDamage(ctx, bloodthirst(ctx, 2) ? 6 : 4)))),
                // Damage a unit by 3, then boost it by 9.
                card(MARDROEME, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            ctx.damage(target, 3);
                            ctx.boost(target, 9);
                        })),
                // Deploy: Damage 3 adjacent enemies by 1. Bloodthirst 5: Damage all enemies on a row by 1 instead.
                card(DRUMMOND_WARMONGER, CardScript.builder()
                        .deploy(ctx -> {
                            if (bloodthirst(ctx, WARMONGER_BLOODTHIRST)) {
                                ctx.chooseRow(2);
                            } else {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var targets = new ArrayList<Integer>(Board.adjacent(ctx.state(), target));
                            targets.add(target);
                            targets.forEach(id -> ctx.damage(id, 1));
                        })
                        .choice(2, ctx -> ctx.rows(ctx.enemy()),
                                (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.damage(id, 1)))),
                // Deploy (Bloodthirst 1): Lock an enemy unit.
                card(DJENGE_FRETT, CardScript.builder()
                        .deploy(ctx -> {
                            if (bloodthirst(ctx, 1)) {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Deploy: If Jutta an Dimun is the highest-power unit, damage self by 6.
                card(JUTTA_AN_DIMUN, CardScript.builder()
                        .deploy(ctx -> {
                            if (Board.highestPower(ctx.state(), ctx.allUnits()).contains(ctx.self())) {
                                ctx.damage(ctx.self(), 6);
                            }
                        })),
                // Whenever this unit takes damage, damage a random enemy unit by 2.
                card(BLUEBOY_LUGOS, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 2));
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. Bloodthirst 2: Damage an enemy unit by 4 instead.
                card(DONAR_AN_HINDAR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, bloodthirst(ctx, 2) ? 4 : 2))),
                // Deploy (Melee): Damage an enemy unit by twice the number of damaged enemies.
                card(MADMAN_LUGOS, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> {
                            if (bloodthirst(ctx, 1)) {
                                ctx.choose(1);
                            }
                        }))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 2 * damagedEnemies(ctx).size()))),
                // Deploy (Melee): Banish a unit in your graveyard and damage an enemy unit by its power.
                card(HJALMAR_AN_CRAITE, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), Targets::unit), (ctx, fallen) -> {
                            int power = ctx.state().power(fallen);
                            ctx.banish(fallen);
                            ctx.choose(2, power);
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))),
                // Deploy: Split damage equal to the number of units on an enemy row randomly between all units on
                // that row.
                card(HEMDALL, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()),
                                (ctx, row) -> ctx.splitDamageOnRow(row, ctx.unitsOn(row).size()))),
                // Deploy (Melee): Damage all damaged enemy units by 1, then damage all enemy units by 1.
                card(WILD_BOAR_OF_THE_SEA, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> {
                            damagedEnemies(ctx).forEach(id -> ctx.damage(id, 1));
                            ctx.enemyUnits().forEach(id -> ctx.damage(id, 1));
                        }))));
    }
}
