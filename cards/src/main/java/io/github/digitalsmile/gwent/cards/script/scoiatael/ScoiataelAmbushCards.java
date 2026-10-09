package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelKeywords.TRAP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelKeywords.adjacentUnits;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelKeywords.trap;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;

/// The Scoia'tael base set's Ambush cards (ADR 0111): the five Traps, which are played face down and
/// flip when their condition is met or their Spring is used, and the cards that play, count or
/// change Traps. Each entry quotes the card text it implements. Every Trap runs its Ambush as step
/// [ScoiataelKeywords#AMBUSH_STEP] and its Spring as [ScoiataelKeywords#SPRING_STEP].
public final class ScoiataelAmbushCards {

    public static final int SERPENT_TRAP = 143201;
    public static final int PITFALL_TRAP = 200228;
    public static final int CRUSHING_TRAP = 201645;
    public static final int MAHAKAM_HORN = 201653;
    public static final int INCINERATING_TRAP = 143301;
    public static final int ELVEN_SCOUT = 201638;
    public static final int IORVETH = 142103;
    public static final int IORVETHS_GAMBIT = 201611;
    public static final int ELDAIN = 202885;

    private static final int PITFALL_SPRING = 6;
    private static final int CRUSHING_TIMER = 2;
    private static final int CRUSHING_DAMAGE = 2;
    private static final int HORN_AMBUSH = 4;
    private static final int HORN_SPRING = 3;
    private static final int INCINERATING_AMBUSH = 5;
    private static final int INCINERATING_SPRING = 3;
    private static final int SCOUT_BOOST = 2;
    private static final int GAMBIT_RANDOM = 4;
    private static final int GAMBIT_CHOSEN = 6;
    private static final int GAMBIT_PLAYS = 2;
    /// The question of a Spring that picks a target or a row.
    private static final int SPRING_CHOICE = 3;

    private ScoiataelAmbushCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Ambush: When your opponent plays a special card, destroy the highest-power enemy unit.
                // Spring: Destroy the lowest-power enemy unit.
                card(SERPENT_TRAP, trap(ctx -> Board.highestOne(ctx.state(), ctx.enemyUnits()).ifPresent(ctx::destroy),
                        ctx -> Board.lowestOne(ctx.state(), ctx.enemyUnits()).ifPresent(ctx::destroy))
                        .whenever(Reaction.SPECIAL_PLAYED, enemyPlays())),
                // Ambush: When your opponent plays a card face up, split damage equal to its provision cost
                // randomly between all enemy units. Spring: Split 6 damage randomly between all enemy units.
                // (The flip carries the played card.)
                card(PITFALL_TRAP, trap(ctx -> ctx.splitDamage(ctx.enemy(), ctx.state().def(ctx.memo()).provision()),
                        ctx -> ctx.splitDamage(ctx.enemy(), PITFALL_SPRING))
                        .whenever(Reaction.UNIT_PLAYED, enemyPlaysFaceUp())
                        .whenever(Reaction.SPECIAL_PLAYED, enemyPlaysFaceUp())
                        .whenever(Reaction.ARTIFACT_PLAYED, enemyPlaysFaceUp())),
                // Ambush (Timer 2): Damage all units on the enemy row with the most units by 2. Spring: Damage all
                // units on a row by 1. (Of two rows with as many units, the melee row.)
                card(CRUSHING_TRAP, trap(ScoiataelAmbushCards::crush, ctx -> ctx.chooseRow(SPRING_CHOICE))
                        .timer(CRUSHING_TIMER, ctx -> {
                            if (ctx.faceDown()) {
                                ctx.flip(ScoiataelKeywords.AMBUSH_STEP);
                            }
                        })
                        .choice(SPRING_CHOICE, EffectContext::allRows,
                                (ctx, row) -> ctx.unitsOn(row).forEach(unit -> ctx.damage(unit, 1)))),
                // Ambush: When your opponent passes, boost adjacent units by 4. Spring: Boost adjacent units by 3.
                card(MAHAKAM_HORN, trap(ctx -> boostAdjacent(ctx, HORN_AMBUSH), ctx -> boostAdjacent(ctx, HORN_SPRING))
                        .whenever(Reaction.PLAYER_PASSED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy() && ctx.faceDown()) {
                                ctx.flip(ScoiataelKeywords.AMBUSH_STEP);
                            }
                        })),
                // Ambush: When your opponent plays a unit on their side of the battlefield, damage it by 5.
                // Spring: Damage a unit by 3.
                card(INCINERATING_TRAP, trap(ctx -> ctx.damage(ctx.memo(), INCINERATING_AMBUSH),
                        ctx -> ctx.choose(SPRING_CHOICE))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy() && ctx.state().sideOf(unit) == ctx.enemy() && ctx.faceDown()) {
                                ctx.flip(ScoiataelKeywords.AMBUSH_STEP, unit);
                            }
                        })
                        .choice(SPRING_CHOICE, Targets::anyUnit, (ctx, unit) -> ctx.damage(unit, INCINERATING_SPRING))),
                // Whenever an allied Trap is triggered, boost self by 2.
                card(ELVEN_SCOUT, CardScript.builder()
                        .whenever(Reaction.CARD_FLIPPED, (ctx, player, flipped, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(flipped, TRAP)) {
                                ctx.boost(ctx.self(), SCOUT_BOOST);
                            }
                        })),
                // Deploy: Move an allied Trap back to your hand, then play a Trap. (The Trap played is any Trap
                // in the hand, the returned one too; with no allied Trap on the board one is still played.)
                card(IORVETH, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Board.cards(ctx.state(), ctx.side()).stream()
                                .filter(id -> ctx.state().hasCategory(id, TRAP)).toList(), EffectContext::returnToHand)
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, ctx -> Targets.hand(ctx, ScoiataelAmbushCards::trapCard), EffectContext::playFromHand)),
                // If you have 4 or more Traps in your starting deck, play 2 of them at random. If you have 6 or
                // more Traps in your starting deck, play 2 of your choice instead. (They are played from the
                // deck.)
                card(IORVETHS_GAMBIT, CardScript.builder()
                        .deploy(ctx -> {
                            long traps = ctx.startingDeck(ctx.side()).stream().filter(id -> trapCard(ctx.state(), id))
                                    .count();
                            if (traps >= GAMBIT_CHOSEN) {
                                ctx.chooseUpTo(1, GAMBIT_PLAYS);
                            } else if (traps >= GAMBIT_RANDOM) {
                                ctx.random(Targets.deck(ctx, ScoiataelAmbushCards::trapCard), GAMBIT_PLAYS)
                                        .forEach(ctx::playFromDeck);
                            }
                        })
                        .choice(1, ctx -> Targets.deck(ctx, ScoiataelAmbushCards::trapCard), EffectContext::playFromDeck)),
                // Deploy: Transform all your face-up Traps into Elven Deadeyes. Devotion: Also transform your other
                // artifacts.
                card(ELDAIN, CardScript.builder()
                        .deploy(ctx -> {
                            boolean devotion = Conditions.devotion(ctx);
                            var state = ctx.state();
                            Board.cards(state, ctx.side()).stream()
                                    .filter(id -> state.def(id).type() == CardType.ARTIFACT)
                                    .filter(id -> devotion || (state.hasCategory(id, TRAP) && !state.faceDown(id)))
                                    .forEach(id -> ctx.transform(id, ELVEN_DEADEYE));
                        })));
    }

    /// "When your opponent plays a special card" (Serpent Trap).
    private static ReactionAbility enemyPlays() {
        return (ctx, player, _, _) -> {
            if (player == ctx.enemy() && ctx.faceDown()) {
                ctx.flip(ScoiataelKeywords.AMBUSH_STEP);
            }
        };
    }

    /// "When your opponent plays a card face up": a unit, special or artifact of theirs that does not
    /// lie face down; the flip carries it.
    private static ReactionAbility enemyPlaysFaceUp() {
        return (ctx, player, card, _) -> {
            if (player == ctx.enemy() && !ctx.state().faceDown(card) && ctx.faceDown()) {
                ctx.flip(ScoiataelKeywords.AMBUSH_STEP, card);
            }
        };
    }

    /// Crushing Trap's Ambush: the enemy row with the most units (melee on a tie) takes 2 on every unit.
    private static void crush(EffectContext ctx) {
        var state = ctx.state();
        int melee = Board.row(state, ctx.enemy(), Row.MELEE).size();
        var row = Board.row(state, ctx.enemy(), Row.RANGED).size() > melee ? Row.RANGED : Row.MELEE;
        ctx.unitsOn(new RowRef(ctx.enemy(), row).code()).forEach(unit -> ctx.damage(unit, CRUSHING_DAMAGE));
    }

    private static void boostAdjacent(EffectContext ctx, int amount) {
        adjacentUnits(ctx.state(), ctx.self()).forEach(unit -> ctx.boost(unit, amount));
    }

    /// A Trap card: an artifact with the Trap category.
    static boolean trapCard(GameState state, int id) {
        return state.def(id).type() == CardType.ARTIFACT && state.hasCategory(id, TRAP);
    }}
