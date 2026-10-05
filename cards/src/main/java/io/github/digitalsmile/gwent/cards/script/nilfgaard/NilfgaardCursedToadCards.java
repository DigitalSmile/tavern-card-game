package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Nilfgaard cards of M2 slice 19 (ADR 0031): the Cursed Toad set's unscripted Nilfgaard cards.
/// Waiting: Prophet (Lock on hand cards) and Torres var Emreis: Founder (Spying on deck cards, "up to 3"
/// as an optional choice) with his Highest Priest.
public final class NilfgaardCursedToadCards {

    public static final int OBSIDIAN_MIRROR = 203110;
    public static final int BEAUCLAIR = 203141;
    public static final int GUILLAUME_DE_LAUNFAL = 203142;
    public static final int ARD_FEAINN = 203191;

    private static final int MIRROR_COPIES = 3;
    private static final int GUILLAUME_GRACE = 14;
    private static final int ARD_FEAINN_LOOK = 2;
    private static final int ARD_FEAINN_BLEEDING = 2;
    private static final String KNIGHT = "Knight";
    private static final String AGENT = "Agent";
    private static final String ARISTOCRAT = "Aristocrat";

    private NilfgaardCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Spawn 1-power copies of 3 enemy bronze units on their opposite row.
                card(OBSIDIAN_MIRROR, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, MIRROR_COPIES))
                        .choice(1, Targets.where(Targets::enemyUnit, Targets::bronze), (ctx, unit) -> ctx.spawnAt(
                                ctx.state().def(unit).id(), ctx.side(), Board.rowOf(ctx.state(), unit).orElseThrow(), -1, 1))),
                // Resilience. Deploy: Set an allied unit's power to match the highest-power enemy unit. Order: Reset
                // the power of a unit.
                card(BEAUCLAIR, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> {
                            if (Targets.highestEnemy(ctx).isPresent()) {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> Targets.highestEnemy(ctx)
                                .ifPresent(enemy -> ctx.setPower(unit, ctx.state().power(enemy))))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::anyUnit, (ctx, unit) -> ctx.reset(unit))),
                // Deploy: Boost self by the number of allied Knights on this row, then boost self and an enemy unit by
                // half of both units' power. Order (Grace 14): Move all statuses from an enemy unit to self. (Half of
                // the sum, rounded down, each; Vitality and Bleeding are no statuses here.)
                card(GUILLAUME_DE_LAUNFAL, CardScript.builder()
                        .deploy(ctx -> {
                            int knights = (int) ctx.thisRow().stream()
                                    .filter(id -> id != ctx.self() && ctx.state().hasCategory(id, KNIGHT)).count();
                            ctx.boost(ctx.self(), knights);
                            ctx.choose(1);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, enemy) -> {
                            int half = (ctx.state().power(ctx.self()) + ctx.state().power(enemy)) / 2;
                            ctx.boost(ctx.self(), half);
                            ctx.boost(enemy, half);
                        })
                        .order(OrderSpec.once(), Abilities.grace(GUILLAUME_GRACE), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, enemy) -> {
                            for (var status : Status.values()) {
                                if (ctx.state().hasStatus(enemy, status)) {
                                    ctx.remove(enemy, status);
                                    ctx.give(ctx.self(), status);
                                }
                            }
                        })),
                // Resilience. Order: Look at the top 2 cards from your deck, and choose one to move to the bottom. If
                // it was an Agent, give an enemy unit Spying. If it was an Aristocrat, give an enemy unit Bleeding
                // (2). Whenever you play an Aristocrat, refresh the Order. While in deck, when you play a gold
                // Aristocrat, Summon self to your Melee row.
                card(ARD_FEAINN, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.topOfDeck(ctx, ctx.side(), ARD_FEAINN_LOOK), (ctx, card) -> {
                            ctx.putOnBottom(card);
                            if (ctx.state().hasCategory(card, AGENT)) {
                                ctx.choose(2);
                            }
                            if (ctx.state().hasCategory(card, ARISTOCRAT)) {
                                ctx.choose(3);
                            }
                        })
                        .choice(2, Targets::enemyUnit, (ctx, unit) -> ctx.give(unit, Status.SPYING))
                        .choice(3, Targets::enemyUnit, (ctx, unit) -> ctx.giveBleeding(unit, ARD_FEAINN_BLEEDING))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, ARISTOCRAT)) {
                                ctx.resetOrder(ctx.self());
                            }
                        })
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.hasCategory(unit, ARISTOCRAT)
                                    && state.def(unit).color() == CardColor.GOLD) {
                                ctx.summon(ctx.self(), Row.MELEE);
                            }
                        })));
    }
}
