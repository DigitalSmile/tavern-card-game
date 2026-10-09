package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.damaged;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;

/// The Iron Judgment set's Skellige cards (slice 3c): the Terror Crew's pirates and their armored ships.
/// Each entry quotes the card text it implements.
public final class SkelligeIronJudgmentCards {

    // specials
    public static final int RAIDING_FLEET = 202459;
    public static final int STUNNING_BLOW = 202465;
    // bronzes
    public static final int ARMORED_DRAKKAR = 202461;
    public static final int TERROR_CREW_PLUNDERER = 202462;
    public static final int BOATBUILDERS = 202463;
    public static final int TERROR_CREW_AXE_WIELDER = 202464;
    // golds
    public static final int DRACOTURTLE = 202456;
    public static final int COVENANT_OF_STEEL = 202457;
    public static final int MORKVARG_HEART_OF_TERROR = 202458;
    public static final int TERROR_OF_THE_SEAS = 202460;

    private static final String PIRATE = "Pirate";
    private static final String SHIP = "Ship";

    private static final int RAIDING_FLEET_BLEEDING = 4;
    private static final int STUNNING_BLOW_DAMAGE = 5;
    private static final int STUNNING_BLOW_ARMORED_DAMAGE = 7;
    private static final int DRAKKAR_ARMOR = 2;
    private static final int DRAKKAR_BLOODTHIRST = 2;
    private static final int DRAKKAR_BLOODTHIRST_BOOST = 2;
    private static final int PLUNDERER_DAMAGE = 2;
    private static final int PLUNDERER_BOOST = 4;
    private static final int BOATBUILDERS_DEPLOY_ARMOR = 2;
    private static final int BOATBUILDERS_COOLDOWN = 1;
    private static final int AXE_WIELDER_DAMAGE = 2;
    private static final int COVENANT_BERSERK = 6;
    /// Morkvarg's hits pack the target and the hits so far into one memo: `hits * HIT_STRIDE + target`.
    private static final int HIT_STRIDE = 1 << 16;
    /// "Repeat until the target is damaged" stops after this many hits, should the target never be damaged
    /// (a power that can't change, damage that turns into Bleeding).
    private static final int MORKVARG_MAX_HITS = 100;

    private SkelligeIronJudgmentCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Give an enemy unit Bleeding (4), then play a random bronze Ship from your deck. (Without an enemy
                // unit, no Ship, as with the Svalblod Butcher's "then".)
                card(RAIDING_FLEET, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.giveBleeding(target, RAIDING_FLEET_BLEEDING);
                            ctx.random(Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                    && s.hasCategory(id, SHIP))).ifPresent(ctx::playFromDeck);
                        })),
                // Damage a unit by 5. If it has Armor, damage by 7 instead.
                card(STUNNING_BLOW, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, raidDamage(ctx,
                                ctx.state().armor(target) > 0 ? STUNNING_BLOW_ARMORED_DAMAGE : STUNNING_BLOW_DAMAGE)))),
                // At the end of your turn, if Armored Drakkar has no Armor, gain 2 Armor. Exposed: Boost self by 1.
                // Bloodthirst 2: Boost by 2 instead.
                card(ARMORED_DRAKKAR, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.state().armor(ctx.self()) == 0) {
                                ctx.gainArmor(ctx.self(), DRAKKAR_ARMOR);
                            }
                        })
                        .exposed(ctx -> ctx.boost(ctx.self(),
                                bloodthirst(ctx, DRAKKAR_BLOODTHIRST) ? DRAKKAR_BLOODTHIRST_BOOST : 1))),
                // Deploy: Damage a unit by 2. If it's allied, also boost self by 4.
                card(TERROR_CREW_PLUNDERER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            boolean allied = ctx.state().sideOf(target) == ctx.side();
                            ctx.damage(target, PLUNDERER_DAMAGE);
                            if (allied) {
                                ctx.boost(ctx.self(), PLUNDERER_BOOST);
                            }
                        })),
                // Deploy: Give an allied unit 2 Armor. If you control a Ship, also gain Zeal. Order: Give an allied
                // unit 1 Armor. Cooldown: 1
                card(BOATBUILDERS, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            if (ctx.otherAllyUnits().stream().anyMatch(id -> ctx.state().hasCategory(id, SHIP))) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, BOATBUILDERS_DEPLOY_ARMOR))
                        .order(OrderSpec.cooldown(BOATBUILDERS_COOLDOWN), ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, 1))),
                // Deploy: Damage an enemy unit by 2. Exposed: Damage a random enemy unit by 2.
                card(TERROR_CREW_AXE_WIELDER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, AXE_WIELDER_DAMAGE))
                        .exposed(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, AXE_WIELDER_DAMAGE)))),
                // Whenever this unit loses Armor, boost it by the amount of Armor lost. Barricade: At the end of your
                // turn, gain 1 Armor.
                card(DRACOTURTLE, CardScript.builder()
                        .whenever(Reaction.ARMOR_LOST, (ctx, _, unit, lost) -> {
                            if (unit == ctx.self()) {
                                ctx.boost(ctx.self(), lost);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })),
                // Defender. Berserk 6: At the end of your turn, gain 1 Armor.
                card(COVENANT_OF_STEEL, CardScript.builder()
                        .statuses(Status.DEFENDER)
                        .turnEnd(ctx -> {
                            if (ctx.state().power(ctx.self()) <= COVENANT_BERSERK) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })),
                // Deploy: Damage an enemy unit by 1. Repeat until the target is damaged. (One hit at least; it stops
                // when the target leaves the board, or after 100 hits.)
                card(MORKVARG_HEART_OF_TERROR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> hit(ctx, target, 1))
                        .step(2, ctx -> {
                            int target = ctx.memo() % HIT_STRIDE;
                            int hits = ctx.memo() / HIT_STRIDE;
                            var state = ctx.state();
                            if (Board.isOnBoard(state, target) && !damaged(state, target) && hits < MORKVARG_MAX_HITS) {
                                hit(ctx, target, hits + 1);
                            }
                        })),
                // Zeal. Order: Lose all Armor and damage an enemy unit by that amount. Whenever you play a Pirate,
                // gain 1 Armor. (Without armor the Order does nothing.)
                card(TERROR_OF_THE_SEAS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            int armor = ctx.state().armor(ctx.self());
                            if (armor > 0) {
                                ctx.choose(1, armor);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.loseArmor(ctx.self(), ctx.memo());
                            ctx.damage(target, ctx.memo());
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, PIRATE)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })));
    }

    /// One of Morkvarg's hits: 1 damage to `target`, then the check whether to repeat.
    private static void hit(EffectContext ctx, int target, int hits) {
        ctx.damage(target, 1);
        ctx.then(2, hits * HIT_STRIDE + target);
    }
}
