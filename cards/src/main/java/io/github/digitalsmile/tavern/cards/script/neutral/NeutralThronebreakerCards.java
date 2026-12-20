package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Neutral cards of the Thronebreaker set (ADR 0032).
public final class NeutralThronebreakerCards {

    public static final int GIMPY_GERWIN = 202044;
    public static final int ELF_AND_ONION_SOUP = 202054;
    public static final int IVO_OF_BELHAVEN = 202064;
    public static final int GASCON = 202099;
    public static final int COUNT_CALDWELL = 202101;
    public static final int STRAYS_OF_SPALLA = 202121;
    public static final int EYCK_OF_DENESLE = 202098;
    public static final int PRINCE_VILLEM = 202100;
    public static final int XAVIER_LEMMENS = 202102;
    public static final int BOMB_HEAVER = 202122;

    private static final int GASCON_BOOST = 3;
    /// "The second copy of a Bonded unit this game".
    private static final int GASCON_COPY = 2;
    private static final int STRAYS_BOOST = 4;

    private NeutralThronebreakerCards() {
    }

    public static List<ScriptedCard> all() {
        ReactionAbility gascon = (ctx, player, unit, _) -> {
            var state = ctx.state();
            if (player == ctx.side() && Targets.bondedUnit(state, unit)
                    && state.timesPlayed(ctx.side(), state.def(unit).id()) == GASCON_COPY) {
                ctx.boost(ctx.self(), GASCON_BOOST);
            }
        };
        return List.of(
                // Whenever you play another unit, damage all enemy units with the same provision cost by 1.
                card(GIMPY_GERWIN, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player != ctx.side()) {
                                return;
                            }
                            int cost = ctx.state().def(unit).provision();
                            ctx.enemyUnits().stream().filter(id -> ctx.state().def(id).provision() == cost)
                                    .forEach(id -> ctx.damage(id, 1));
                        })),
                // Destroy 2 allied units of the same border color, then Create and play a unit of the same color
                // from your faction or neutrals. (The counter keeps the color's ordinal + 1 for the Create.)
                card(ELF_AND_ONION_SOUP, CardScript.builder()
                        .deployTarget(ctx -> ctx.allyUnits().stream()
                                        .filter(id -> !sameColor(ctx, id, id).isEmpty()).toList(),
                                (ctx, first) -> ctx.choose(2, first))
                        .choice(2, ctx -> sameColor(ctx, ctx.memo(), ctx.memo()), (ctx, second) -> {
                            int color = ctx.state().def(second).color().ordinal() + 1;
                            ctx.addCounter(ctx.self(), color - ctx.counter());
                            ctx.destroy(ctx.memo());
                            ctx.destroy(second);
                            ctx.create(3);
                        })
                        .creation(3, (ctx, catalog) -> {
                            var color = CardColor.values()[ctx.counter() - 1];
                            var faction = ctx.state().leader(ctx.side()).faction();
                            return catalog.creatable().stream()
                                    .filter(def -> def.type() == CardType.UNIT && def.color() == color
                                            && (def.faction() == faction || def.faction() == Faction.NEUTRAL))
                                    .toList();
                        }, (ctx, cardId) -> ctx.createAndPlay(cardId))),
                // Deploy: Boost self by 0. Increase this value for every card you played this round. (Not counting
                // Ivo himself.)
                card(IVO_OF_BELHAVEN, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), Math.max(0, ctx.state().playsThisRound(ctx.side()) - 1)))),
                // While in hand, deck, or on the battlefield, whenever you play the second copy of a Bonded unit this
                // game, boost self by 3.
                card(GASCON, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, gascon)
                        .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, gascon)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, gascon)),
                // At the end of your turn, move this unit to the row with the highest-power unit on the battlefield,
                // excluding self. If it changed sides, gain Spying. If it already had Spying, remove Spying
                // instead. (The step's memo is the side it started on.)
                card(COUNT_CALDWELL, CardScript.builder()
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            ctx.highestOne(ctx.otherUnits()).ifPresent(top -> {
                                int from = state.sideOf(ctx.self());
                                var row = Board.rowOf(state, top).orElseThrow();
                                if (state.sideOf(top) != from) {
                                    ctx.moveAcross(ctx.self());
                                }
                                ctx.move(ctx.self(), row);
                                ctx.then(1, from);
                            });
                        })
                        .step(1, ctx -> {
                            var state = ctx.state();
                            if (!state.zoneOf(ctx.self()).isRow() || state.sideOf(ctx.self()) == ctx.memo()) {
                                return;
                            }
                            if (state.hasStatus(ctx.self(), Status.SPYING)) {
                                ctx.remove(ctx.self(), Status.SPYING);
                            } else {
                                ctx.give(ctx.self(), Status.SPYING);
                            }
                        })),
                // Deploy: Shuffle a gold card from your hand into your deck, then draw a bronze card and boost self
                // by 4. Bonded: Boost self by 4 instead. (The topmost bronze card is drawn.)
                card(STRAYS_OF_SPALLA, CardScript.builder()
                        .deploy(ctx -> {
                            if (Conditions.bonded(ctx)) {
                                ctx.boost(ctx.self(), STRAYS_BOOST);
                                return;
                            }
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> s.def(id).color() == CardColor.GOLD),
                                (ctx, gold) -> ctx.shuffleIntoDeck(gold))
                        .step(2, ctx -> {
                            Targets.topOfDeck(ctx, ctx.side(), Targets::bronze).ifPresent(ctx::drawCard);
                            ctx.boost(ctx.self(), STRAYS_BOOST);
                        })),
                // Deploy: If you have a Dragon in your hand, gain Zeal. Order: Destroy an enemy unit with 9 or more power.
                card(EYCK_OF_DENESLE, CardScript.builder()
                        .deploy(ctx -> {
                            if (Conditions.inHand(ctx, "Dragon")) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .orderTarget(OrderSpec.once(), Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))),
                // Disloyal. Deploy: Play a random gold card from your deck.
                card(PRINCE_VILLEM, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.random(Targets.deck(ctx, (s, id) -> s.def(id).color() == CardColor.GOLD
                                && NeutralBaseSetCards.playable(s, id))).ifPresent(ctx::playFromDeck))),
                // Zeal. Order (Melee): Banish a card from your opponent's graveyard. Order (Ranged): Banish a card
                // from your graveyard. Cooldown: 1.
                card(XAVIER_LEMMENS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true), (ctx, target) -> ctx.banish(target))
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(), (_, _) -> true), (ctx, target) -> ctx.banish(target))),
                // Deploy: Damage an enemy unit by 1. If you have a Bomb in your hand, damage by 3 instead.
                card(BOMB_HEAVER, CardScript.builder()
                        .deployTarget(Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, Conditions.inHand(ctx, "Bomb") ? 3 : 1))));
    }

    /// Allied units other than `excluded` with the border color of `unit`.
    private static List<Integer> sameColor(EffectContext ctx, int unit, int excluded) {
        var color = ctx.state().def(unit).color();
        return ctx.allyUnits().stream().filter(id -> id != excluded && ctx.state().def(id).color() == color).toList();
    }
}
