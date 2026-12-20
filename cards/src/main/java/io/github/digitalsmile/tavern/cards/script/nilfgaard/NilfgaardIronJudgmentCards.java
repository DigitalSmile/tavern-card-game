package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Nilfgaard cards of the Iron Judgment set (ADR 0028).
public final class NilfgaardIronJudgmentCards {

    public static final int RAMON_TYRCONNEL = 202446;
    public static final int WAR_COUNCIL = 202447;
    public static final int FFION_VAR_GAERNEL = 202448;
    public static final int ARD_FEAINN_CROSSBOWMAN = 202450;
    public static final int ARD_FEAINN_LIGHT_CAVALRY = 202452;
    public static final int ARD_FEAINN_HEAVY_CAVALRY = 202453;
    public static final int ARD_FEAINN_TORTOISE = 202451;
    public static final int GLYNNIS_AEP_LOERNACH = 202449;
    public static final int BATTLE_PREPARATION = 202454;

    private static final String SOLDIER = "Soldier";
    private static final int RAMON_ARMOR = 2;
    private static final int WAR_COUNCIL_LOOK = 3;
    private static final int HEAVY_CAVALRY_ARMOR = 5;

    private NilfgaardIronJudgmentCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Spawn and play a base copy of a bronze Soldier from your hand and give it 2 Armor. (The
                // copy is the next instance; the continuation arms it once it is played.)
                card(RAMON_TYRCONNEL, CardScript.builder()
                        .deployTarget(ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                && s.hasCategory(id, SOLDIER)), (ctx, soldier) -> {
                            int copy = ctx.state().instanceCount();
                            ctx.createAndPlay(ctx.state().def(soldier).id());
                            ctx.then(2, copy);
                        })
                        .step(2, ctx -> ctx.gainArmor(ctx.memo(), RAMON_ARMOR))),
                // Resilience. Deploy: Look at the first 3 cards from the top of your deck and play one of them.
                // Order: Spawn and play Battle Preparation.
                card(WAR_COUNCIL, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deployTarget(ctx -> Targets.topOfDeck(ctx, ctx.side(), WAR_COUNCIL_LOOK),
                                (ctx, card) -> ctx.playFromDeck(card))
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(BATTLE_PREPARATION))),
                // Defender. Deploy: Spawn and play Battle Preparation.
                card(FFION_VAR_GAERNEL, CardScript.builder()
                        .statuses(Status.DEFENDER)
                        .deploy(ctx -> ctx.createAndPlay(BATTLE_PREPARATION))),
                // Flanking. Deploy: Damage an enemy unit by 1. Barricade: At the end of your turn, damage a random
                // enemy unit by 1 if you played a Soldier this turn. (The counter keeps the turn of the last
                // Soldier; the Crossbowman is one itself.)
                card(ARD_FEAINN_CROSSBOWMAN, CardScript.builder()
                        .flanking()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            markTurn(ctx);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, SOLDIER)) {
                                markTurn(ctx);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx) && ctx.counter() == ctx.state().turn()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 1));
                            }
                        })),
                // Flanking. Barricade: At the end of your turn, damage the last unit played by your opponent by 1.
                // (The counter keeps that unit's instance id + 1, from the plays this card saw.)
                card(ARD_FEAINN_LIGHT_CAVALRY, CardScript.builder()
                        .flanking()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.addCounter(ctx.self(), unit + 1 - ctx.counter());
                            }
                        })
                        .turnEnd(ctx -> {
                            int last = ctx.counter() - 1;
                            if (Conditions.barricade(ctx) && last >= 0 && ctx.state().zoneOf(last).isRow()) {
                                ctx.damage(last, 1);
                            }
                        })),
                // Flanking. At the end of your turn, gain 1 Armor. Ranged: When this unit reaches 5 Armor, move self
                // to the Melee row. Barricade (Melee): Whenever your opponent plays a unit on their side of the
                // battlefield, lose all Armor and damage it by the same amount, then Lock self.
                card(ARD_FEAINN_HEAVY_CAVALRY, CardScript.builder()
                        .flanking()
                        .turnEnd(ctx -> {
                            ctx.gainArmor(ctx.self(), 1);
                            ctx.then(1);
                        })
                        .step(1, ctx -> {
                            if (ctx.state().zoneOf(ctx.self()) == Zone.RANGED
                                    && ctx.state().armor(ctx.self()) >= HEAVY_CAVALRY_ARMOR) {
                                ctx.move(ctx.self(), Row.MELEE);
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            int armor = ctx.state().armor(ctx.self());
                            if (player == ctx.enemy() && ctx.state().sideOf(unit) == ctx.enemy()
                                    && ctx.zone() == Zone.MELEE && armor > 0) {
                                ctx.loseArmor(ctx.self(), armor);
                                ctx.damage(unit, armor);
                                ctx.give(ctx.self(), Status.LOCK);
                            }
                        })),
                // Exposed: Boost the highest-power enemy unit by 3.
                card(ARD_FEAINN_TORTOISE, CardScript.builder()
                        .exposed(ctx -> Targets.highestEnemy(ctx).ifPresent(id -> ctx.boost(id, 3)))),
                // Assimilate 2.
                card(GLYNNIS_AEP_LOERNACH, Abilities.assimilate(2, CardScript.builder())),
                // Boost an allied unit by 4 and give it 2 Armor. If it's a Soldier, boost by 6 and give 2 Armor instead.
                card(BATTLE_PREPARATION, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, ctx.state().hasCategory(target, "Soldier") ? 6 : 4);
                            ctx.gainArmor(target, 2);
                        })));
    }

    /// Sets the card's counter to the current turn.
    private static void markTurn(EffectContext ctx) {
        ctx.addCounter(ctx.self(), ctx.state().turn() - ctx.counter());
    }
}
