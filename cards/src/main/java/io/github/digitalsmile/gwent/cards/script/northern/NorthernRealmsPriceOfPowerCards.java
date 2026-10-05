package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.RUNEWORD;

/// Northern Realms cards of M2 slice 17 (ADR 0029): the Price of Power set's unscripted Northern
/// Realms cards; Tissaia de Vries since slice 22 (ADR 0034).
public final class NorthernRealmsPriceOfPowerCards {

    public static final int CASTING_CONTEST = 202919;
    public static final int CHAPTER_OF_WIZARDS = 203049;
    public static final int RAFFARDS_VENGEANCE = 203050;
    public static final int TISSAIA_DE_VRIES = 202989;

    private static final String MAGE = "Mage";
    private static final String SOLDIER = "Soldier";
    private static final int CONTEST_BOOST = 5;
    private static final int RAFFARD_COOLDOWN = 5;
    private static final int RAFFARD_DAMAGE = 2;

    private NorthernRealmsPriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Boost an allied unit by 5. If it's bronze, reset its Order ability and give it Zeal.
                card(CASTING_CONTEST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> {
                            ctx.boost(unit, CONTEST_BOOST);
                            if (Targets.bronze(ctx.state(), unit)) {
                                ctx.resetOrder(unit);
                                ctx.give(unit, Status.ZEAL);
                            }
                        })),
                // Resilience. Deploy: Spawn and play Runeword. Order: Spawn on this row a base copy of the last bronze
                // allied Mage you played. (The counter keeps that card id, from the plays it saw.)
                card(CHAPTER_OF_WIZARDS, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.createAndPlay(RUNEWORD))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && Targets.bronze(state, unit) && state.hasCategory(unit, MAGE)) {
                                ctx.addCounter(ctx.self(), state.def(unit).id() - ctx.counter());
                            }
                        })
                        .order(OrderSpec.once(), (state, self) -> state.counter(self) > 0,
                                ctx -> ctx.spawn(ctx.counter(), ctx.side(), ctx.row().orElseThrow()))),
                // Order: Play a bronze unit from your hand, then draw a card. Cooldown: 5. Crew: Whenever you play a
                // unit next to this card, damage a random enemy unit by 2. Mages contribute to this card's Crew
                // ability.
                card(RAFFARDS_VENGEANCE, CardScript.builder()
                        .order(OrderSpec.cooldown(RAFFARD_COOLDOWN), ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, unit) -> ctx.playFromHand(unit))
                        .step(2, ctx -> ctx.draw(ctx.side()))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && Board.adjacent(ctx.state(), ctx.self()).contains(unit) && crew(ctx)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, RAFFARD_DAMAGE));
                            }
                        })));
    }

    /// `Crew` with Mages counting as Soldiers.
    private static boolean crew(EffectContext ctx) {
        var neighbours = Board.adjacent(ctx.state(), ctx.self());
        return Conditions.crew(ctx) || neighbours.size() == 2 && neighbours.stream()
                .allMatch(id -> ctx.state().hasCategory(id, SOLDIER) || ctx.state().hasCategory(id, MAGE));
    }

    /// Cards of M2 slice 22 (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: At the end of this turn, reset the Order of all allied Mages that used their Order during
                // this turn. (The counter keeps the turn she was deployed.)
                card(TISSAIA_DE_VRIES, CardScript.builder()
                        .deploy(ctx -> ctx.addCounter(ctx.self(), ctx.state().turn() - ctx.counter()))
                        .whenever(Reaction.TURN_ENDED, (ctx, _, _, _) -> {
                            var state = ctx.state();
                            if (ctx.counter() != state.turn()) {
                                return;
                            }
                            Arrays.stream(state.ordersThisTurn()).distinct()
                                    .filter(id -> state.zoneOf(id).isRow() && state.sideOf(id) == ctx.side()
                                            && state.hasCategory(id, MAGE))
                                    .forEach(ctx::resetOrder);
                        })));
    }
}
