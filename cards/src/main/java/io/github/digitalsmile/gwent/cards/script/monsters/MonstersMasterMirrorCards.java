package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.AUBERON_INVADER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_CHARGE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_PRECISION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_SPREAD;

/// The Monsters cards of the Master Mirror set (the expansion's slice 3d): the Wild Hunt and its Frost. Auberon's
/// later forms and the three Red Riders options are in [MonstersTokenCards]. Each entry quotes the card text it
/// implements.
public final class MonstersMasterMirrorCards {

    public static final int AUBERON_KING = 202603;
    public static final int EREDIN_BREACC_GLAS = 202606;
    public static final int ARD_GAETH = 202607;
    public static final int WINTER_QUEEN = 202608;
    public static final int THE_APIARIAN_PHANTOM = 202609;
    public static final int RED_RIDERS = 202610;
    public static final int WILD_HUNT_BRUISER = 202611;
    public static final int NAGLFAR_CREW = 202612;
    public static final int NAGLFAR_TASKMASTER = 202613;
    public static final int AEN_ELLE_CONQUEROR = 202614;

    private static final String WILD_HUNT = "Wild Hunt";

    private static final int EREDIN_FROST_TURNS = 2;
    private static final int EREDIN_FROST_BONUS = 1;
    private static final int ARD_GAETH_FROST_TURNS = 3;
    private static final int QUEEN_BOOST_PER_TURN = 2;
    private static final int PHANTOM_DAMAGE = 3;
    private static final int BRUISER_DAMAGE = 2;
    private static final int CREW_FROST_TURNS = 2;

    private MonstersMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Spawn and play a random bronze Wild Hunt unit. At the start of the round, while in hand or
                // deck, evolve. (It evolves into Auberon: Invader.)
                card(AUBERON_KING, Abilities.evolve(AUBERON_INVADER, CardScript.builder()
                        .deploy(ctx -> ctx.createRandom(1, 0))
                        .creation(1, Sources.catalog(bronzeWildHuntUnit()), EffectContext::createAndPlay))),
                // Deploy: Spawn Frost on an enemy row for 2 turns. Dominance: Increase the damage dealt by Frost by 1
                // (every Frost, on either side, while Eredin is on the board and Dominance holds as the Frost hits).
                card(EREDIN_BREACC_GLAS, Abilities.rowEffect(RowEffect.FROST, EREDIN_FROST_TURNS)
                        .rowEffectBonus((state, self, effect) -> effect == RowEffect.FROST
                                && MonstersKeywords.DOMINANCE.test(state, self) ? EREDIN_FROST_BONUS : 0)),
                // Echo. Spawn Frost on both enemy rows for 3 turns.
                card(ARD_GAETH, Abilities.echo(CardScript.builder()
                        .deploy(ctx -> frostOnBothEnemyRows(ctx, ARD_GAETH_FROST_TURNS)))),
                // At the end of your turn, if there is Frost on both enemy rows, Summon self from your deck to your
                // Ranged row. Devotion: Once both players have passed, boost self by 2 for each turn of Frost
                // remaining on your opponent's side.
                card(WINTER_QUEEN, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && frostTurns(state, ctx.enemy(), Row.MELEE) > 0
                                    && frostTurns(state, ctx.enemy(), Row.RANGED) > 0) {
                                ctx.summonFrom(ctx.self(), Zone.DECK, Row.RANGED, -1);
                            }
                        })
                        .whenever(Reaction.PLAYER_PASSED, (ctx, _, _, _) -> {
                            var state = ctx.state();
                            if (state.hasPassed(ctx.side()) && state.hasPassed(ctx.enemy()) && Conditions.devotion(ctx)) {
                                int turns = frostTurns(state, ctx.enemy(), Row.MELEE) + frostTurns(state, ctx.enemy(), Row.RANGED);
                                if (turns > 0) {
                                    ctx.boost(ctx.self(), QUEEN_BOOST_PER_TURN * turns);
                                }
                            }
                        })),
                // Veil. Zeal. Order (Melee): Damage an enemy unit by 3. At the end of your turn, if the Order is not
                // used, boost self by 1.
                card(THE_APIARIAN_PHANTOM, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, PHANTOM_DAMAGE))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Choose one: Spawn Frost on an enemy row for 4 turns. Spawn Frost on an enemy row for 2 turns, then
                // replay a bronze Wild Hunt unit. Spawn Frost on both enemy rows for 2 turns. (Each option is a token
                // special, Red Riders: Precision, Charge or Spread, spawned and played.)
                card(RED_RIDERS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(RED_RIDERS_PRECISION, RED_RIDERS_CHARGE, RED_RIDERS_SPREAD),
                                EffectContext::createAndPlay)),
                // Deploy: Move an enemy unit to the other row. If the target moves to a row affected by Frost, damage
                // it by 2. (A move to a full row is no move.)
                card(WILD_HUNT_BRUISER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var to = Board.rowOf(ctx.state(), target).orElseThrow().other();
                            ctx.move(target, to);
                            ctx.then(1, target * Row.values().length + to.ordinal());
                        })
                        .step(1, ctx -> {
                            var state = ctx.state();
                            int target = ctx.memo() / Row.values().length;
                            var to = Row.values()[ctx.memo() % Row.values().length];
                            if (Board.rowOf(state, target).equals(Optional.of(to))
                                    && frostTurns(state, state.sideOf(target), to) > 0) {
                                ctx.damage(target, BRUISER_DAMAGE);
                            }
                        })),
                // Deploy: Spawn Frost on an enemy row for 2 turns. At the end of your turn, if there is Frost on the
                // opposite row, boost self by 1.
                card(NAGLFAR_CREW, Abilities.rowEffect(RowEffect.FROST, CREW_FROST_TURNS)
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            var row = Board.rowOf(state, ctx.self());
                            if (row.isPresent() && frostTurns(state, GameState.opponent(state.sideOf(ctx.self())), row.get()) > 0) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Purify an enemy unit. Dominance: Purify any unit instead.
                card(NAGLFAR_TASKMASTER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> MonstersKeywords.dominance(ctx) ? Targets.anyUnit(ctx) : Targets.enemyUnit(ctx),
                                (ctx, target) -> ctx.purify(target))),
                // Veil. Deploy: Destroy self. Devotion: Cancel the Deploy ability.
                card(AEN_ELLE_CONQUEROR, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> {
                            if (!Conditions.devotion(ctx)) {
                                ctx.destroy(ctx.self());
                            }
                        })));
    }

    /// "A bronze Wild Hunt unit" (Auberon and his later forms).
    static Predicate<CardDef> bronzeWildHuntUnit() {
        return Sources.bronze().and(Sources.unit()).and(Sources.category(WILD_HUNT));
    }

    /// Whether the board unit is a bronze Wild Hunt unit ("replay a bronze Wild Hunt unit").
    static boolean bronzeWildHunt(GameState state, int id) {
        return Targets.bronze(state, id) && state.hasCategory(id, WILD_HUNT);
    }

    /// "Spawn Frost on both enemy rows for `turns` turns" (Ard Gaeth, Red Riders: Spread).
    static void frostOnBothEnemyRows(EffectContext ctx, int turns) {
        ctx.rows(ctx.enemy()).forEach(row -> ctx.spawnRowEffect(row, RowEffect.FROST, turns));
    }

    /// Turns of Frost on `row` of `side`; 0 for another effect or none.
    private static int frostTurns(GameState state, int side, Row row) {
        return state.rowEffect(side, row).equals(Optional.of(RowEffect.FROST)) ? state.rowEffectTurns(side, row) : 0;
    }
}
