package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NILFGAARD;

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
                unit(MANGONEL, "Mangonel", NILFGAARD, BRONZE, 4, 0, 4, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1
                                + (int) Board.adjacent(ctx.state(), target).stream()
                                .filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count()))),
                // Damage a unit by 6. Decrease the damage by 1 for each adjacent non-Spying unit.
                special(ASSASSINATION, "Assassination", NILFGAARD, BRONZE, 5, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 6
                                - (int) Board.adjacent(ctx.state(), target).stream()
                                .filter(id -> !ctx.state().hasStatus(id, Status.SPYING)).count()))),
                // Remove an enemy unit's Shield and damage it by 4, or give an allied unit a Shield and boost it by 4.
                special(TOURNEY_JOUST, "Tourney Joust", NILFGAARD, BRONZE, 4, CardScript.builder()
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
                unit(TOUSSAINTOIS_KNIGHT_ERRANT, "Toussaintois Knight-Errant", NILFGAARD, BRONZE, 3, 0, 4,
                        CardScript.builder()
                                .deploy(ctx -> ctx.choose(1))
                                .choice(1, Targets::enemyUnit,
                                        (ctx, target) -> ctx.damage(target, ctx.state().power(target) >= 6 ? 4 : 2))),
                // Boost an allied unit by 4 and give it 2 Armor. If it's a Soldier, boost by 6 and give 2 Armor instead.
                special(BATTLE_PREPARATION, "Battle Preparation", NILFGAARD, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, ctx.state().def(target).categories().contains("Soldier") ? 6 : 4);
                            ctx.gainArmor(target, 2);
                        })),
                // Deploy: If your opponent has won a round this game, Spawn and play Battle Preparation.
                unit(NAUZICAA_SERGEANT, "Nauzicaa Sergeant", NILFGAARD, BRONZE, 4, 0, 6, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.state().roundWins(ctx.enemy()) > 0) {
                                ctx.createAndPlay(BATTLE_PREPARATION);
                            }
                        })),
                // Boost an enemy unit by 3, then an allied unit by 9.
                special(BUHURT, "Buhurt", NILFGAARD, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.choose(2);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.boost(target, 3))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 9))),
                // Deploy: Purify all allied units on this row.
                unit(CEALLACH_DYFFRYN, "Ceallach Dyffryn", NILFGAARD, GOLD, 6, 0, 6, CardScript.builder()
                        .deploy(ctx -> ctx.thisRow().forEach(ctx::purify))),
                // Give Spying to an enemy unit and damage adjacent units by its power.
                special(TREASON, "Treason", NILFGAARD, GOLD, 7, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int power = ctx.state().power(target);
                            ctx.give(target, Status.SPYING);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.damage(id, power));
                        })),
                // Deploy (Melee): Destroy an enemy unit with 9 or more power. Deploy (Ranged): Destroy an enemy Witcher.
                unit(LEO_BONHART, "Leo Bonhart", NILFGAARD, GOLD, 3, 0, 10, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))
                        .choice(2, Targets.where(Targets::enemyUnit, (s, id) -> s.def(id).categories().contains("Witcher")),
                                (ctx, target) -> ctx.destroy(target))),
                // Disloyal. Deploy: Boost an allied unit by the combined power of units adjacent to self.
                unit(RAINFARN_OF_ATTRE, "Rainfarn of Attre", NILFGAARD, GOLD, 2, 0, 10, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.adjacent().stream()
                                .mapToInt(ctx.state()::power).sum()))),
                // Deploy: Boost an allied Soldier and all copies of it by 2.
                unit(VREEMDE, "Vreemde", NILFGAARD, GOLD, 4, 0, 6, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> s.def(id).categories().contains("Soldier")),
                                (ctx, target) -> ctx.allyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> ctx.boost(id, 2)))),
                // Deploy: Set a unit's power equal to its provision cost.
                unit(VIVIENNE_DE_TABRIS, "Vivienne de Tabris", NILFGAARD, GOLD, 4, 0, 8, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.setPower(target, ctx.state().def(target).provision()))),
                // Deploy: If you control a Vampire, gain Zeal. Order: Give an enemy unit Doomed. If it already
                // has a status, Lock it instead. If it already has more than 1 status, Poison it instead. Cooldown: 1.
                unit(PHILIPPE_VAN_MOORLEHEM, "Philippe van Moorlehem", NILFGAARD, GOLD, 5, 0, 9, CardScript.builder()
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
