package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.ENDREGA_LARVA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.NEKKER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RAT;

/// The Monsters cards of the Way of the Witcher set (the expansion's slice 3c): Dol Dhu Lokke and the beasts
/// it spawns, Viy, Koshchey, Idr, Wererat and Spontaneous Evolution. Each entry quotes the card text it
/// implements.
///
/// Hybrid's "if a unit was destroyed during this turn" has no state of its own: every Hybrid and Dol Dhu
/// Lokke (which spawns and plays one) keeps as its counter the last turn a unit was destroyed in, on the
/// board, in a hand, deck or graveyard, and a Hybrid asks all of them.
public final class MonstersWayOfTheWitcherCards {

    public static final int VIY = 202831;
    public static final int KOSHCHEY = 202832;
    public static final int DOL_DHU_LOKKE = 202833;
    public static final int IDR = 202834;
    public static final int WERERAT = 202835;
    public static final int SUCCUBUS = 202836;
    public static final int PHOOCA = 202837;
    public static final int CHIMERA = 202838;
    public static final int SPONTANEOUS_EVOLUTION = 202839;
    public static final int HYBRID = 202856;

    private static final String BEAST = "Beast";
    private static final String INSECTOID = "Insectoid";
    private static final String OGROID = "Ogroid";

    private static final int VIY_GROWTH = 3;
    private static final int KOSHCHEY_ADRENALINE = 4;
    private static final int WERERAT_COOLDOWN = 1;
    private static final int SUCCUBUS_ADRENALINE = 4;
    private static final int PHOOCA_THRIVE = 2;
    private static final int CHIMERA_ADRENALINE = 5;
    private static final int EVOLUTION_BOOST = 5;
    private static final int EVOLUTION_BEAST_BOOST = 9;
    private static final int EVOLUTION_DRONES = 3;
    private static final int HYBRID_BOOST = 5;

    private MonstersWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        // Koshchey: "Whenever this unit's Thrive is triggered, Spawn a Drone on this row. Adrenaline 4: … Spawn
        // an Endrega Larva on this row instead."
        Ability koshcheyThrives = ctx -> ctx.spawn(Conditions.adrenaline(ctx, KOSHCHEY_ADRENALINE) ? ENDREGA_LARVA : DRONE,
                ctx.side(), ctx.row().orElseThrow());
        // Hybrid and Dol Dhu Lokke: the turn a unit was last destroyed in.
        ReactionAbility unitDestroyed = (ctx, _, unit, _) -> {
            int turn = ctx.state().turn();
            if (Targets.unit(ctx.state(), unit) && ctx.counter() != turn) {
                ctx.addCounter(ctx.self(), turn - ctx.counter());
            }
        };
        return List.of(
                // Deathwish: Shuffle Viy back into your deck, then increase its base power by 3.
                card(VIY, CardScript.builder()
                        .deathwish(ctx -> {
                            ctx.shuffleIntoDeck(ctx.self());
                            ctx.increaseBasePower(ctx.self(), VIY_GROWTH);
                        })),
                // Thrive. Whenever this unit's Thrive is triggered, Spawn a Drone on this row. Adrenaline 4: Whenever
                // this unit's Thrive is triggered, Spawn an Endrega Larva on this row instead.
                card(KOSHCHEY, MonstersKeywords.thrive(CardScript.builder(), 1, koshcheyThrives)),
                // Resilience. Deploy: Spawn and play a Succubus, Phooca, Chimera, or Hybrid. Order: Move the
                // highest-power unit to the top of your deck and Spawn a Drone on each side of this card. (Of either
                // side, into your deck; the Drones after the move.)
                card(DOL_DHU_LOKKE, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(SUCCUBUS, PHOOCA, CHIMERA, HYBRID), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> {
                            Board.highestOne(ctx.state(), ctx.allUnits())
                                    .ifPresent(id -> ctx.moveToDeck(id, ctx.side(), DeckPosition.TOP));
                            ctx.then(2);
                        })
                        .step(2, ctx -> {
                            var state = ctx.state();
                            if (!Board.isOnBoard(state, ctx.self())) {
                                return;
                            }
                            int index = state.indexOf(ctx.self());
                            var row = Board.rowOf(state, ctx.self()).orElseThrow();
                            ctx.spawnAt(DRONE, state.sideOf(ctx.self()), row, index);
                            ctx.spawnAt(DRONE, state.sideOf(ctx.self()), row, index + 2);
                        })
                        .whenever(Reaction.UNIT_DESTROYED, unitDestroyed)
                        .wheneverIn(Zone.HAND, Reaction.UNIT_DESTROYED, unitDestroyed)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_DESTROYED, unitDestroyed)),
                // Whenever your opponent plays a unit on their side of the battlefield, damage it by 1 and gain a
                // Charge. Order: Spawn a Drone on this row. Charges: 0
                card(IDR, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.enemy() && Board.isOnBoard(state, unit) && state.sideOf(unit) == ctx.enemy()) {
                                ctx.damage(unit, 1);
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })
                        .order(OrderSpec.charges(0), ctx -> ctx.spawn(DRONE, ctx.side(), ctx.row().orElseThrow()))),
                // Order: Spawn a number of Rats on this row equal to the amount of boost on self, then lose a point of
                // boost for each Rat Spawned. Cooldown: 1 Before the end of your turn, Consume the unit to the right.
                // (A full row spawns fewer; the boost is power above base power.)
                card(WERERAT, CardScript.builder()
                        .order(OrderSpec.cooldown(WERERAT_COOLDOWN), ctx -> {
                            var state = ctx.state();
                            int power = state.power(ctx.self());
                            int room = state.rules().rowLimit() - state.cards(state.sideOf(ctx.self()), state.zoneOf(ctx.self())).length;
                            int rats = Math.min(power - state.basePower(ctx.self()), room);
                            if (rats <= 0) {
                                return;
                            }
                            for (int i = 0; i < rats; i++) {
                                ctx.spawn(RAT, ctx.side(), ctx.row().orElseThrow());
                            }
                            ctx.setPower(ctx.self(), power - rats);
                        })
                        .whenever(Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> MonstersKeywords.consume(ctx, id));
                            }
                        })),
                // Deathwish: At the end of your turn, if there is another Succubus in your graveyard, Summon self from
                // your graveyard to a random row and gain Doomed. Adrenaline 4: Don't gain Doomed. (The counter marks
                // the Deathwish until that turn end; Adrenaline is checked then.)
                card(SUCCUBUS, CardScript.builder()
                        .deathwish(ctx -> {
                            if (ctx.counter() == 0) {
                                ctx.addCounter(ctx.self(), 1);
                            }
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player != ctx.side() || ctx.counter() == 0) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), -ctx.counter());
                            boolean another = !Targets.graveyard(ctx, ctx.side(),
                                    (s, id) -> id != ctx.self() && s.def(id).id() == SUCCUBUS).isEmpty();
                            if (another) {
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Targets.randomRow(ctx), -1);
                                if (!Conditions.adrenaline(ctx, SUCCUBUS_ADRENALINE)) {
                                    ctx.then(1);
                                }
                            }
                        })
                        .step(1, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.self())) {
                                ctx.give(ctx.self(), Status.DOOMED);
                            }
                        })),
                // Thrive 2.
                card(PHOOCA, MonstersKeywords.thrive(CardScript.builder(), PHOOCA_THRIVE, _ -> {
                })),
                // Deploy: Consume an allied unit. Adrenaline 5: Also boost all copies of the Consumed unit on that
                // unit's row by 1. (Copies: the same card, read before the meal.)
                card(CHIMERA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            var state = ctx.state();
                            var copies = Board.rowOf(state, target)
                                    .map(row -> Board.row(state, state.sideOf(target), row)).orElse(List.of()).stream()
                                    .filter(id -> id != target && state.def(id).id() == state.def(target).id()).toList();
                            MonstersKeywords.consume(ctx, target);
                            if (Conditions.adrenaline(ctx, CHIMERA_ADRENALINE)) {
                                copies.forEach(id -> ctx.boost(id, 1));
                            }
                        })),
                // Boost an allied unit by 5 and gain an additional effect based on the unit's category: Insectoid -
                // Spawn 3 drones on the boosted unit's row. Beast - Boost that unit by 9 instead. Ogroid - Spawn a
                // Nekker on the boosted unit's row. (A unit of several categories gets each effect.)
                card(SPONTANEOUS_EVOLUTION, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            var state = ctx.state();
                            int side = state.sideOf(target);
                            var row = Board.rowOf(state, target).orElseThrow();
                            ctx.boost(target, state.hasCategory(target, BEAST) ? EVOLUTION_BEAST_BOOST : EVOLUTION_BOOST);
                            if (state.hasCategory(target, INSECTOID)) {
                                for (int i = 0; i < EVOLUTION_DRONES; i++) {
                                    ctx.spawn(DRONE, side, row);
                                }
                            }
                            if (state.hasCategory(target, OGROID)) {
                                ctx.spawn(NEKKER, side, row);
                            }
                        })),
                // Deploy (Melee): If a unit was destroyed during this turn, boost self by 5. Deploy (Ranged): Consume an
                // allied unit. (Either side's unit, during either player's turn.)
                card(HYBRID, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                if (destroyedThisTurn(ctx)) {
                                    ctx.boost(ctx.self(), HYBRID_BOOST);
                                }
                            } else {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .whenever(Reaction.UNIT_DESTROYED, unitDestroyed)
                        .wheneverIn(Zone.HAND, Reaction.UNIT_DESTROYED, unitDestroyed)
                        .wheneverIn(Zone.DECK, Reaction.UNIT_DESTROYED, unitDestroyed)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_DESTROYED, unitDestroyed)));
    }

    /// Whether a unit was destroyed during the current turn, as the Hybrids and Dol Dhu Lokkes of the match
    /// recorded it.
    private static boolean destroyedThisTurn(EffectContext ctx) {
        var state = ctx.state();
        for (int id = 0; id < state.instanceCount(); id++) {
            int cardId = state.def(id).id();
            if ((cardId == HYBRID || cardId == DOL_DHU_LOKKE) && state.counter(id) == state.turn()) {
                return true;
            }
        }
        return false;
    }
}
