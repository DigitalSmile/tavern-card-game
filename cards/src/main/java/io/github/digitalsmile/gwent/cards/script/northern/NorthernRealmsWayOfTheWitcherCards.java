package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.WITCHER_STUDENT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.GRIFFIN_WITCHER;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.GRIFFIN_WITCHER_ADEPT;

/// Northern Realms cards of M2 slice 15 (ADR 0027): the Way of the Witcher set's unscripted
/// Northern Realms cards.
public final class NorthernRealmsWayOfTheWitcherCards {

    public static final int ERLAND_OF_LARVIK = 202821;
    public static final int ARCHGRIFFIN = 202822;
    public static final int KAER_SEREN = 202823;
    public static final int KELDAR = 202825;
    public static final int GRIFFIN_WITCHER_MENTOR = 202827;
    public static final int GRIFFIN_WITCHER_RANGER = 202828;

    private static final int ERLAND_ADRENALINE = 3;
    private static final int KAER_SEREN_BOOST = 3;
    private static final int KELDAR_ADRENALINE = 4;
    private static final int MENTOR_ADRENALINE = 4;

    private NorthernRealmsWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Boost all units in your deck by 1. Adrenaline 3: Also gain Immunity. Order: Remove boosts
                // from all units in your deck, then boost this unit by the same amount.
                card(ERLAND_OF_LARVIK, CardScript.builder()
                        .deploy(ctx -> {
                            Targets.deckUnits(ctx).forEach(unit -> ctx.boost(unit, 1));
                            if (Conditions.adrenaline(ctx, ERLAND_ADRENALINE)) {
                                ctx.give(ctx.self(), Status.IMMUNITY);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> {
                            int total = 0;
                            for (int unit : Targets.deckUnits(ctx)) {
                                int boost = boost(ctx, unit);
                                if (boost > 0) {
                                    ctx.reset(unit);
                                    total += boost;
                                }
                            }
                            if (total > 0) {
                                ctx.boost(ctx.self(), total);
                            }
                        })),
                // At the end of the round, shuffle this card back into your deck, keeping its boost.
                card(ARCHGRIFFIN, CardScript.builder()
                        .roundEnd(ctx -> {
                            int power = ctx.state().power(ctx.self());
                            ctx.shuffleIntoDeck(ctx.self());
                            if (boost(ctx, ctx.self()) > 0) {
                                ctx.setPower(ctx.self(), power);
                            }
                        })),
                // Resilience. Deploy: Spawn and play a Griffin Witcher Adept, Griffin Witcher, Griffin Witcher
                // Mentor, or Griffin Witcher Ranger. Order: Boost a unit in your deck by 3.
                card(KAER_SEREN, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(GRIFFIN_WITCHER_ADEPT, GRIFFIN_WITCHER, GRIFFIN_WITCHER_MENTOR,
                                GRIFFIN_WITCHER_RANGER), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::deckUnits, (ctx, unit) -> ctx.boost(unit, KAER_SEREN_BOOST))),
                // Whenever you play a special card, Spawn a Witcher Student on this row. Adrenaline 4: At the end of
                // your turn, Spawn a Witcher Student on this row.
                card(KELDAR, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.spawn(WITCHER_STUDENT, ctx.side(), ctx.row().orElseThrow());
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.adrenaline(ctx, KELDAR_ADRENALINE)) {
                                ctx.spawn(WITCHER_STUDENT, ctx.side(), ctx.row().orElseThrow());
                            }
                        })),
                // Deploy: Draw your top unit and boost it by 1, then shuffle a card from your hand back into your
                // deck. Adrenaline 4: Draw your top 2 units and boost them by 1, then shuffle 2 cards from your hand
                // back into your deck instead.
                card(GRIFFIN_WITCHER_MENTOR, CardScript.builder()
                        .deploy(ctx -> {
                            int count = Conditions.adrenaline(ctx, MENTOR_ADRENALINE) ? 2 : 1;
                            for (int unit : Targets.topUnits(ctx, ctx.side(), count)) {
                                ctx.drawCard(unit);
                                ctx.boost(unit, 1);
                            }
                            ctx.then(1, count);
                        })
                        .step(1, ctx -> ctx.chooseUpTo(2, ctx.memo()))
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))),
                // Formation. Deploy: Boost self by 1 for each unit on an enemy row. Order: Transfer all boost from
                // self to an allied unit.
                card(GRIFFIN_WITCHER_RANGER, CardScript.builder()
                        .deploy(ctx -> {
                            Abilities.formation().run(ctx);
                            ctx.chooseRow(1);
                        })
                        .choice(1, ctx -> ctx.rows(ctx.enemy()),
                                (ctx, row) -> ctx.boost(ctx.self(), ctx.unitsOn(row).size()))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> {
                            int boost = boost(ctx, ctx.self());
                            if (boost > 0) {
                                ctx.boost(target, boost);
                                ctx.reset(ctx.self());
                            }
                        })));
    }

    /// How far a card's power is above its base power (0 when it isn't).
    private static int boost(EffectContext ctx, int card) {
        return Math.max(0, ctx.state().power(card) - ctx.state().def(card).power());
    }
}
