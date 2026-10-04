package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Nilfgaard cards that need only the engine's existing primitives (M2 batch 5). Each entry
/// quotes the card text it implements.
public final class NilfgaardStandardCards {

    public static final int MANGONEL = 162317;
    public static final int ASSASSINATION = 200115;
    public static final int TOURNEY_JOUST = 202242;
    public static final int TOUSSAINTOIS_KNIGHT_ERRANT = 202243;
    public static final int BATTLE_PREPARATION = 202454;
    public static final int NAUZICAA_SERGEANT = 162309;
    public static final int BUHURT = 203143;
    public static final int CEALLACH_DYFFRYN = 162213;
    public static final int TREASON = 163101;
    public static final int LEO_BONHART = 200031;
    public static final int RAINFARN_OF_ATTRE = 200032;
    public static final int VREEMDE = 200050;
    public static final int VIVIENNE_DE_TABRIS = 202235;
    public static final int PHILIPPE_VAN_MOORLEHEM = 202545;

    private NilfgaardStandardCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Zeal. Order: Damage an enemy unit by 1. For each Spying unit adjacent to it, increase the
                // damage by 1. Charges: 2.
                card(MANGONEL, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1
                                + (int) Board.adjacent(ctx.state(), target).stream()
                                .filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count()))),
                // Damage a unit by 6. Decrease the damage by 1 for each adjacent non-Spying unit.
                card(ASSASSINATION, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 6
                                - (int) Board.adjacent(ctx.state(), target).stream()
                                .filter(id -> !ctx.state().hasStatus(id, Status.SPYING)).count()))),
                // Remove an enemy unit's Shield and damage it by 4, or give an allied unit a Shield and boost it by 4.
                card(TOURNEY_JOUST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            if (ctx.state().sideOf(target) == ctx.side()) {
                                ctx.give(target, Status.SHIELD);
                                ctx.boost(target, 4);
                            } else {
                                ctx.remove(target, Status.SHIELD);
                                ctx.damage(target, 4);
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. If it has at least 6 power, damage by 4 instead.
                card(TOUSSAINTOIS_KNIGHT_ERRANT, CardScript.builder()
                                .deploy(ctx -> ctx.choose(1))
                                .choice(1, Targets::enemyUnit,
                                        (ctx, target) -> ctx.damage(target, ctx.state().power(target) >= 6 ? 4 : 2))),
                // Boost an allied unit by 4 and give it 2 Armor. If it's a Soldier, boost by 6 and give 2 Armor instead.
                card(BATTLE_PREPARATION, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, ctx.state().def(target).categories().contains("Soldier") ? 6 : 4);
                            ctx.gainArmor(target, 2);
                        })),
                // Deploy: If your opponent has won a round this game, Spawn and play Battle Preparation.
                card(NAUZICAA_SERGEANT, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.state().roundWins(ctx.enemy()) > 0) {
                                ctx.createAndPlay(BATTLE_PREPARATION);
                            }
                        })),
                // Boost an enemy unit by 3, then an allied unit by 9.
                card(BUHURT, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.choose(2);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.boost(target, 3))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 9))),
                // Deploy: Purify all allied units on this row.
                card(CEALLACH_DYFFRYN, CardScript.builder()
                        .deploy(ctx -> ctx.thisRow().forEach(ctx::purify))),
                // Give Spying to an enemy unit and damage adjacent units by its power.
                card(TREASON, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int power = ctx.state().power(target);
                            ctx.give(target, Status.SPYING);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.damage(id, power));
                        })),
                // Deploy (Melee): Destroy an enemy unit with 9 or more power. Deploy (Ranged): Destroy an enemy Witcher.
                card(LEO_BONHART, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))
                        .choice(2, Targets.where(Targets::enemyUnit, (s, id) -> s.def(id).categories().contains("Witcher")),
                                (ctx, target) -> ctx.destroy(target))),
                // Disloyal. Deploy: Boost an allied unit by the combined power of units adjacent to self.
                card(RAINFARN_OF_ATTRE, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.adjacent().stream()
                                .mapToInt(ctx.state()::power).sum()))),
                // Deploy: Boost an allied Soldier and all copies of it by 2.
                card(VREEMDE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> s.def(id).categories().contains("Soldier")),
                                (ctx, target) -> ctx.allyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> ctx.boost(id, 2)))),
                // Deploy: Set a unit's power equal to its provision cost.
                card(VIVIENNE_DE_TABRIS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.setPower(target, ctx.state().def(target).provision()))),
                // Deploy: If you control a Vampire, gain Zeal. Order: Give an enemy unit Doomed. If it already
                // has a status, Lock it instead. If it already has more than 1 status, Poison it instead. Cooldown: 1.
                card(PHILIPPE_VAN_MOORLEHEM, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.otherAllyUnits().stream()
                                    .anyMatch(id -> ctx.state().def(id).categories().contains("Vampire"))) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int statuses = Integer.bitCount(ctx.state().statuses(target));
                            ctx.give(target, statuses == 0 ? Status.DOOMED : statuses == 1 ? Status.LOCK : Status.POISON);
                        })));
    }
}
