package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Leaders;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.WITCHER_STUDENT;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.clash;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.damaged;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.SIREN_STEP;

/// The Way of the Witcher set's Skellige cards (slice 3c): the Bear School, witchers who wound
/// themselves for Adrenaline and armor, around their keep Haern Caduch. The Witcher Student is Neutral
/// (`NeutralStandardCards`). Each entry quotes the card text it implements.
public final class SkelligeWayOfTheWitcherCards {

    // specials and artifacts
    public static final int ARMOR_UP = 202820;
    public static final int HAERN_CADUCH = 202813;
    // bronzes
    public static final int BEAR_WITCHER = 202816;
    public static final int BEAR_WITCHER_MENTOR = 202817;
    public static final int BEAR_WITCHER_QUARTERMASTER = 202818;
    public static final int BEAR_WITCHER_ADEPT = 202819;
    // golds
    public static final int ARNAGHAD = 202811;
    public static final int DIRE_BEAR = 202812;
    public static final int GERD = 202814;
    public static final int JUNOD_OF_BELHAVEN = 202815;

    private static final int ARNAGHAD_ADRENALINE = 4;
    private static final int DIRE_BEAR_BERSERK = 7;
    private static final int HAERN_CADUCH_HEAL = 2;
    private static final int GERD_ADRENALINE = 3;
    private static final int BEAR_WITCHER_DAMAGE = 3;
    private static final int BEAR_WITCHER_ADRENALINE = 4;
    private static final int MENTOR_ADRENALINE = 3;
    private static final int QUARTERMASTER_CHARGES = 2;
    private static final int ADEPT_DAMAGE = 4;
    private static final int ARMOR_UP_DAMAGE = 2;
    private static final int ARMOR_UP_STUDENTS = 3;

    private SkelligeWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Damage an enemy unit by 2. Spawn 3 Witcher Students on the opposite row, damage them by 1, then
                // give them 1 Armor. (The allied row facing the target's row; without an enemy unit, nothing.)
                card(ARMOR_UP, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target).orElseThrow();
                            ctx.damage(target, raidDamage(ctx, ARMOR_UP_DAMAGE));
                            int first = Leaders.nextInstance(ctx);
                            for (int i = 0; i < ARMOR_UP_STUDENTS; i++) {
                                ctx.spawn(WITCHER_STUDENT, ctx.side(), row);
                            }
                            ctx.then(2, first);
                        })
                        .step(2, ctx -> {
                            var state = ctx.state();
                            int end = Math.min(state.instanceCount(), ctx.memo() + ARMOR_UP_STUDENTS);
                            for (int id = ctx.memo(); id < end; id++) {
                                if (Board.isOnBoard(state, id) && state.def(id).id() == WITCHER_STUDENT) {
                                    ctx.damage(id, 1);
                                    ctx.gainArmor(id, 1);
                                }
                            }
                        })),
                // Resilience. Deploy: Spawn and play a Bear Witcher Adept, Bear Witcher, Bear Witcher Mentor, or Bear
                // Witcher Quartermaster. Order: Heal the adjacent units by 2.
                card(HAERN_CADUCH, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(BEAR_WITCHER_ADEPT, BEAR_WITCHER, BEAR_WITCHER_MENTOR,
                                BEAR_WITCHER_QUARTERMASTER), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> adjacentUnits(ctx).forEach(id -> ctx.heal(id, HAERN_CADUCH_HEAL)))),
                // Deploy: Damage self by 3. Adrenaline 4: Damage self and an enemy unit by 3 instead.
                card(BEAR_WITCHER, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.damage(ctx.self(), BEAR_WITCHER_DAMAGE);
                            if (Conditions.adrenaline(ctx, BEAR_WITCHER_ADRENALINE)) {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, BEAR_WITCHER_DAMAGE))),
                // Deploy: Boost self by 1 for each damaged allied unit. Adrenaline 3: Boost self by 1 for each damaged
                // unit instead.
                card(BEAR_WITCHER_MENTOR, CardScript.builder()
                        .deploy(ctx -> {
                            var units = Conditions.adrenaline(ctx, MENTOR_ADRENALINE) ? ctx.allUnits() : ctx.allyUnits();
                            int count = (int) units.stream().filter(id -> damaged(ctx.state(), id)).count();
                            if (count > 0) {
                                ctx.boost(ctx.self(), count);
                            }
                        })),
                // Zeal. Order: Damage an allied unit by 1, then Spawn a Witcher Student on this row. Charges: 2
                card(BEAR_WITCHER_QUARTERMASTER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(QUARTERMASTER_CHARGES), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.damage(target, 1);
                            ctx.spawn(WITCHER_STUDENT, ctx.side(), ctx.row().orElseThrow());
                        })),
                // Deploy: Damage self by 4. At the end of your turn, Heal self by 1. While not damaged, gain 1 Armor
                // instead.
                card(BEAR_WITCHER_ADEPT, CardScript.builder()
                        .deploy(ctx -> ctx.damage(ctx.self(), ADEPT_DAMAGE))
                        .turnEnd(ctx -> {
                            if (damaged(ctx.state(), ctx.self())) {
                                ctx.heal(ctx.self(), 1);
                            } else {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })),
                // Deploy: Gain 1 Armor for each damaged unit. Adrenaline 4: Whenever your opponent plays a unit on
                // their side of the battlefield, it Clashes with Arnaghad.
                card(ARNAGHAD, CardScript.builder()
                        .deploy(ctx -> {
                            int count = (int) ctx.allUnits().stream().filter(id -> damaged(ctx.state(), id)).count();
                            if (count > 0) {
                                ctx.gainArmor(ctx.self(), count);
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.enemy() && Board.isOnBoard(state, unit) && state.sideOf(unit) == ctx.enemy()
                                    && Conditions.adrenaline(ctx, ARNAGHAD_ADRENALINE)) {
                                clash(ctx, ctx.self(), unit);
                            }
                        })),
                // Units on this row and the opposite row can't be boosted. Berserk 7: Affects only the opposite row.
                card(DIRE_BEAR, CardScript.builder()
                        .blocksBoosts(SkelligeWayOfTheWitcherCards::direBearBlocks)),
                // Deploy: Spawn a Deafening Siren on the opposite row and damage all units on that row by 1.
                // Adrenaline 3: Spawn a Deafening Siren on the opposite row and damage it by 1 instead.
                card(GERD, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            if (Conditions.adrenaline(ctx, GERD_ADRENALINE)) {
                                SkelligeTokenCards.spawnWoundedSiren(ctx, ctx.enemy(), row);
                            } else {
                                ctx.spawn(DEAFENING_SIREN, ctx.enemy(), row);
                                ctx.then(1);
                            }
                        })
                        .step(1, ctx -> ctx.oppositeRow().forEach(id -> ctx.damage(id, 1)))
                        .step(SIREN_STEP, SkelligeTokenCards::damageSiren)),
                // Deploy: Destroy a damaged enemy unit.
                card(JUNOD_OF_BELHAVEN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, SkelligeKeywords::damaged),
                                (ctx, target) -> ctx.destroy(target))));
    }

    /// The units directly left and right of this board card, an artifact too (`Board.adjacent` sees units
    /// only).
    private static List<Integer> adjacentUnits(EffectContext ctx) {
        var state = ctx.state();
        var cards = Arrays.stream(state.cards(state.sideOf(ctx.self()), state.zoneOf(ctx.self()))).boxed().toList();
        int index = cards.indexOf(ctx.self());
        if (index < 0) {
            return List.of();
        }
        return Stream.of(index - 1, index + 1).filter(i -> i >= 0 && i < cards.size()).map(cards::get)
                .filter(id -> Targets.unit(state, id)).toList();
    }

    /// Dire Bear's aura: the units on its row and the opposite one, or only the opposite one while its power
    /// is 7 or lower (Berserk 7).
    private static boolean direBearBlocks(GameState state, int self, int target) {
        if (state.zoneOf(target) != state.zoneOf(self)) {
            return false;
        }
        return state.sideOf(target) != state.sideOf(self) || state.power(self) > DIRE_BEAR_BERSERK;
    }
}
