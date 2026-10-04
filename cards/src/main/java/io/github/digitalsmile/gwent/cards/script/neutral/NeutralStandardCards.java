package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Neutral cards that need only the engine's existing primitives (M2 batch 5), their tokens
/// included. Each entry quotes the card text it implements.
public final class NeutralStandardCards {

    public static final int CLEAR_SKIES = 113303;
    public static final int ADRENALINE_RUSH = 113307;
    public static final int EPIDEMIC = 113308;
    public static final int LACERATE = 153301;
    public static final int COW = 201576;
    public static final int ROCK_BARRAGE = 201647;
    public static final int SANDSTORM = 202205;
    public static final int INSPIRATIONAL_BALLAD = 202212;
    public static final int CARAVAN_GUARD = 202485;
    public static final int WITCHER_STUDENT = 202787;
    public static final int YENNEFER_OF_VENGERBERG = 112108;
    public static final int ZOLTAN_SCOUNDREL = 112109;
    public static final int DUDA_COMPANION = 112403;
    public static final int DUDA_AGITATOR = 112404;
    public static final int CARETAKER = 132106;
    public static final int KORATHI_HEATWAVE = 200018;
    public static final int AGUARA = 200062;
    public static final int NIVELLEN = 200089;
    public static final int LAMBERT_SWORDMASTER = 200235;
    public static final int GERMAIN_PIQUANT = 200523;
    public static final int DANDELION_VAINGLORY = 201774;
    public static final int CURSE_OF_CORRUPTION = 202204;
    public static final int TRIANGLE_WITHIN_A_TRIANGLE = 202783;
    public static final int LEO = 202785;

    private static final List<String> BALLAD_CATEGORIES = List.of("Witcher", "Dwarf", "Human", "Vampire");

    private NeutralStandardCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Boost all units on an allied row by 1.
                card(CLEAR_SKIES, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.boost(id, 1)))),
                // Boost an allied unit by 8 if there are no other units on that row.
                card(ADRENALINE_RUSH, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target).orElseThrow();
                            if (Board.row(ctx.state(), ctx.state().sideOf(target), row).size() == 1) {
                                ctx.boost(target, 8);
                            }
                        })),
                // Destroy a 4-provision cost unit.
                card(EPIDEMIC, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::anyUnit, (s, id) -> s.def(id).provision() == 4),
                                (ctx, target) -> ctx.destroy(target))),
                // Damage all units on a row by 2.
                card(LACERATE, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.damage(id, 2)))),
                // Doomed.
                card(COW, CardScript.builder().statuses(Status.DOOMED)),
                // Damage an enemy unit by 4 and move it to the other row.
                card(ROCK_BARRAGE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target).orElseThrow();
                            ctx.damage(target, 4);
                            ctx.move(target, row.other());
                        })),
                // Damage units at both ends of an enemy row by 3.
                card(SANDSTORM, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            var units = ctx.unitsOn(row);
                            if (!units.isEmpty()) {
                                ctx.damage(units.getFirst(), 3);
                                if (units.size() > 1) {
                                    ctx.damage(units.getLast(), 3);
                                }
                            }
                        })),
                // Give Vitality (6) to a random allied Witcher, Dwarf, Human, and Vampire.
                card(INSPIRATIONAL_BALLAD, CardScript.builder()
                        .deploy(ctx -> BALLAD_CATEGORIES.forEach(category -> ctx.random(
                                Targets.alliedWithCategory(ctx, category)).ifPresent(id -> ctx.giveVitality(id, 6))))),
                // Deploy: Damage an enemy unit by 1. Increase this damage by 1 for every 3 power the target has.
                card(CARAVAN_GUARD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 1 + ctx.state().power(target) / 3))),
                // Doomed.
                card(WITCHER_STUDENT, CardScript.builder()
                        .statuses(Status.DOOMED)),
                // Deploy (Melee): Damage all other units by 2. Deploy (Ranged): Boost all other units by 2.
                card(YENNEFER_OF_VENGERBERG, CardScript.builder()
                        .deploy(ctx -> {
                            boolean melee = ctx.row().orElseThrow() == Row.MELEE;
                            ctx.otherUnits().forEach(id -> {
                                if (melee) {
                                    ctx.damage(id, 2);
                                } else {
                                    ctx.boost(id, 2);
                                }
                            });
                        })),
                // Deploy (Melee): Spawn and play Duda: Agitator. Deploy (Ranged): Spawn and play Duda: Companion.
                card(ZOLTAN_SCOUNDREL, CardScript.builder()
                        .deploy(ctx -> ctx.createAndPlay(ctx.row().orElseThrow() == Row.MELEE ? DUDA_AGITATOR
                                : DUDA_COMPANION))),
                // Doomed. Boost all units on a row by 1.
                card(DUDA_COMPANION, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.boost(id, 1)))),
                // Doomed. Damage all units on a row by 1.
                card(DUDA_AGITATOR, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.damage(id, 1)))),
                // Zeal. Order: Purify a unit. Cooldown: 2.
                card(CARETAKER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.purify(target))),
                // Banish a unit or an artifact.
                card(KORATHI_HEATWAVE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> {
                            var cards = new ArrayList<>(Board.cards(ctx.state(), 0));
                            cards.addAll(Board.cards(ctx.state(), 1));
                            return cards.stream().filter(id -> ctx.state().def(id).type() == CardType.UNIT
                                    || ctx.state().def(id).type() == CardType.ARTIFACT).toList();
                        }, (ctx, target) -> ctx.banish(target))),
                // Deploy (Melee): Lock a unit. Deploy (Ranged): Remove a unit's Lock.
                card(AGUARA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))
                        .choice(2, Targets.where(Targets::anyUnit, (s, id) -> s.hasStatus(id, Status.LOCK)),
                                (ctx, target) -> ctx.remove(target, Status.LOCK))),
                // Deploy: Move all units on an enemy row to the other row.
                card(NIVELLEN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> ctx.unitsOn(row)
                                .forEach(id -> ctx.move(id, Board.rowOf(ctx.state(), id).orElseThrow().other())))),
                // Deploy: Damage an enemy unit and all copies of that unit on your opponent's side by 2.
                card(LAMBERT_SWORDMASTER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.enemyUnits().stream()
                                .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                .forEach(id -> ctx.damage(id, 2)))),
                // Deploy: Spawn 2 Cows to the right, then Spawn 2 Cows to the left of this unit.
                // Order: Spawn a Cow on this row. Cooldown: 3.
                card(GERMAIN_PIQUANT, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            int side = ctx.state().sideOf(ctx.self());
                            int index = ctx.state().indexOf(ctx.self());
                            for (int i = 0; i < 2; i++) {
                                ctx.spawnAt(COW, side, row, index + 1);
                            }
                            for (int i = 0; i < 2; i++) {
                                ctx.spawnAt(COW, side, row, index);
                            }
                        })
                        .order(OrderSpec.cooldown(3), ctx -> ctx.row()
                                .ifPresent(row -> ctx.spawn(COW, ctx.state().sideOf(ctx.self()), row)))),
                // Deploy: Destroy an enemy Beast.
                card(DANDELION_VAINGLORY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.def(id).categories().contains("Beast")),
                                (ctx, target) -> ctx.destroy(target))),
                // Destroy the highest-power unit.
                card(CURSE_OF_CORRUPTION, CardScript.builder()
                        .deploy(ctx -> Board.highestPower(ctx.state(), ctx.allUnits()).stream().findFirst()
                                .ifPresent(ctx::destroy))),
                // Boost an allied unit by its provision cost, or damage an enemy unit by its provision cost.
                card(TRIANGLE_WITHIN_A_TRIANGLE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            int provision = ctx.state().def(target).provision();
                            if (ctx.state().sideOf(target) == ctx.side()) {
                                ctx.boost(target, provision);
                            } else {
                                ctx.damage(target, provision);
                            }
                        })),
                // Deploy: Boost self by 1 for each Witcher you control.
                card(LEO, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), Targets.alliedWithCategory(ctx, "Witcher").size()))));
    }
}
