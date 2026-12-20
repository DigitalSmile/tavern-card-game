package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MELEE_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.RANGED_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.SABER_TOOTH_TIGER_STEALTH;

/// The Scoia'tael cards of the Way of the Witcher set: the Cat School of Stygga Castle, witchers who
/// change rows at the end of the turn and strike from where they land, and the Saber-Tooth Tiger.
/// Saber-Tooth Tiger: Stealth is in [ScoiataelTokenCards]. Each entry quotes the card text it
/// implements. Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
///
/// "Move self to the other row and damage a random enemy unit on the opposite row": the opposite row
/// is the one facing the row the witcher landed on (the row it stands on when its move fizzled).
public final class ScoiataelWayOfTheWitcherCards {

    public static final int GEZRAS_OF_LEYDA = 202801;
    public static final int SABER_TOOTH_TIGER = 202802;
    public static final int STYGGA_CASTLE = 202803;
    public static final int BREHEN = 202804;
    public static final int GAETAN = 202805;
    public static final int CAT_WITCHER = 202806;
    public static final int CAT_WITCHER_MENTOR = 202807;
    public static final int CAT_WITCHER_SABOTEUR = 202808;
    public static final int CAT_WITCHER_ADEPT = 202809;
    public static final int MAKING_A_BOMB = 202810;

    private static final int GEZRAS_ADRENALINE = 3;
    private static final int STYGGA_MOVES = 3;
    private static final int BREHEN_ROW = 5;
    private static final int BREHEN_ADRENALINE = 3;
    private static final int BREHEN_ADRENALINE_ROW = 3;
    private static final int CAT_ADRENALINE = 3;
    private static final int CAT_ADRENALINE_DAMAGE = 2;
    private static final int MENTOR_ADRENALINE = 4;
    private static final int BOMB_DAMAGE = 4;
    private static final int BOMB_BLEEDING = 4;
    /// A card's own target or row question, the Order's question and Stygga Castle's creation.
    private static final int TARGET_STEP = 3;
    /// The continuation after a move ("then strike from the row it landed on"); its memo is 1 under
    /// Adrenaline, or the moved target.
    private static final int MOVED_STEP = 4;
    /// Gezras's continuation after moving to the Melee row.
    private static final int GEZRAS_DAMAGE_STEP = 5;

    private ScoiataelWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specials(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Move an enemy unit to the other row and give it Bleeding (4). If it's the only unit on that row,
                // damage it by 4 instead. (Alone on the row it was moved to, or stands on when the move fizzled.)
                card(MAKING_A_BOMB, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> {
                            ScoiataelStarterCards.moveToOtherRow(ctx, target);
                            ctx.then(MOVED_STEP, target);
                        })
                        .step(MOVED_STEP, ctx -> {
                            int target = ctx.memo();
                            if (!Board.isOnBoard(ctx.state(), target)) {
                                return;
                            }
                            if (rowOf(ctx.state(), target).size() == 1) {
                                ctx.damage(target, BOMB_DAMAGE);
                            } else {
                                ctx.giveBleeding(target, BOMB_BLEEDING);
                            }
                        })));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // At the end of your turn, move self to the other row and damage a random enemy unit on the opposite
                // row by 1. Adrenaline 3: Damage it by 2 instead.
                card(CAT_WITCHER, CardScript.builder()
                        .turnEnd(ctx -> {
                            ctx.row().ifPresent(row -> ctx.move(ctx.self(), row.other()));
                            ctx.then(MOVED_STEP, Conditions.adrenaline(ctx, CAT_ADRENALINE) ? 1 : 0);
                        })
                        .step(MOVED_STEP, ctx -> ctx.random(opposite(ctx))
                                .ifPresent(target -> ctx.damage(target, ctx.memo() == 1 ? CAT_ADRENALINE_DAMAGE : 1)))),
                // Deploy: Boost self by the number of other cards on this row. Adrenaline 4: Whenever a card enters
                // this row, boost self by 1. (Played, Spawned or moved onto the Mentor's row, artifacts too; a
                // Summon has no reaction and does not count. Adrenaline is checked as the card enters.)
                card(CAT_WITCHER_MENTOR, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), others(ctx).size()))
                        .whenever(Reaction.UNIT_PLAYED, entersRow())
                        .whenever(Reaction.ARTIFACT_PLAYED, entersRow())
                        .whenever(Reaction.UNIT_SPAWNED, entersRow())
                        .whenever(Reaction.UNIT_MOVED, entersRow())),
                // Deploy: Move an enemy unit to the leftmost position on its row and damage it by 1. Increase the
                // damage by 1 for each card it passed. (Each card to its left, artifacts too.)
                card(CAT_WITCHER_SABOTEUR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> {
                            int passed = ctx.state().indexOf(target);
                            ctx.moveInRow(target, -passed);
                            ctx.damage(target, 1 + passed);
                        })),
                // Deploy (Melee): Give an enemy unit Bleeding equal to the number of units on that unit's row. Deploy
                // (Ranged): Give an allied unit Vitality equal to the number of units on that unit's row.
                card(CAT_WITCHER_ADEPT, CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::enemyUnit,
                                (ctx, target) -> ctx.giveBleeding(target, rowOf(ctx.state(), target).size()))
                        .choice(RANGED_STEP, Targets::alliedUnit,
                                (ctx, target) -> ctx.giveVitality(target, rowOf(ctx.state(), target).size()))));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Melee: At the end of your turn, move self to the Ranged row and boost a random allied unit on this
                // row by 1. Ranged: At the end of your turn, move self to the Melee row and damage a random enemy unit
                // on the opposite row by 1. Adrenaline 3: Instead of a random unit, affect all other units on that row
                // instead. ("This row" is the row Gezras landed on; Adrenaline is checked before the move.)
                card(GEZRAS_OF_LEYDA, CardScript.builder()
                        .turnEnd(ctx -> {
                            int adrenaline = Conditions.adrenaline(ctx, GEZRAS_ADRENALINE) ? 1 : 0;
                            if (ctx.zone() == Zone.MELEE) {
                                ctx.move(ctx.self(), Row.RANGED);
                                ctx.then(MOVED_STEP, adrenaline);
                            } else {
                                ctx.move(ctx.self(), Row.MELEE);
                                ctx.then(GEZRAS_DAMAGE_STEP, adrenaline);
                            }
                        })
                        .step(MOVED_STEP, ctx -> affect(ctx, Board.isOnBoard(ctx.state(), ctx.self())
                                ? rowOf(ctx.state(), ctx.self()).stream().filter(id -> id != ctx.self()).toList()
                                : List.of(), unit -> ctx.boost(unit, 1)))
                        .step(GEZRAS_DAMAGE_STEP, ctx -> affect(ctx, opposite(ctx), unit -> ctx.damage(unit, 1)))),
                // Zeal. Order: Transform self into Saber-Tooth Tiger: Stealth.
                card(SABER_TOOTH_TIGER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), SABER_TOOTH_TIGER_STEALTH))),
                // Resilience. Deploy: Spawn and play a Cat Witcher Adept, Cat Witcher, Cat Witcher Mentor, or Cat
                // Witcher Saboteur. Order: Move 3 allied units to the other row.
                card(STYGGA_CASTLE, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(TARGET_STEP))
                        .creation(TARGET_STEP, Sources.cards(CAT_WITCHER_ADEPT, CAT_WITCHER, CAT_WITCHER_MENTOR,
                                CAT_WITCHER_SABOTEUR), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.chooseUpTo(TARGET_STEP, STYGGA_MOVES))
                        .choice(TARGET_STEP, EffectContext::allyUnits, ScoiataelStarterCards::moveToOtherRow)),
                // Deploy: Destroy the rightmost unit on an enemy row with at least 5 units. Adrenaline 3: Destroy the
                // rightmost unit on an enemy row with at least 3 units instead. (The player picks the row.)
                card(BREHEN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> {
                            int least = Conditions.adrenaline(ctx, BREHEN_ADRENALINE) ? BREHEN_ADRENALINE_ROW : BREHEN_ROW;
                            return ctx.rows(ctx.enemy()).stream().filter(code -> ctx.unitsOn(code).size() >= least).toList();
                        }, (ctx, code) -> ctx.destroy(ctx.unitsOn(code).getLast()))),
                // Deploy: Move all other cards from this row to the other row. Damage a random enemy unit for each
                // card moved by 1. (Left to right, artifacts too, until the other row is full; one random enemy per
                // card moved.)
                card(GAETAN, CardScript.builder()
                        .deploy(ctx -> {
                            var others = others(ctx);
                            others.forEach(id -> ctx.move(id, ctx.row().orElseThrow().other()));
                            ctx.then(MOVED_STEP, others.size());
                        })
                        .step(MOVED_STEP, ctx -> ctx.splitDamage(ctx.enemy(), ctx.memo() - others(ctx).size()))));
    }

    /// Gezras: `effect` on all `units` under Adrenaline (memo 1), else on a random one of them.
    private static void affect(EffectContext ctx, List<Integer> units, IntConsumer effect) {
        if (ctx.memo() == 1) {
            units.forEach(effect::accept);
        } else {
            ctx.random(units).ifPresent(effect::accept);
        }
    }

    /// "Whenever a card enters this row" under Adrenaline 4: another card arrived on the Mentor's row.
    private static ReactionAbility entersRow() {
        return (ctx, _, card, _) -> {
            var state = ctx.state();
            if (card != ctx.self() && state.zoneOf(card).isRow() && state.zoneOf(card) == state.zoneOf(ctx.self())
                    && state.sideOf(card) == state.sideOf(ctx.self()) && Conditions.adrenaline(ctx, MENTOR_ADRENALINE)) {
                ctx.boost(ctx.self(), 1);
            }
        };
    }

    /// The other cards on the card's row of the board, left to right; none off the board.
    private static List<Integer> others(EffectContext ctx) {
        var state = ctx.state();
        if (!Board.isOnBoard(state, ctx.self())) {
            return List.of();
        }
        return Arrays.stream(state.cards(state.sideOf(ctx.self()), state.zoneOf(ctx.self()))).boxed()
                .filter(id -> id != ctx.self()).toList();
    }

    /// The enemy units on the row facing the one the card stands on now; none off the board.
    private static List<Integer> opposite(EffectContext ctx) {
        var state = ctx.state();
        return Board.rowOf(state, ctx.self())
                .map(row -> Board.row(state, GameState.opponent(state.sideOf(ctx.self())), row))
                .orElse(List.of());
    }

    /// The units on a board unit's row.
    private static List<Integer> rowOf(GameView state, int id) {
        return Board.row(state, state.sideOf(id), Board.rowOf(state, id).orElseThrow());
    }
}
