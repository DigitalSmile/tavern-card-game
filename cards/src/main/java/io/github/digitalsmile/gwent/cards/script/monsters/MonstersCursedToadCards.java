package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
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

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersMasterMirrorCards.RED_RIDERS;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.CALL_OF_THE_DEPTHS;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DAGON_RISEN;

/// The Monsters cards of the Cursed Toad set (the expansion's slice 3e): the Cursed Thrive units around The Manor's
/// Dark Secret, the Deathwish engine of Necromancer's Tome, Giant Toad and Dagon, and the Wild Hunt's Frost durations.
/// Dagon: Risen and Call of the Depths are in [MonstersTokenCards]; Dagon's worship is the infusion
/// [Infusions#WORSHIP], the Slave Trader's mark [Infusions#SLAVE_MARK]. Each entry quotes the card text it implements.
public final class MonstersCursedToadCards {

    public static final int THE_MANORS_DARK_SECRET = 203080;
    public static final int SIR_SCRATCH_A_LOT = 203081;
    public static final int CURSED_DAMSEL = 203082;
    public static final int ORCHARD_MANTRAP = 203083;
    public static final int NECROMANCERS_TOME = 203118;
    public static final int GIANT_TOAD = 203119;
    public static final int TIR_NA_LIA = 203158;
    public static final int CARANTHIR_GOLDEN_CHILD = 203159;
    public static final int AEN_ELLE_ARISTOCRAT = 203160;
    public static final int AEN_ELLE_SLAVE_TRADER = 203161;
    public static final int DAGON_PROMISED = 203199;
    public static final int LILITS_OMEN = 203200;

    private static final String WILD_HUNT = "Wild Hunt";

    private static final int MANOR_DAMSEL_BOOST = 2;
    private static final int MANOR_FIRST_BOOST = 2;
    /// The Manor's chapter whose "whenever …" holds until the next one.
    private static final int MANOR_CHAPTER_ONE = 1;
    private static final int MANOR_BOOST_STEP = 80;
    private static final int SCRATCH_GROWTH = 2;
    private static final int MANTRAP_INFUSIONS = 2;
    private static final int MANTRAP_RETRIGGER = 81;
    private static final int TOAD_CONSUME = 82;
    /// Tir ná Lia's counter: the Frost turns lost on the enemy melee row, shifted by this, and on the ranged row.
    private static final int TIR_NA_LIA_SHIFT = 8;
    private static final int TIR_NA_LIA_MASK = (1 << TIR_NA_LIA_SHIFT) - 1;
    /// Caranthir's counter: five enemy turns of Frost damage, the latest in the lowest bits.
    private static final int CARANTHIR_TURNS = 5;
    private static final int CARANTHIR_BITS = 6;
    private static final int CARANTHIR_SLOT = (1 << CARANTHIR_BITS) - 1;
    private static final int CARANTHIR_WINDOW = (1 << (CARANTHIR_BITS * CARANTHIR_TURNS)) - 1;
    /// The Aristocrat's counter: the turn above the rows (a bit per row ordinal) on which Frost was applied.
    private static final int ARISTOCRAT_ROW_BITS = 2;
    private static final int ARISTOCRAT_ROWS = (1 << ARISTOCRAT_ROW_BITS) - 1;
    private static final int ARISTOCRAT_FROST_TURNS = 1;
    private static final int DAGON_INFUSIONS = 5;
    private static final int WORSHIP_BOOST = 2;
    private static final int WORSHIPS = 4;
    private static final int OMEN_SUMMONS = 2;
    /// Lilit's Omen's memo: the row code above the units Summoned so far.
    private static final int OMEN_COUNT_BITS = 2;
    private static final int OMEN_COUNT_MASK = (1 << OMEN_COUNT_BITS) - 1;

    private MonstersCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        // Tir ná Lia: the Frost lost at a round transition, read when the second player passes.
        ReactionAbility roundTransition = (ctx, _, _, _) -> {
            var state = ctx.state();
            if (state.hasPassed(0) && state.hasPassed(1)) {
                int lost = (Math.min(TIR_NA_LIA_MASK, frostTurns(state, ctx.enemy(), Row.MELEE)) << TIR_NA_LIA_SHIFT)
                        | Math.min(TIR_NA_LIA_MASK, frostTurns(state, ctx.enemy(), Row.RANGED));
                ctx.addCounter(ctx.self(), lost - ctx.counter());
            }
        };
        // Caranthir: an enemy turn starts a new slot; his own turn's start sets his power.
        ReactionAbility caranthirTurn = (ctx, player, _, _) -> {
            if (player == ctx.enemy()) {
                ctx.addCounter(ctx.self(), ((ctx.counter() << CARANTHIR_BITS) & CARANTHIR_WINDOW) - ctx.counter());
            } else if (player == ctx.side()) {
                ctx.reset(ctx.self());
                int total = 0;
                for (int turn = 0; turn < CARANTHIR_TURNS; turn++) {
                    total += (ctx.counter() >> (CARANTHIR_BITS * turn)) & CARANTHIR_SLOT;
                }
                if (total > 0) {
                    ctx.boost(ctx.self(), total);
                }
            }
        };
        ReactionAbility caranthirFrost = (ctx, _, _, hit) -> {
            if (RowEffectHit.effect(hit) == RowEffect.FROST && ctx.state().activePlayer() == ctx.enemy()) {
                int slot = ctx.counter() & CARANTHIR_SLOT;
                ctx.addCounter(ctx.self(), Math.min(CARANTHIR_SLOT, slot + RowEffectHit.dealt(hit)) - slot);
            }
        };
        // Aen Elle Aristocrat: the enemy rows a Frost of `turns` turns was just put on.
        ReactionAbility frostApplied = (ctx, _, _, turns) -> {
            var state = ctx.state();
            int rows = (ctx.counter() >> ARISTOCRAT_ROW_BITS) == state.turn() ? ctx.counter() & ARISTOCRAT_ROWS : 0;
            for (var row : Row.values()) {
                if (frostTurns(state, ctx.enemy(), row) == turns) {
                    rows |= 1 << row.ordinal();
                }
            }
            ctx.addCounter(ctx.self(), ((state.turn() << ARISTOCRAT_ROW_BITS) | rows) - ctx.counter());
        };
        return List.of(
                // Doomed. Scenario: Progress whenever you play a unit with Thrive. Prologue: Spawn a Cursed Damsel on
                // this row and boost it by 2. Chapter 1: Whenever you play a unit, if it would not trigger any of your
                // Thrive units, boost it by 2 first. Chapter 2: Play the highest-power bronze non-Neutral unit from your
                // deck. (Chapter 1 holds from its progress until Chapter 2's and is heard before any Thrive; the deck's
                // topmost on a tie.)
                card(THE_MANORS_DARK_SECRET, Scenarios.scenario(MonstersKeywords::thriveUnit,
                                ctx -> {
                                    int damsel = ctx.state().instanceCount();
                                    ctx.spawn(CURSED_DAMSEL, ctx.side(), ctx.row().orElseThrow());
                                    ctx.then(MANOR_BOOST_STEP, damsel);
                                },
                                _ -> {
                                },
                                ctx -> Board.highestOne(ctx.state(), Targets.deck(ctx, (s, id) -> Targets.unit(s, id)
                                                && Targets.bronze(s, id) && s.def(id).faction() != Faction.NEUTRAL).reversed())
                                        .ifPresent(ctx::playFromDeck))
                        .statuses(Status.DOOMED)
                        .step(MANOR_BOOST_STEP, ctx -> {
                            int damsel = ctx.memo();
                            var state = ctx.state();
                            if (damsel < state.instanceCount() && state.def(damsel).id() == CURSED_DAMSEL
                                    && Board.isOnBoard(state, damsel)) {
                                ctx.boost(damsel, MANOR_DAMSEL_BOOST);
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED_EARLY, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && ctx.counter() == MANOR_CHAPTER_ONE && Board.isOnBoard(state, unit)
                                    && Board.units(state, ctx.side()).stream().noneMatch(id -> id != unit
                                    && !state.hasStatus(id, Status.LOCK) && MonstersKeywords.thriveUnit(ctx, id)
                                    && MonstersKeywords.triggersThrive(state, id, player, unit))) {
                                ctx.boost(unit, MANOR_FIRST_BOOST);
                            }
                        })),
                // At the start of the game, gain Immunity. Deploy: Boost self by 0. Order: Increase the boost value by 2,
                // then replay self. Units played on your opponent's side can trigger your Thrive abilities. (The value
                // grows in his counter; his Immunity stays through his own replay; the last sentence is
                // MonstersKeywords.triggersThrive.)
                card(SIR_SCRATCH_A_LOT, CardScript.builder()
                        .gameStart(ctx -> ctx.give(ctx.self(), Status.IMMUNITY))
                        .deploy(ctx -> {
                            int boost = SCRATCH_GROWTH * ctx.counter();
                            if (boost > 0) {
                                ctx.boost(ctx.self(), boost);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> {
                            boolean immune = ctx.state().hasStatus(ctx.self(), Status.IMMUNITY);
                            ctx.addCounter(ctx.self(), 1);
                            ctx.returnToHand(ctx.self());
                            if (immune) {
                                ctx.give(ctx.self(), Status.IMMUNITY);
                            }
                            ctx.playFromHand(ctx.self());
                        })),
                // Thrive. Order: Halve own power and destroy an enemy unit with power up to the power removed from self.
                card(CURSED_DAMSEL, MonstersKeywords.thrive(CardScript.builder())
                        .order(OrderSpec.once(), ctx -> {
                            int power = ctx.state().power(ctx.self());
                            int half = Abilities.half(ctx.state(), power);
                            ctx.setPower(ctx.self(), half);
                            ctx.choose(1, power - half);
                        })
                        .choice(1, ctx -> ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) <= ctx.memo()).toList(),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy (Melee): Consume an allied unit. This unit triggers Thrive an additional time. Deploy (Ranged):
                // Infuse 2 allied units with "Thrive". (After the Consume, your Thrive units hear its play once more,
                // whether or not it consumed; the infusions go to units without it.)
                card(ORCHARD_MANTRAP, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.choose(1);
                                ctx.then(MANTRAP_RETRIGGER);
                            } else {
                                ctx.chooseUpTo(2, MANTRAP_INFUSIONS);
                            }
                        })
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .step(MANTRAP_RETRIGGER, ctx -> {
                            if (!Board.isOnBoard(ctx.state(), ctx.self())) {
                                return;
                            }
                            ctx.otherAllyUnits().stream().filter(id -> MonstersKeywords.thriveUnit(ctx, id))
                                    .forEach(id -> ctx.hearAgain(id, Reaction.UNIT_PLAYED, ctx.side(), ctx.self(), 0));
                        })
                        .choice(2, Targets.where(Targets::alliedUnit, (s, id) -> (s.infusions(id) & (1 << Infusions.THRIVE)) == 0),
                                (ctx, unit) -> ctx.infuse(unit, Infusions.THRIVE))),
                // Zeal. Order: Trigger a bronze allied unit's Deathwish ability. Whenever you play a bronze unit, Summon a
                // random copy of it from your graveyard to the same row and give it Doomed. (A copy: the same card; not
                // to a full row.)
                card(NECROMANCERS_TOME, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.allyUnits().stream().filter(id -> Targets.bronze(ctx.state(), id)
                                && MonstersKeywords.hasDeathwish(ctx, id)).toList(), (ctx, target) -> ctx.triggerDeathwish(target))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player != ctx.side() || !Targets.bronze(state, unit) || !Board.isOnBoard(state, unit)) {
                                return;
                            }
                            int cardId = state.def(unit).id();
                            var row = Board.rowOf(state, unit).orElseThrow();
                            if (room(state, ctx.side(), row) > 0) {
                                ctx.random(Targets.graveyard(ctx, ctx.side(), (s, id) -> s.def(id).id() == cardId))
                                        .ifPresent(copy -> {
                                            ctx.summonFrom(copy, Zone.GRAVEYARD, row, -1);
                                            ctx.give(copy, Status.DOOMED);
                                        });
                            }
                        })),
                // Deploy: Consume an allied unit. When you play a Deathwish unit on your Ranged row, Summon self from your
                // graveyard to the same row, Consume it and gain Doomed.
                card(GIANT_TOAD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.zoneOf(unit) == Row.RANGED.zone() && state.sideOf(unit) == ctx.side()
                                    && MonstersKeywords.deathwishUnit(ctx, unit) && room(state, ctx.side(), Row.RANGED) > 0) {
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.RANGED, -1);
                                ctx.then(TOAD_CONSUME, unit);
                            }
                        })
                        .step(TOAD_CONSUME, ctx -> {
                            if (!Board.isOnBoard(ctx.state(), ctx.self())) {
                                return;
                            }
                            if (Board.isOnBoard(ctx.state(), ctx.memo())) {
                                MonstersKeywords.consume(ctx, ctx.memo());
                            }
                            ctx.give(ctx.self(), Status.DOOMED);
                        })),
                // Resilience. Deploy: Boost an allied unit by 0. Increase the value by the number of unique bronze Wild
                // Hunt cards in your starting deck. Order: Spawn and play Red Riders. Devotion: Also Spawn Frost on your
                // opponent's Melee (0) and Ranged (0) rows equal to the amounts lost during the last round transition.
                // (The amounts are the Frost turns left on the opponent's rows when the last round ended, kept in the
                // counter wherever the card is; a row's Frost still there is lengthened.)
                card(TIR_NA_LIA, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> {
                            if (bronzeWildHuntCards(ctx) > 0) {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> ctx.boost(unit, bronzeWildHuntCards(ctx)))
                        .order(OrderSpec.once(), ctx -> {
                            ctx.createAndPlay(RED_RIDERS);
                            if (Conditions.devotion(ctx)) {
                                addFrost(ctx, new RowRef(ctx.enemy(), Row.MELEE).code(), ctx.counter() >> TIR_NA_LIA_SHIFT);
                                addFrost(ctx, new RowRef(ctx.enemy(), Row.RANGED).code(), ctx.counter() & TIR_NA_LIA_MASK);
                            }
                        })
                        .whenever(Reaction.PLAYER_PASSED, roundTransition)
                        .wheneverIn(Zone.HAND, Reaction.PLAYER_PASSED, roundTransition)
                        .wheneverIn(Zone.DECK, Reaction.PLAYER_PASSED, roundTransition)),
                // At the start of your turn, while in hand or deck, reset own power and boost self by the damage dealt by
                // Frost in the last 5 enemy turns (0, 0, 0, 0, 0). (Frost damage dealt while it is the opponent's turn,
                // to either side; the five turns are kept in the counter, also across rounds.)
                card(CARANTHIR_GOLDEN_CHILD, CardScript.builder()
                        .wheneverIn(Zone.HAND, Reaction.TURN_STARTED, caranthirTurn)
                        .wheneverIn(Zone.DECK, Reaction.TURN_STARTED, caranthirTurn)
                        .wheneverIn(Zone.HAND, Reaction.ROW_EFFECT_DAMAGED, caranthirFrost)
                        .wheneverIn(Zone.DECK, Reaction.ROW_EFFECT_DAMAGED, caranthirFrost)),
                // Order (Dominance): Move an enemy unit to the other row. At the end of your turn, Spawn Frost for 1 turn on
                // each enemy row on which Frost was applied this turn. (Applied: a card put Frost there; the rows are kept
                // in the counter with the turn, also from the hand or deck; a row's Frost still there is lengthened by
                // the turn.)
                card(AEN_ELLE_ARISTOCRAT, CardScript.builder()
                        .order(OrderSpec.once(), MonstersKeywords.DOMINANCE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) ->
                                ctx.move(target, Board.rowOf(ctx.state(), target).orElseThrow().other()))
                        .turnEnd(ctx -> {
                            if ((ctx.counter() >> ARISTOCRAT_ROW_BITS) != ctx.state().turn()) {
                                return;
                            }
                            for (var row : Row.values()) {
                                if ((ctx.counter() & (1 << row.ordinal())) != 0) {
                                    addFrost(ctx, new RowRef(ctx.enemy(), row).code(), ARISTOCRAT_FROST_TURNS);
                                }
                            }
                        })
                        .whenever(Reaction.ROW_EFFECT_APPLIED, frostApplied)
                        .wheneverIn(Zone.HAND, Reaction.ROW_EFFECT_APPLIED, frostApplied)
                        .wheneverIn(Zone.DECK, Reaction.ROW_EFFECT_APPLIED, frostApplied)),
                // Deploy: Gain Vitality equal to the total duration of Frost on your opponent's side of the battlefield
                // and Infuse an enemy unit with "At the end of your turn, if there's an enemy Aen Elle Slave Trader with
                // higher power than your own, set own power to 1, then Lock self".
                card(AEN_ELLE_SLAVE_TRADER, CardScript.builder()
                        .deploy(ctx -> {
                            int frost = frostDuration(ctx.state(), ctx.enemy());
                            if (frost > 0) {
                                ctx.giveVitality(ctx.self(), frost);
                            }
                            ctx.choose(1);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.infuse(target, Infusions.SLAVE_MARK))),
                // Doomed. Deploy: Infuse 5 units in your deck with "Deathwish: Boost the lowest-power allied unit by 2 and
                // worship Dagon" and Spawn Call of the Depths in your graveyard. Order: Consume an allied unit. Whenever
                // you play a Deathwish unit, boost it by 1. While in hand or deck, evolve after you win a round. (5
                // random deck units; he evolves into Dagon: Risen.)
                card(DAGON_PROMISED, Abilities.evolveAfterWin(DAGON_RISEN, CardScript.builder())
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> {
                            ctx.random(Targets.deckUnits(ctx), DAGON_INFUSIONS).forEach(id -> ctx.infuse(id, Infusions.WORSHIP));
                            ctx.createInGraveyard(CALL_OF_THE_DEPTHS);
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && Board.isOnBoard(ctx.state(), unit)
                                    && MonstersKeywords.deathwishUnit(ctx, unit)) {
                                ctx.boost(unit, 1);
                            }
                        })),
                // Summon 2 non-Neutral units without Veil from your deck to an allied row, then give them Doomed and
                // Rupture. (Both chosen, one after the other, as many as the row has room for; Veil as printed.)
                card(LILITS_OMEN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, code) -> ctx.choose(2, code << OMEN_COUNT_BITS))
                        .choice(2, ctx -> {
                            var row = RowRef.of(ctx.memo() >> OMEN_COUNT_BITS).row();
                            if (room(ctx.state(), ctx.side(), row) == 0) {
                                return List.of();
                            }
                            return Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.def(id).faction() != Faction.NEUTRAL
                                    && !ctx.script(id).map(script -> Status.VEIL.in(script.statuses())).orElse(false));
                        }, (ctx, unit) -> {
                            ctx.summonFrom(unit, Zone.DECK, RowRef.of(ctx.memo() >> OMEN_COUNT_BITS).row(), -1);
                            ctx.give(unit, Status.DOOMED);
                            ctx.give(unit, Status.RUPTURE);
                            if ((ctx.memo() & OMEN_COUNT_MASK) + 1 < OMEN_SUMMONS) {
                                ctx.choose(2, ctx.memo() + 1);
                            }
                        })));
    }

    /// The infused ability of [Infusions#WORSHIP]: "Deathwish: Boost the lowest-power allied unit by 2 and worship Dagon".
    public static CardScript worshipper() {
        return CardScript.builder()
                .deathwish(ctx -> {
                    Board.lowestOne(ctx.state(), ctx.allyUnits()).ifPresent(id -> ctx.boost(id, WORSHIP_BOOST));
                    worshipDagon(ctx);
                })
                .build();
    }

    /// The infused ability of [Infusions#SLAVE_MARK]: "At the end of your turn, if there's an enemy Aen Elle Slave
    /// Trader with higher power than your own, set own power to 1, then Lock self".
    public static CardScript slaveMark() {
        return CardScript.builder()
                .turnEnd(ctx -> {
                    var state = ctx.state();
                    int own = state.power(ctx.self());
                    if (ctx.enemyUnits().stream()
                            .anyMatch(id -> state.def(id).id() == AEN_ELLE_SLAVE_TRADER && state.power(id) > own)) {
                        ctx.setPower(ctx.self(), 1);
                        ctx.give(ctx.self(), Status.LOCK);
                    }
                })
                .build();
    }

    /// "Worship Dagon": each Call of the Depths in the controller's graveyard counts it; the 4th worship Spawns Dagon:
    /// Promised on their melee row and Banishes the Call ("After Dagon has been worshipped 4 times, …").
    static void worshipDagon(EffectContext ctx) {
        for (int call : Targets.graveyard(ctx, ctx.side(), (s, id) -> s.def(id).id() == CALL_OF_THE_DEPTHS)) {
            if (ctx.state().counter(call) + 1 >= WORSHIPS) {
                ctx.spawn(DAGON_PROMISED, ctx.side(), Row.MELEE);
                ctx.banish(call);
            } else {
                ctx.addCounter(call, 1);
            }
        }
    }

    /// Unique bronze Wild Hunt cards (by card id) in the controller's starting deck.
    private static int bronzeWildHuntCards(EffectContext ctx) {
        return (int) ctx.startingDeck(ctx.side()).stream().map(id -> ctx.state().def(id))
                .filter(Sources.bronze().and(Sources.category(WILD_HUNT)))
                .mapToInt(CardDef::id).distinct().count();
    }

    /// "Spawn Frost on `rowCode` for `turns` turns", lengthening a Frost still there instead of cutting it short (the
    /// engine replaces a row effect); nothing for 0 turns.
    static void addFrost(EffectContext ctx, int rowCode, int turns) {
        if (turns <= 0) {
            return;
        }
        var ref = RowRef.of(rowCode);
        if (frostTurns(ctx.state(), ref.side(), ref.row()) > 0) {
            ctx.changeRowEffect(rowCode, turns);
        } else {
            ctx.spawnRowEffect(rowCode, RowEffect.FROST, turns);
        }
    }

    /// Turns of Frost on `row` of `side`; 0 for another effect or none.
    static int frostTurns(GameState state, int side, Row row) {
        return state.rowEffect(side, row).equals(Optional.of(RowEffect.FROST)) ? state.rowEffectTurns(side, row) : 0;
    }

    /// "The total duration of Frost" on `side`'s rows.
    static int frostDuration(GameState state, int side) {
        int turns = 0;
        for (var row : Row.values()) {
            turns += frostTurns(state, side, row);
        }
        return turns;
    }

    /// Room left on `row` of `side`.
    static int room(GameState state, int side, Row row) {
        return state.rules().rowLimit() - state.zoneSize(side, row.zone());
    }
}
