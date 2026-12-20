package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Northern Realms cards of the Uroboros set (ADR 0030; King Demavend III: ADR 0034). Sigismund
/// Dijkstra knows a boost's source (ADR 0031).
public final class NorthernRealmsUroborosCards {

    public static final int DRAKENBORG = 203223;
    public static final int REDANIAN_SECRET_SERVICE = 203224;
    public static final int REDANIAN_AGENT = 203225;
    public static final int RAVANEN_KIMBOLT = 203257;
    public static final int FLOTSAM = 203260;
    public static final int SHIP_BALLISTA = 203261;
    public static final int PRINCESS_ADDA = 203281;
    public static final int SIGISMUND_DIJKSTRA = 203222;
    public static final int KING_DEMAVEND_III = 203258;
    public static final int ONAGER = 203262;
    public static final int BERNARD_LOREDO = 203259;

    private static final int AGENT_COOLDOWN = 2;
    private static final int DEMAVEND_CARDS = 3;
    private static final int DEMAVEND_COOLDOWN = 4;
    private static final int DEMAVEND_BANISH = 80;
    private static final int DEMAVEND_PLAY = 81;
    private static final int RAVANEN_BOOSTS = 3;
    private static final int SHIP_BALLISTA_DAMAGE = 2;
    /// Ship Ballista's counter is `turn * ORDERS + Orders used that turn`.
    private static final int ORDERS = 64;
    private static final String CURSED = "Cursed";

    private NorthernRealmsUroborosCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        ReactionAbility adda = (ctx, _, unit, _) -> {
            var state = ctx.state();
            if (unit != ctx.self() && state.activePlayer() == ctx.side() && state.hasCategory(unit, CURSED)
                    && ctx.counter() != state.turn()) {
                ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                ctx.boost(ctx.self(), state.def(unit).power());
            }
        };
        return List.of(
                // Resilience. Deploy: Summon a unit from your deck to this row and Lock it. Order: Give an allied
                // unit Vitality 0. Increase this value by the amount of boost that was on the Summoned unit. (The
                // counter keeps that boost.)
                card(DRAKENBORG, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deployTarget(Targets::deckUnits, (ctx, unit) -> {
                            ctx.addCounter(ctx.self(), boost(ctx.state(), unit) - ctx.counter());
                            ctx.summonFrom(unit, Zone.DECK, ctx.row().orElseThrow(), -1);
                            ctx.give(unit, Status.LOCK);
                        })
                        .order(OrderSpec.once(), (state, self) -> state.counter(self) > 0, ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, unit) -> ctx.giveVitality(unit, ctx.counter()))),
                // Zeal. Order: Purify an allied unit. If you do not control Redanian Secret Service, when an allied
                // unit gains a status, Summon self from your deck to its row.
                card(REDANIAN_SECRET_SERVICE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, unit) -> ctx.purify(unit))
                        .wheneverIn(Zone.DECK, Reaction.STATUS_GAINED, (ctx, side, unit, _) -> {
                            if (side == ctx.side() && !Conditions.controls(ctx, REDANIAN_SECRET_SERVICE)) {
                                Board.rowOf(ctx.state(), unit).ifPresent(row -> ctx.summonFrom(ctx.self(), Zone.DECK, row, -1));
                            }
                        })),
                // Veil. Order: Boost a unit in your deck by 1. Cooldown: 2
                card(REDANIAN_AGENT, CardScript.builder()
                        .statuses(Status.VEIL)
                        .orderTarget(OrderSpec.cooldown(AGENT_COOLDOWN), Targets::deckUnits,
                                (ctx, unit) -> ctx.boost(unit, 1))),
                // Deploy: Boost 3 bronze units in your deck by 1. The first time an allied unit uses its Order each
                // turn, Summon a random unit with the same power from your deck to this row. (Random deck units;
                // the counter keeps the turn of the last Summon.)
                card(RAVANEN_KIMBOLT, CardScript.builder()
                        .deploy(ctx -> ctx.random(Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                RAVANEN_BOOSTS).forEach(unit -> ctx.boost(unit, 1)))
                        .whenever(Reaction.ORDER_USED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.zoneOf(unit).isRow() && Targets.unit(state, unit)
                                    && ctx.counter() != state.turn()) {
                                ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                                int power = state.power(unit);
                                ctx.random(Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.power(id) == power))
                                        .ifPresent(match -> ctx.summonFrom(match, Zone.DECK, ctx.row().orElseThrow(), -1));
                            }
                        })),
                // Resilience. Deploy: Create a bronze Northern Realms unit with an Order ability. Order: Refresh an
                // allied bronze unit's Order, then give it Zeal.
                card(FLOTSAM, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.unit()).and(Sources.faction(Faction.NORTHERN_REALMS))
                                .and(Sources.keyword("order"))), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> ctx.allyUnits().stream().filter(id -> Targets.bronze(ctx.state(), id)
                                && ctx.script(id).map(s -> s.has(Trigger.ORDER)).orElse(false)).toList(), (ctx, unit) -> {
                            ctx.resetOrder(unit);
                            ctx.give(unit, Status.ZEAL);
                        })),
                // Order: Damage an enemy unit by 2, then boost a random non-boosted unit in your deck by the excess
                // damage dealt. Increase the damage for each time you used an Order ability this turn. (Orders it
                // saw on the board, this one included: reactions to an Order resolve before its ability.)
                card(SHIP_BALLISTA, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1, SHIP_BALLISTA_DAMAGE + ordersThisTurn(ctx)))
                        .choice(1, Targets::enemyUnit, (ctx, unit) -> ctx.damage(unit, ctx.memo()))
                        .deathblow((ctx, kill) -> {
                            if (kill.excess() > 0) {
                                ctx.random(Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && !Board.isBoosted(s, id)))
                                        .ifPresent(unit -> ctx.boost(unit, kill.excess()));
                            }
                        })
                        .whenever(Reaction.ORDER_USED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                int turn = ctx.state().turn();
                                int next = ctx.counter() / ORDERS == turn ? ctx.counter() + 1 : turn * ORDERS + 1;
                                ctx.addCounter(ctx.self(), next - ctx.counter());
                            }
                        })),
                // Deploy (Devotion): Gain Immunity. The first time a Cursed unit enters the battlefield during your
                // turn, boost self by its base power. (Played or Spawned; the counter keeps the turn.)
                card(PRINCESS_ADDA, CardScript.builder()
                        .deploy(ctx -> {
                            if (Conditions.devotion(ctx)) {
                                ctx.give(ctx.self(), Status.IMMUNITY);
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, adda)
                        .whenever(Reaction.UNIT_SPAWNED, adda)),
                // Order: Play a boosted unit from your deck. While in deck, whenever this unit receives a boost from
                // other abilities, boost self by the same amount.
                card(SIGISMUND_DIJKSTRA, CardScript.builder()
                        .orderTarget(OrderSpec.once(),
                                ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && Board.isBoosted(s, id)),
                                (ctx, unit) -> ctx.playFromDeck(unit))
                        .wheneverIn(Zone.DECK, Reaction.BOOSTED_BY_OTHER, (ctx, _, unit, amount) -> {
                            if (unit == ctx.self()) {
                                ctx.boost(ctx.self(), amount);
                            }
                        })),
                // Whenever you use an Order ability, damage a random enemy unit by 1.
                card(ONAGER, CardScript.builder()
                        .whenever(Reaction.ORDER_USED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Order: Duel a random enemy unit.
                card(BERNARD_LOREDO, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.random(ctx.enemyUnits()).ifPresent(ctx::duel))));
    }

    /// How far a card's power is above its base power (0 when it isn't).
    private static int boost(GameView state, int card) {
        return Math.max(0, state.power(card) - state.def(card).power());
    }

    private static int ordersThisTurn(EffectContext ctx) {
        return ctx.counter() / ORDERS == ctx.state().turn() ? ctx.counter() % ORDERS : 0;
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: Banish 3 cards from your deck. Order: Play a base copy of one of them, then remove it from
                // the list. Cooldown: 4 (He remembers the banished cards; the 3 are chosen.)
                card(KING_DEMAVEND_III, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(DEMAVEND_BANISH, DEMAVEND_CARDS))
                        .choice(DEMAVEND_BANISH, EffectContext::deck, (ctx, card) -> {
                            ctx.banish(card);
                            ctx.remember(card);
                        })
                        .order(OrderSpec.cooldown(DEMAVEND_COOLDOWN), (state, self) -> !state.remembered(self).isEmpty(),
                                ctx -> ctx.choose(DEMAVEND_PLAY))
                        .choice(DEMAVEND_PLAY, ctx -> ctx.state().remembered(ctx.self()), (ctx, card) -> {
                            ctx.createAndPlay(ctx.state().def(card).id());
                            ctx.forget(card);
                        })));
    }
}
