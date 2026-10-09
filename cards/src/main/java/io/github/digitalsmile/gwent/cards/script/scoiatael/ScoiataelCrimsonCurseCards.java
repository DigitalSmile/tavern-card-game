package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelKeywords.harmony;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelKeywords.trap;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.MELEE_STEP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.RANGED_STEP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DANA_MEADBH;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TREANT_MANTIS_STRIKE;

/// The Scoia'tael cards of the Crimson Curse set (ADR 0112): the Dryads and Treants of Brokilon and
/// the leader ability Call of Harmony. Dryad's Caress and Brokilon Sentinel, which base set cards
/// play, are in [ScoiataelTokenCards]. Each entry quotes the card text it implements.
/// Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
public final class ScoiataelCrimsonCurseCards {

    public static final int CALL_OF_HARMONY = 202188;

    public static final int FAUVE = 202263;
    public static final int THE_GREAT_OAK = 202264;
    public static final int WEEPING_WILLOW = 202265;
    public static final int WATER_OF_BROKILON = 202266;
    public static final int SIRSSA = 202267;
    public static final int TREANT_BOAR = 202268;
    public static final int DRYAD_GROVEKEEPER = 202270;
    public static final int TREANT_MANTIS_STALK = 202271;
    public static final int FOREST_WHISPERER = 202272;
    public static final int DRYAD_RANGER = 202274;
    public static final int DRYAD_MATRON = 202275;
    public static final int DRYAD_FLEDGLING = 202276;

    private static final String DRYAD = "Dryad";
    private static final String NATURE = "Nature";
    private static final int WATER_FLEDGLINGS = 2;
    private static final int SIRSSA_DAMAGE = 2;
    private static final int SIRSSA_BOOST = 2;
    private static final int BOAR_DAMAGE = 2;
    private static final int GROVEKEEPER_VITALITY = 2;
    private static final int GROVEKEEPER_BONDED_VITALITY = 4;
    private static final int WHISPERER_VITALITY = 3;
    private static final int RANGER_DAMAGE = 2;
    /// The question of an Order and of a card's second target.
    private static final int ORDER_STEP = 3;
    /// The continuation after a card's first target ("then boost …").
    private static final int THEN_STEP = 4;
    /// Sirssa's Deathblow question.
    private static final int DEATHBLOW_STEP = 5;

    private ScoiataelCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(leaders(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> leaders() {
        return List.of(
                // Order: Spawn and play Dana Méadbh.
                card(CALL_OF_HARMONY, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(DANA_MEADBH))));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Deploy: Gain Vitality (2). Bonded: Gain Vitality (4) instead.
                card(DRYAD_GROVEKEEPER, CardScript.builder()
                        .deploy(ctx -> ctx.giveVitality(ctx.self(),
                                Conditions.bonded(ctx) ? GROVEKEEPER_BONDED_VITALITY : GROVEKEEPER_VITALITY))),
                // Deploy (Melee): Poison an enemy unit. Order (Ranged): Give an allied unit Vitality (3).
                card(FOREST_WHISPERER, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(MELEE_STEP)))
                        .choice(MELEE_STEP, Targets::enemyUnit, EffectContext::poison)
                        .order(OrderSpec.once(), Abilities.ON_RANGED, ctx -> ctx.choose(ORDER_STEP))
                        .choice(ORDER_STEP, Targets::alliedUnit,
                                (ctx, target) -> ctx.giveVitality(target, WHISPERER_VITALITY))),
                // Harmony. Deploy (Melee): Damage an enemy unit by 2. Deploy (Ranged): Poison an enemy unit.
                card(DRYAD_RANGER, harmony(CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, RANGER_DAMAGE))
                        .choice(RANGED_STEP, Targets::enemyUnit, EffectContext::poison))),
                // At the end of your turn, move self to the rightmost position on this row, then boost the unit to
                // the left by 1. (The card to its left after the move; an artifact there is not boosted.)
                card(DRYAD_MATRON, CardScript.builder()
                        .turnEnd(ctx -> {
                            ctx.moveInRow(ctx.self(), ctx.state().rules().rowLimit());
                            ctx.then(THEN_STEP);
                        })
                        .step(THEN_STEP, ctx -> {
                            var state = ctx.state();
                            int index = state.indexOf(ctx.self());
                            if (state.zoneOf(ctx.self()).isRow() && index > 0) {
                                int left = state.cardAt(state.sideOf(ctx.self()), state.zoneOf(ctx.self()), index - 1);
                                if (state.def(left).type() == CardType.UNIT) {
                                    ctx.boost(left, 1);
                                }
                            }
                        })),
                // Harmony.
                card(DRYAD_FLEDGLING, harmony(CardScript.builder())));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Deploy: Play a Nature card from your deck.
                card(FAUVE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category(NATURE)), EffectContext::playFromDeck)),
                // Deploy: Damage an enemy unit by the number of cards to the left of Great Oak, then boost self by
                // the number of cards to the right of Great Oak. (Cards of its row, artifacts too; counted when
                // each part resolves; with no card to the left there is no target to pick.)
                card(THE_GREAT_OAK, CardScript.builder()
                        .deploy(ctx -> {
                            if (cardsLeft(ctx) > 0) {
                                ctx.choose(1);
                            }
                            ctx.then(THEN_STEP);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, cardsLeft(ctx)))
                        .step(THEN_STEP, ctx -> {
                            var state = ctx.state();
                            var zone = state.zoneOf(ctx.self());
                            if (zone.isRow()) {
                                ctx.boost(ctx.self(), state.zoneSize(state.sideOf(ctx.self()), zone) - cardsLeft(ctx) - 1);
                            }
                        })),
                // Harmony. Order (Melee): Boost self by the number of unique primary categories among units you
                // control. Deploy (Ranged): Poison an enemy unit.
                card(WEEPING_WILLOW, harmony(CardScript.builder()
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.boost(ctx.self(),
                                ScoiataelKeywords.primaryCategories(ctx.state(), ctx.allyUnits()).size()))
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(RANGED_STEP)))
                        .choice(RANGED_STEP, Targets::enemyUnit, EffectContext::poison))),
                // Spawn 2 Dryad Fledglings on an allied row.
                card(WATER_OF_BROKILON, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            var ref = RowRef.of(code);
                            for (int i = 0; i < WATER_FLEDGLINGS; i++) {
                                ctx.spawn(DRYAD_FLEDGLING, ref.side(), ref.row());
                            }
                        })),
                // Harmony. Deploy: Damage an enemy unit by 2 then boost a random unit in your hand by 2. Deathblow:
                // Boost a unit in your hand instead. (The counter marks a Deathblow until the boost; with no enemy
                // to damage the random boost still happens.)
                card(SIRSSA, harmony(CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(THEN_STEP);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, SIRSSA_DAMAGE))
                        .deathblow((ctx, _) -> {
                            ctx.addCounter(ctx.self(), 1);
                            ctx.choose(DEATHBLOW_STEP);
                        })
                        .choice(DEATHBLOW_STEP, ctx -> Board.handUnits(ctx.state(), ctx.side()),
                                (ctx, unit) -> ctx.boost(unit, SIRSSA_BOOST))
                        .step(THEN_STEP, ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                            } else {
                                ctx.random(Board.handUnits(ctx.state(), ctx.side()))
                                        .ifPresent(unit -> ctx.boost(unit, SIRSSA_BOOST));
                            }
                        }))),
                // Deploy: If you control a Dryad, gain Zeal. Order (Melee): Move self to the Ranged row, then Heal
                // self. Order (Ranged): Move self to the Melee row, then damage an enemy unit by 2. Cooldown: 1 (One
                // Order with one Cooldown; the row it is used from decides the effect.)
                card(TREANT_BOAR, CardScript.builder()
                        .deploy(ctx -> {
                            if (!Targets.alliedWithCategory(ctx, DRYAD).isEmpty()) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.cooldown(1), ctx -> {
                            if (ctx.zone() == Zone.MELEE) {
                                ctx.move(ctx.self(), Row.RANGED);
                                ctx.heal(ctx.self());
                            } else {
                                ctx.move(ctx.self(), Row.MELEE);
                                ctx.choose(ORDER_STEP);
                            }
                        })
                        .choice(ORDER_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, BOAR_DAMAGE))),
                // Ambush: When your opponent plays a unit on their side of the battlefield, Poison it and transform
                // self into Treant Mantis: Strike. Spring: Transform into Treant Mantis: Strike.
                card(TREANT_MANTIS_STALK, trap(ctx -> {
                    ctx.poison(ctx.memo());
                    ctx.transform(ctx.self(), TREANT_MANTIS_STRIKE);
                }, ctx -> ctx.transform(ctx.self(), TREANT_MANTIS_STRIKE))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy() && ctx.state().sideOf(unit) == ctx.enemy() && ctx.faceDown()) {
                                ctx.flip(ScoiataelKeywords.AMBUSH_STEP, unit);
                            }
                        })));
    }

    /// "The number of cards to the left of" the card on its row; 0 off the board.
    private static int cardsLeft(EffectContext ctx) {
        return ctx.state().zoneOf(ctx.self()).isRow() ? ctx.state().indexOf(ctx.self()) : 0;
    }
}
