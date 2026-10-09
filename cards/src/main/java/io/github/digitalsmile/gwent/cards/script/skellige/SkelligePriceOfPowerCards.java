package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Leaders;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScript.Availability;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;

/// The Price of Power set's Skellige cards (slice 3d): the Cult of the Sea, Rain and Storm, the Deafening Sirens
/// and Rioghan the Undying. Each entry quotes the card text it implements.
public final class SkelligePriceOfPowerCards {

    // specials
    public static final int TEARS_OF_SIREN = 202912;
    public static final int OFFERING_TO_THE_SEA = 202982;
    // bronzes
    public static final int MELUSINE_CULTIST = 202911;
    public static final int HAVFRUE_SINGER = 202983;
    public static final int HERMIT = 202984;
    public static final int MESSENGER_OF_THE_SEA = 203043;
    public static final int LITTLE_HAVFRUE = 203044;
    // golds
    public static final int FULMAR = 202909;
    public static final int BRIDE_OF_THE_SEA = 202910;
    public static final int MELUSINE = 202981;
    public static final int FUCUSYA = 203041;
    public static final int RIOGHAN_THE_UNDYING = 203042;

    /// The row question of the Orders that "Spawn Rain on an enemy row for 2 turns" ([#rainOrder]).
    private static final int RAIN_STEP = 2;

    private static final String ALCHEMY = "Alchemy";
    private static final String CULTIST = "Cultist";

    /// Offering to the Sea's continuation packs the allied targets and the Siren into one memo:
    /// `allies * SIREN_STRIDE + siren`.
    private static final int SIREN_STRIDE = 1 << 16;

    private static final int RAIN_TURNS = 2;
    private static final int BRIDE_PROVISION = 4;
    private static final int HAVFRUE_SINGER_HEAL = 2;
    private static final int HERMIT_SELF_DAMAGE = 4;
    private static final int HERMIT_BERSERK = 6;
    private static final int HERMIT_HEAL = 2;
    private static final int FUCUSYA_PROVISION = 10;
    private static final int LITTLE_HAVFRUE_BASE_POWER = 2;
    private static final int LITTLE_HAVFRUE_SELF_DAMAGE = 4;
    private static final int MELUSINE_SELF_DAMAGE = 2;

    /// `Order` availability: an enemy row has Rain (Fulmar's "Replace Rain on an enemy row").
    private static final Availability RAIN_ON_AN_ENEMY_ROW = (state, self) -> {
        int enemy = GameState.opponent(state.sideOf(self));
        for (var row : Row.values()) {
            if (state.rowEffect(enemy, row).equals(Optional.of(RowEffect.RAIN))) {
                return true;
            }
        }
        return false;
    };

    private SkelligePriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Spawn Rain on an enemy row for 2 turns, then Spawn a Deafening Siren on the opposite row.
                card(TEARS_OF_SIREN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            ctx.spawnRowEffect(row, RowEffect.RAIN, RAIN_TURNS);
                            ctx.spawn(DEAFENING_SIREN, ctx.side(), RowRef.of(row).row());
                        })),
                // Damage all units on the battlefield by 1, then Spawn a Deafening Siren on a random allied row and
                // boost it by the number of allied targets.
                card(OFFERING_TO_THE_SEA, CardScript.builder()
                        .deploy(ctx -> {
                            int allies = ctx.allyUnits().size();
                            ctx.allUnits().forEach(id -> ctx.damage(id, 1));
                            ctx.then(1, allies);
                        })
                        .step(1, ctx -> {
                            int siren = Leaders.nextInstance(ctx);
                            ctx.spawn(DEAFENING_SIREN, ctx.side(), Targets.randomRow(ctx));
                            ctx.then(2, ctx.memo() * SIREN_STRIDE + siren);
                        })
                        .step(2, ctx -> Leaders.boostSpawned(ctx, ctx.memo() % SIREN_STRIDE, ctx.memo() / SIREN_STRIDE))),
                // Order: Spawn Rain on an enemy row for 2 turns. At the end of your turn, if there is Rain on the
                // opposite row, boost the unit to the right by 1. If there is Storm on the opposite row, boost
                // adjacent units by 1 instead.
                card(MELUSINE_CULTIST, rainOrder(CardScript.builder())
                        .order(OrderSpec.once(), ctx -> ctx.chooseRow(RAIN_STEP))
                        .turnEnd(ctx -> {
                            var opposite = oppositeRowEffect(ctx);
                            if (opposite.equals(Optional.of(RowEffect.STORM))) {
                                ctx.adjacent().forEach(id -> ctx.boost(id, 1));
                            } else if (opposite.equals(Optional.of(RowEffect.RAIN))) {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Deploy: Heal an allied unit by 2. The first time you Heal an allied unit during your turn, Spawn a
                // Deafening Siren on this row. (The counter keeps the turn it last did; a Heal that restores nothing
                // is no Heal.)
                card(HAVFRUE_SINGER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.heal(target, HAVFRUE_SINGER_HEAL))
                        .whenever(Reaction.HEALED, (ctx, healer, unit, _) -> {
                            var state = ctx.state();
                            if (healer == ctx.side() && state.sideOf(unit) == ctx.side() && state.activePlayer() == ctx.side()
                                    && ctx.counter() != state.turn()) {
                                ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                                ctx.spawn(DEAFENING_SIREN, ctx.side(), ctx.row().orElseThrow());
                            }
                        })),
                // Deploy: Damage self by 4. Berserk 6: At the end of your turn, damage the unit to the right by 1,
                // then Heal self by 2.
                card(HERMIT, CardScript.builder()
                        .deploy(ctx -> ctx.damage(ctx.self(), HERMIT_SELF_DAMAGE))
                        .turnEnd(ctx -> {
                            if (ctx.state().power(ctx.self()) <= HERMIT_BERSERK) {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.damage(id, 1));
                                ctx.heal(ctx.self(), HERMIT_HEAL);
                            }
                        })),
                // Whenever Rain or Storm damages enemy units, boost self by the damage dealt. (Per unit hit; armor
                // the damage took counts.)
                card(MESSENGER_OF_THE_SEA, CardScript.builder()
                        .whenever(Reaction.ROW_EFFECT_DAMAGED, (ctx, side, _, packed) -> {
                            var effect = RowEffectHit.effect(packed);
                            if (side == ctx.enemy() && (effect == RowEffect.RAIN || effect == RowEffect.STORM)) {
                                ctx.boost(ctx.self(), RowEffectHit.dealt(packed));
                            }
                        })),
                // Deploy (Bonded): Increase this unit's base power by 2. Order: Damage self by 4 and Spawn Rain on an
                // enemy row for 2 turns.
                card(LITTLE_HAVFRUE, rainOrder(CardScript.builder())
                        .deploy(ctx -> {
                            if (Conditions.bonded(ctx)) {
                                ctx.increaseBasePower(ctx.self(), LITTLE_HAVFRUE_BASE_POWER);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> {
                            ctx.damage(ctx.self(), LITTLE_HAVFRUE_SELF_DAMAGE);
                            ctx.chooseRow(RAIN_STEP);
                        })),
                // Deploy: Spawn and play Tears of Siren. Order: Replace Rain on an enemy row with Storm of the same
                // duration. (The Order waits for Rain on an enemy row.)
                card(FULMAR, CardScript.builder()
                        .deploy(ctx -> ctx.createAndPlay(TEARS_OF_SIREN))
                        .order(OrderSpec.once(), RAIN_ON_AN_ENEMY_ROW, ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()).stream()
                                .filter(row -> rowEffect(ctx, row).equals(Optional.of(RowEffect.RAIN))).toList(), (ctx, row) -> {
                            var ref = RowRef.of(row);
                            ctx.spawnRowEffect(row, RowEffect.STORM, ctx.state().rowEffectTurns(ref.side(), ref.row()));
                        })),
                // Deploy: Play an Alchemy card from your graveyard with a provision cost 4 or less. Increase the cost
                // by the total duration of Rain and Storm on your opponent's side.
                card(BRIDE_OF_THE_SEA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1, BRIDE_PROVISION + enemyRainAndStormTurns(ctx)))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(),
                                (s, id) -> s.hasCategory(id, ALCHEMY) && s.def(id).provision() <= ctx.memo()),
                                EffectContext::playFromGraveyard)),
                // Deploy: Gain Veil. Order: Spawn Rain on an enemy row for 2 turns, then damage self by 2. At the end
                // of your turn, damage adjacent units by 1, then gain 1 base power for each unit damaged. If any unit
                // damaged was a Cultist, refresh this Order. (Each adjacent unit hit counts.)
                card(MELUSINE, rainOrder(CardScript.builder())
                        .deploy(ctx -> ctx.give(ctx.self(), Status.VEIL))
                        .order(OrderSpec.once(), ctx -> {
                            ctx.chooseRow(RAIN_STEP);
                            ctx.damage(ctx.self(), MELUSINE_SELF_DAMAGE);
                        })
                        .turnEnd(ctx -> {
                            var adjacent = ctx.adjacent();
                            adjacent.forEach(id -> ctx.damage(id, 1));
                            if (!adjacent.isEmpty()) {
                                ctx.increaseBasePower(ctx.self(), adjacent.size());
                            }
                            if (adjacent.stream().anyMatch(id -> ctx.state().hasCategory(id, CULTIST))) {
                                ctx.resetOrder(ctx.self());
                            }
                        })),
                // Deploy: Play a non-Neutral unit from your graveyard with a provision cost of 10 or less and give it
                // Doomed, then Spawn Rain on the opposite row with a duration equal to unused provisions. (Without a
                // unit, no Rain.)
                card(FUCUSYA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
                                && s.def(id).faction() != Faction.NEUTRAL && s.def(id).provision() <= FUCUSYA_PROVISION),
                                (ctx, unit) -> {
                                    ctx.give(unit, Status.DOOMED);
                                    ctx.playFromGraveyard(unit);
                                    int unused = FUCUSYA_PROVISION - ctx.state().def(unit).provision();
                                    if (unused > 0) {
                                        ctx.spawnRowEffect(new RowRef(ctx.enemy(), ctx.row().orElseThrow()).code(),
                                                RowEffect.RAIN, unused);
                                    }
                                })),
                // This card starts in your graveyard. When played or Summoned from the graveyard, trigger all
                // remaining Rain and Storm on your opponent's side of the battlefield. (Each turn they have left, one
                // after the other, melee first.)
                card(RIOGHAN_THE_UNDYING, CardScript.builder()
                        .startPlacement(ctx -> ctx.moveToGraveyard(ctx.self()))
                        .deploy(ctx -> {
                            if (ctx.playedFrom().equals(Optional.of(Zone.GRAVEYARD))) {
                                triggerRainAndStorm(ctx);
                            }
                        })
                        .summoned(ctx -> {
                            if (ctx.summonedFrom().equals(Optional.of(Zone.GRAVEYARD))) {
                                triggerRainAndStorm(ctx);
                            }
                        })));
    }

    /// Registers [#RAIN_STEP] on `script`: Rain for 2 turns on the enemy row picked.
    private static CardScript.Builder rainOrder(CardScript.Builder script) {
        return script.choice(RAIN_STEP, ctx -> ctx.rows(ctx.enemy()),
                (ctx, row) -> ctx.spawnRowEffect(row, RowEffect.RAIN, RAIN_TURNS));
    }

    /// The row effect on the row a [RowRef] code stands for.
    private static Optional<RowEffect> rowEffect(EffectContext ctx, int rowCode) {
        var ref = RowRef.of(rowCode);
        return ctx.state().rowEffect(ref.side(), ref.row());
    }

    /// The row effect on the enemy row opposite this board unit.
    private static Optional<RowEffect> oppositeRowEffect(EffectContext ctx) {
        var state = ctx.state();
        return Board.rowOf(state, ctx.self())
                .flatMap(row -> state.rowEffect(GameState.opponent(state.sideOf(ctx.self())), row));
    }

    /// The opponent's rows that carry Rain or Storm, melee first, as [RowRef] codes.
    private static List<Integer> enemyRainAndStorm(EffectContext ctx) {
        return ctx.rows(ctx.enemy()).stream().filter(row -> rowEffect(ctx, row)
                .filter(effect -> effect == RowEffect.RAIN || effect == RowEffect.STORM).isPresent()).toList();
    }

    /// "The total duration of Rain and Storm on your opponent's side".
    private static int enemyRainAndStormTurns(EffectContext ctx) {
        return enemyRainAndStorm(ctx).stream().mapToInt(row -> {
            var ref = RowRef.of(row);
            return ctx.state().rowEffectTurns(ref.side(), ref.row());
        }).sum();
    }

    /// Rioghan's "trigger all remaining Rain and Storm on your opponent's side": each such row effect acts once
    /// for every turn it has left.
    private static void triggerRainAndStorm(EffectContext ctx) {
        for (int row : enemyRainAndStorm(ctx)) {
            var ref = RowRef.of(row);
            for (int i = ctx.state().rowEffectTurns(ref.side(), ref.row()); i > 0; i--) {
                ctx.triggerRowEffect(row);
            }
        }
    }
}
