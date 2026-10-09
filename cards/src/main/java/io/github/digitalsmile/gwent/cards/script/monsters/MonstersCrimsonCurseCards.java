package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.EKIMMARA;

/// The Monsters cards of the Crimson Curse set (the expansion's slice 3b, ADR 0112): the Vampires and
/// their Bleeding, the Crimson Curse's Blood Moon and Feast of Blood. "Whenever Bleeding is applied" is the
/// reaction `BLEEDING_APPLIED`; the set's leader ability, Blood Scent, is in [MonstersLeaderCards]. Each
/// entry quotes the card text it implements.
public final class MonstersCrimsonCurseCards {

    public static final int KATAKAN = 132220;
    public static final int CRIMSON_CURSE = 202190;
    public static final int QUEEN_OF_THE_NIGHT = 202221;
    public static final int ORIANNA = 202222;
    public static final int PROTOFLEDER = 202223;
    public static final int GARKAIN = 202224;
    public static final int GAEL = 202226;
    public static final int FEAST_OF_BLOOD = 202228;
    public static final int FLEDER = 202229;
    public static final int ALP = 202230;
    public static final int PLUMARD = 202231;
    public static final int NEKURAT = 202233;
    public static final int BRUXA = 202234;
    public static final int DETTLAFF_HIGHER_VAMPIRE = 202291;

    private static final String VAMPIRE = "Vampire";

    private static final int KATAKAN_COOLDOWN = 4;
    private static final int CURSE_TURNS = 5;
    private static final int CURSE_EKIMMARAS = 2;
    private static final int QUEEN_BLEEDING = 3;
    private static final int PROTOFLEDER_BLEEDING = 3;
    private static final int GAEL_DAMAGE = 1;
    private static final int GAEL_BLEEDING_DAMAGE = 3;
    private static final int FEAST_DAMAGE = 3;
    private static final int FEAST_BLEEDING = 3;
    private static final int ALP_BLEEDING = 3;
    private static final int PLUMARD_BLEEDING = 2;
    private static final int NEKURAT_BLEEDING = 2;
    private static final int NEKURAT_COOLDOWN = 2;
    private static final int BRUXA_BLEEDING = 2;
    private static final int DETTLAFF_USES = 2;

    private MonstersCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Zeal. Order: Spawn an Ekimmara on this row. Cooldown: 4 Reduce the Cooldown by 1 whenever
                // Bleeding is applied to an enemy unit.
                card(KATAKAN, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(KATAKAN_COOLDOWN),
                                ctx -> ctx.row().ifPresent(row -> ctx.spawn(EKIMMARA, ctx.side(), row)))
                        .whenever(Reaction.BLEEDING_APPLIED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.reduceCooldown(ctx.self(), 1);
                            }
                        })),
                // Spawn Blood Moon on an enemy row for 5 turns, then Spawn 2 Ekimmaras on the opposite row. (The
                // opposite row is the allied row facing it.)
                card(CRIMSON_CURSE, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            ctx.spawnRowEffect(row, RowEffect.BLOOD_MOON, CURSE_TURNS);
                            for (int i = 0; i < CURSE_EKIMMARAS; i++) {
                                ctx.spawn(EKIMMARA, ctx.side(), RowRef.of(row).row());
                            }
                        })),
                // Deploy (Melee): Give an enemy unit Bleeding (3). Deploy (Ranged): Purify a unit.
                card(QUEEN_OF_THE_NIGHT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElse(Row.MELEE) == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, QUEEN_BLEEDING))
                        .choice(2, Targets::anyUnit, EffectContext::purify)),
                // Deploy: Give an enemy unit Bleeding equal to the number of allied Vampires. Ranged: At the end of
                // your turn, boost self by the number of Bleeding enemy units. (Orianna is an allied Vampire too.)
                card(ORIANNA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int vampires = Targets.alliedWithCategory(ctx, VAMPIRE).size();
                            if (vampires > 0) {
                                ctx.giveBleeding(target, vampires);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (ctx.state().zoneOf(ctx.self()) != Row.RANGED.zone()) {
                                return;
                            }
                            int bleeding = bleedingEnemies(ctx).size();
                            if (bleeding > 0) {
                                ctx.boost(ctx.self(), bleeding);
                            }
                        })),
                // Deploy: Give an enemy unit Bleeding (3), then boost self by the amount of Bleeding on that unit.
                // (A Vitality the Bleeding cancels leaves less; a Veiled unit none.)
                card(PROTOFLEDER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.giveBleeding(target, PROTOFLEDER_BLEEDING);
                            ctx.then(2, target);
                        })
                        .step(2, ctx -> {
                            var state = ctx.state();
                            int target = ctx.memo();
                            if (Board.isOnBoard(state, target) && bleeding(state, target)) {
                                ctx.boost(ctx.self(), -state.vitality(target));
                            }
                        })),
                // At the end of your turn, if there is a Bleeding enemy unit, boost self by 1.
                card(GARKAIN, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (!bleedingEnemies(ctx).isEmpty()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Melee): Damage an enemy unit by 1. If it's Bleeding deal 3 damage instead. Deathblow: Boost
                // self by the destroyed unit's base power.
                card(GAEL, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target,
                                bleeding(ctx.state(), target) ? GAEL_BLEEDING_DAMAGE : GAEL_DAMAGE))
                        .deathblow((ctx, kill) -> {
                            int base = ctx.state().basePower(kill.victim());
                            if (base > 0) {
                                ctx.boost(ctx.self(), base);
                            }
                        })),
                // Purify an enemy unit and damage it by 3. If you control a Vampire, also give it Bleeding (3).
                card(FEAST_OF_BLOOD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.damage(target, FEAST_DAMAGE);
                            if (!Targets.alliedWithCategory(ctx, VAMPIRE).isEmpty()) {
                                ctx.giveBleeding(target, FEAST_BLEEDING);
                            }
                        })),
                // When Bleeding is applied to an enemy unit, boost self by the amount applied. Counter: 1 At the
                // start of your turn, refresh the Counter. (The counter counts the boosts since the turn start.)
                card(FLEDER, CardScript.builder()
                        .whenever(Reaction.BLEEDING_APPLIED, (ctx, player, _, amount) -> {
                            if (player == ctx.enemy() && ctx.counter() == 0) {
                                ctx.boost(ctx.self(), amount);
                                ctx.addCounter(ctx.self(), 1);
                            }
                        })
                        .turnStart(ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                            }
                        })),
                // Deploy: Give an enemy unit Bleeding (3). Order: Give an enemy unit Bleeding (3).
                card(ALP, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, ALP_BLEEDING))),
                // Deploy: Give an enemy unit Bleeding (2). Bonded: Give an enemy unit Bleeding equal to its base
                // power instead. ("Its": the enemy unit's.)
                card(PLUMARD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int turns = Conditions.bonded(ctx) ? ctx.state().basePower(target) : PLUMARD_BLEEDING;
                            if (turns > 0) {
                                ctx.giveBleeding(target, turns);
                            }
                        })),
                // Zeal. Order (Melee): Give an enemy unit Bleeding (2). Cooldown: 2 Whenever you play a Vampire,
                // reduce the Cooldown by 1.
                card(NEKURAT, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(NEKURAT_COOLDOWN), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, NEKURAT_BLEEDING))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, VAMPIRE)) {
                                ctx.reduceCooldown(ctx.self(), 1);
                            }
                        })),
                // Thrive. Deploy: Give an enemy unit Bleeding (2).
                card(BRUXA, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, BRUXA_BLEEDING))),
                // Deathwish: Summon self from your graveyard to the same row. This ability is limited to 2 uses and
                // does not refresh when leaving the battlefield. (The counter, kept for the match, counts the uses;
                // a banished Dettlaff uses none.)
                card(DETTLAFF_HIGHER_VAMPIRE, CardScript.builder()
                        .deathwish(ctx -> {
                            if (ctx.counter() < DETTLAFF_USES && ctx.state().zoneOf(ctx.self()) == Zone.GRAVEYARD) {
                                ctx.addCounter(ctx.self(), 1);
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, ctx.row().orElseThrow(), -1);
                            }
                        })));
    }

    /// The enemy units with Bleeding.
    private static List<Integer> bleedingEnemies(EffectContext ctx) {
        return ctx.enemyUnits().stream().filter(id -> bleeding(ctx.state(), id)).toList();
    }

    /// Whether the board unit has Bleeding.
    private static boolean bleeding(GameState state, int id) {
        return state.vitality(id) < 0;
    }
}
