package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.Comparator;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.GERNICHORA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.GERNICHORAS_FRUIT;

/// The Monsters cards of the Price of Power set (the expansion's slice 3d): the Relict witches and Sabbath
/// ([MonstersKeywords#sabbath]). Gernichora, which Bloody Mistress becomes, is in [MonstersTokenCards]. Each entry
/// quotes the card text it implements.
public final class MonstersPriceOfPowerCards {

    public static final int SHE_WHO_KNOWS = 202921;
    public static final int RAT_CATCHERESS = 202922;
    public static final int GAN_CEANN = 202923;
    public static final int WITCH_APPRENTICE = 202924;
    public static final int BLOODY_MISTRESS = 202993;
    public static final int MAMMUNA = 202995;
    public static final int SELFEATER = 202996;
    public static final int BLEEDING_EFFIGY = 202997;
    public static final int YAGA = 203053;
    public static final int WITCHES_SABBATH = 203054;
    public static final int INCUBUS = 203055;
    public static final int LESSER_WITCH = 203056;

    private static final String RELICT = "Relict";

    private static final int GAN_CEANN_GROWTH = 2;
    private static final int APPRENTICE_BOOST = 2;
    private static final int YAGA_PROVISION = 4;
    private static final int YAGA_COOLDOWN = 2;
    private static final int SABBATH_SUMMONS = 3;

    private MonstersPriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        // Rat Catcheress and Selfeater: "Whenever you play a Relict, increase this unit's base power by 1."
        ReactionAbility relictPlayed = (ctx, player, unit, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(unit, RELICT)) {
                ctx.increaseBasePower(ctx.self(), 1);
            }
        };
        return List.of(
                // Sabbath: At the end of round, give Resilience to the highest base power unit on your side of the
                // battlefield. (Itself included; Sabbath is checked then.)
                card(SHE_WHO_KNOWS, CardScript.builder()
                        .roundEnd(ctx -> {
                            if (!MonstersKeywords.sabbath(ctx)) {
                                return;
                            }
                            var state = ctx.state();
                            int highest = ctx.allyUnits().stream().mapToInt(state::basePower).max().orElse(-1);
                            var tied = ctx.allyUnits().stream().filter(id -> state.basePower(id) == highest).toList();
                            Board.pickTied(state, tied).ifPresent(id -> ctx.give(id, Status.RESILIENCE));
                        })),
                // Whenever this unit is damaged, reduce its base power by 1. Sabbath: Cancel the ability above.
                // Whenever you play a Relict, increase this unit's base power by 1.
                card(RAT_CATCHERESS, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self() && !MonstersKeywords.sabbath(ctx)) {
                                ctx.increaseBasePower(ctx.self(), -1);
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, relictPlayed)),
                // Deploy: Increase this unit's base power by 2 for each adjacent Relict.
                card(GAN_CEANN, CardScript.builder()
                        .deploy(ctx -> {
                            int relicts = (int) ctx.adjacent().stream()
                                    .filter(id -> ctx.state().hasCategory(id, RELICT)).count();
                            if (relicts > 0) {
                                ctx.increaseBasePower(ctx.self(), GAN_CEANN_GROWTH * relicts);
                            }
                        })),
                // Sabbath: At the end of your turn, boost self by 2.
                card(WITCH_APPRENTICE, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (MonstersKeywords.sabbath(ctx)) {
                                ctx.boost(ctx.self(), APPRENTICE_BOOST);
                            }
                        })),
                // Sabbath: At the end of your turn, Spawn a Gernichora's Fruit on each sides of this unit and
                // transform self into Gernichora without changing power. (A full row takes fewer Fruits.)
                card(BLOODY_MISTRESS, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (!MonstersKeywords.sabbath(ctx)) {
                                return;
                            }
                            var state = ctx.state();
                            int side = state.sideOf(ctx.self());
                            var row = Board.rowOf(state, ctx.self()).orElseThrow();
                            int index = state.indexOf(ctx.self());
                            ctx.spawnAt(GERNICHORAS_FRUIT, side, row, index + 1);
                            ctx.spawnAt(GERNICHORAS_FRUIT, side, row, index);
                            transformKeepingPower(ctx, GERNICHORA);
                        })),
                // Zeal. Order: Banish a bronze unit from your graveyard and boost self by its power, then Summon a copy
                // of it from your deck to this row. Sabbath: Play the copy instead. (Its base power; the topmost copy;
                // Sabbath is checked after the boost.)
                card(MAMMUNA, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), MonstersPriceOfPowerCards::bronzeUnit),
                                (ctx, target) -> {
                                    ctx.banish(target);
                                    ctx.boost(ctx.self(), ctx.state().basePower(target));
                                    ctx.then(1, ctx.state().def(target).id());
                                })
                        .step(1, ctx -> Targets.topOfDeck(ctx, ctx.side(), (s, id) -> s.def(id).id() == ctx.memo())
                                .ifPresent(copy -> {
                                    if (MonstersKeywords.sabbath(ctx)) {
                                        ctx.playFromDeck(copy);
                                    } else if (Board.isOnBoard(ctx.state(), ctx.self())) {
                                        ctx.summonFrom(copy, Zone.DECK, Board.rowOf(ctx.state(), ctx.self()).orElseThrow(), -1);
                                    }
                                }))),
                // Order: Halve this unit's base power, then Spawn a copy with the same base power on this row. Whenever
                // you play a Relict, increase this unit's base power by 1. (Halves round down; a copy of 0 base power
                // is not spawned.)
                card(SELFEATER, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            var state = ctx.state();
                            int base = state.basePower(ctx.self());
                            int half = Abilities.half(state, base);
                            ctx.increaseBasePower(ctx.self(), half - base);
                            if (half > 0) {
                                int side = state.sideOf(ctx.self());
                                var row = Board.rowOf(state, ctx.self()).orElseThrow();
                                ctx.spawn(SELFEATER, side, row);
                                ctx.then(1, state.zoneSize(side, row.zone()));
                            }
                        })
                        .step(1, ctx -> {
                            var state = ctx.state();
                            int side = state.sideOf(ctx.self());
                            var zone = state.zoneOf(ctx.self());
                            if (!zone.isRow() || ctx.memo() >= state.zoneSize(side, zone)) {
                                return;
                            }
                            int copy = state.cardAt(side, zone, ctx.memo());
                            if (state.def(copy).id() == SELFEATER) {
                                ctx.increaseBasePower(copy, state.basePower(ctx.self()) - state.basePower(copy));
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, relictPlayed)),
                // Banish a bronze unit from your opponent's graveyard, then boost an allied unit by its power. If you
                // control Bloody Mistress or Gernichora, you may also target gold units. (Its base power.)
                card(BLEEDING_EFFIGY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> {
                            boolean gold = Conditions.controls(ctx, BLOODY_MISTRESS) || Conditions.controls(ctx, GERNICHORA);
                            return Targets.graveyard(ctx, ctx.enemy(),
                                    (s, id) -> Targets.unit(s, id) && (gold || Targets.bronze(s, id)));
                        }, (ctx, target) -> {
                            ctx.banish(target);
                            ctx.choose(2, ctx.state().basePower(target));
                        })
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.memo()))),
                // Deploy (Sabbath): Gain Zeal. Order: Consume a 4-provision cost unit, then increase the provision value
                // by 1. Cooldown: 2 (A unit on the board, either side; the counter keeps the increase.)
                card(YAGA, CardScript.builder()
                        .deploy(ctx -> {
                            if (MonstersKeywords.sabbath(ctx)) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.cooldown(YAGA_COOLDOWN), ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.otherUnits().stream()
                                .filter(id -> ctx.state().def(id).provision() == YAGA_PROVISION + ctx.counter()).toList(),
                                (ctx, target) -> {
                                    MonstersKeywords.consume(ctx, target);
                                    ctx.addCounter(ctx.self(), 1);
                                })),
                // Summon up to 3 highest-power units from your opponent's graveyard to an enemy row, then Summon as many
                // highest-power non-Neutral units from your graveyard to the opposite row and give them Doomed. (As
                // many as the enemy row took and this row has room for; base power, the oldest first on a tie.)
                card(WITCHES_SABBATH, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, code) -> {
                            var state = ctx.state();
                            var row = RowRef.of(code).row();
                            var theirs = highestFirst(state, Targets.graveyard(ctx, ctx.enemy(), Targets::unit),
                                    Math.min(SABBATH_SUMMONS, room(state, ctx.enemy(), row)));
                            theirs.forEach(id -> ctx.summonFrom(id, Zone.GRAVEYARD, ctx.enemy(), row));
                            var ours = highestFirst(state, Targets.graveyard(ctx, ctx.side(),
                                            (s, id) -> Targets.unit(s, id) && s.def(id).faction() != Faction.NEUTRAL),
                                    Math.min(theirs.size(), room(state, ctx.side(), row)));
                            for (int id : ours) {
                                ctx.summonFrom(id, Zone.GRAVEYARD, row, -1);
                                ctx.give(id, Status.DOOMED);
                            }
                        })),
                // Deploy: Summon a bronze unit from your opponent's graveyard to the opposite row, then Summon a bronze
                // unit of equal or less provisions from your graveyard to this row. (Both chosen.)
                card(INCUBUS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), MonstersPriceOfPowerCards::bronzeUnit),
                                (ctx, target) -> {
                                    ctx.summonFrom(target, Zone.GRAVEYARD, ctx.enemy(), ctx.row().orElseThrow());
                                    ctx.choose(2, ctx.state().def(target).provision());
                                })
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(),
                                        (s, id) -> bronzeUnit(s, id) && s.def(id).provision() <= ctx.memo()),
                                (ctx, target) -> ctx.summonFrom(target, Zone.GRAVEYARD, ctx.row().orElseThrow(), -1))),
                // Deploy: Spawn a base copy of self in your graveyard. Bonded: Spawn a base copy of self on this row
                // instead.
                card(LESSER_WITCH, CardScript.builder()
                        .deploy(ctx -> {
                            int cardId = ctx.state().def(ctx.self()).id();
                            if (Conditions.bonded(ctx)) {
                                ctx.spawn(cardId, ctx.side(), ctx.row().orElseThrow());
                            } else {
                                ctx.createInGraveyard(cardId);
                            }
                        })));
    }

    /// "Transform self into `cardId` without changing power" (Bloody Mistress and Gernichora).
    static void transformKeepingPower(EffectContext ctx, int cardId) {
        int power = ctx.state().power(ctx.self());
        ctx.transform(ctx.self(), cardId);
        ctx.setPower(ctx.self(), power);
    }

    private static boolean bronzeUnit(GameState state, int id) {
        return Targets.unit(state, id) && Targets.bronze(state, id);
    }

    /// The `n` graveyard units of the highest base power, the oldest first on a tie.
    private static List<Integer> highestFirst(GameState state, List<Integer> cards, int n) {
        return cards.stream().sorted(Comparator.<Integer>comparingInt(state::basePower).reversed()).limit(Math.max(0, n)).toList();
    }

    /// Room left on `row` of `side`.
    private static int room(GameState state, int side, Row row) {
        return state.rules().rowLimit() - state.zoneSize(side, row.zone());
    }
}
