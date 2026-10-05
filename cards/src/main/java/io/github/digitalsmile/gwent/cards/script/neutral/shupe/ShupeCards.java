package io.github.digitalsmile.gwent.cards.script.neutral.shupe;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Shupe's Day Off and Shupe's adventures (M2 slice 12, ADR 0022): the special sends Shupe on one
/// of three adventures ([Adventure]), each adventure offers five Shupe units, and the chosen unit is
/// created and played.
public final class ShupeCards {

    public static final int SHUPES_DAY_OFF = 201627;
    public static final int SHUPE_MAGE = 201725;
    public static final int SHUPE_HUNTER = 201731;
    public static final int SHUPE_KNIGHT = 201737;

    // The Shupe units share their adventure's name, so their constants are named after their abilities.
    /// Deploy: Transform the rightmost card in each player's hand into a random special card.
    static final int MAGE_HANDS = 201726;
    /// Deploy: Move a random unit to the opposite row.
    static final int MAGE_MOVE = 201727;
    /// Deploy: Spawn a random row effect on each row for 3 turns.
    static final int MAGE_ROW_EFFECTS = 201728;
    /// Deploy: Split 13 damage randomly between all other units on the battlefield.
    static final int MAGE_SPLIT = 201729;
    /// Deploy: Spawn a random unit on a random row on each side of the battlefield.
    static final int MAGE_SPAWN = 201730;
    /// Deploy: Play a random card from your deck.
    static final int HUNTER_PLAY = 201732;
    /// Deploy: Damage 3 random enemy units by 3.
    static final int HUNTER_DAMAGE = 201733;
    /// Deploy: Destroy an enemy artifact.
    static final int HUNTER_ARTIFACT = 201734;
    /// Deploy: Destroy a random enemy unit.
    static final int HUNTER_DESTROY = 201735;
    /// Deploy: Spawn a random row effect on an enemy row for 3 turns.
    static final int HUNTER_ROW_EFFECT = 201736;
    /// Deploy: Damage an enemy unit by 4.
    static final int KNIGHT_DAMAGE = 201738;
    /// Deploy: Lock a unit.
    static final int KNIGHT_LOCK = 201739;
    /// Deploy: Boost a random unit in your hand by 2.
    static final int KNIGHT_HAND_BOOST = 201740;
    /// Deploy: Gain Resilience.
    static final int KNIGHT_RESILIENCE = 201741;
    /// Deploy: Boost an allied unit by 4.
    static final int KNIGHT_BOOST = 201742;

    private static final int ROW_EFFECT_TURNS = 3;
    private static final int SHUPE_OFFERS = 3;
    private static final int SPLIT_DAMAGE = 13;
    private static final int HUNTER_TARGETS = 3;
    private static final int HUNTER_DAMAGE_AMOUNT = 3;
    private static final int KNIGHT_DAMAGE_AMOUNT = 4;
    private static final int KNIGHT_HAND_BOOST_AMOUNT = 2;
    private static final int KNIGHT_BOOST_AMOUNT = 4;

    private ShupeCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(dayOffAndAdventures(), mage(), hunter(), knight()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> dayOffAndAdventures() {
        var cards = new ArrayList<ScriptedCard>();
        // If your starting deck has no duplicates, send Shupe on an adventure. (Each adventure is offered.)
        cards.add(card(SHUPES_DAY_OFF, CardScript.builder()
                .deploy(ctx -> {
                    if (Conditions.noDuplicates(ctx)) {
                        ctx.chooseCard(1);
                    }
                })
                .creation(1, Sources.cards(Adventure.cards()), EffectContext::createAndPlay)));
        // Send Shupe to the Ban Ard Academy / the forests of Dol Blathanna / the Imperial Court Military
        // Academy. (Each of the adventure's five Shupe units is offered, then created and played; with rule
        // variant SHUPE_THREE_OF_FIVE three of them at random, ADR 0036.)
        for (var adventure : Adventure.values()) {
            cards.add(card(adventure.card(), CardScript.builder()
                    .deploy(ctx -> {
                        if (ctx.state().rules().has(RuleVariant.SHUPE_THREE_OF_FIVE)) {
                            ctx.create(1, SHUPE_OFFERS);
                        } else {
                            ctx.chooseCard(1);
                        }
                    })
                    .creation(1, Sources.cards(adventure.unitIds()), EffectContext::createAndPlay)));
        }
        return cards;
    }

    private static List<ScriptedCard> mage() {
        return List.of(
                // Deploy: Transform the rightmost card in each player's hand into a random special card.
                card(MAGE_HANDS, CardScript.builder()
                        .deploy(ctx -> {
                            for (int player : players(ctx)) {
                                var hand = ctx.state().cards(player, Zone.HAND);
                                if (hand.length > 0) {
                                    ctx.createRandom(1, hand[hand.length - 1]);
                                }
                            }
                        })
                        .creation(1, Sources.catalog(def -> def.type() == CardType.SPECIAL),
                                (ctx, cardId) -> ctx.transform(ctx.memo(), cardId))),
                // Deploy: Move a random unit to the opposite row. (The same row on the other side, ADR 0023.)
                card(MAGE_MOVE, CardScript.builder()
                        .deploy(ctx -> ctx.random(ctx.otherUnits()).ifPresent(ctx::moveAcross))),
                // Deploy: Spawn a random row effect on each row for 3 turns.
                card(MAGE_ROW_EFFECTS, CardScript.builder()
                        .deploy(ctx -> ctx.allRows().forEach(code ->
                                ctx.spawnRowEffect(code, randomRowEffect(ctx), ROW_EFFECT_TURNS)))),
                // Deploy: Split 13 damage randomly between all other units on the battlefield. (One point at a
                // time, each to a unit still on the board; the memo counts the points left.)
                card(MAGE_SPLIT, CardScript.builder()
                        .deploy(ctx -> ctx.then(1, SPLIT_DAMAGE))
                        .step(1, ctx -> ctx.random(ctx.otherUnits()).ifPresent(unit -> {
                            ctx.damage(unit, 1);
                            if (ctx.memo() > 1) {
                                ctx.then(1, ctx.memo() - 1);
                            }
                        }))),
                // Deploy: Spawn a random unit on a random row on each side of the battlefield.
                card(MAGE_SPAWN, CardScript.builder()
                        .deploy(ctx -> {
                            for (int player : players(ctx)) {
                                ctx.createRandom(1, player);
                            }
                        })
                        .creation(1, Sources.catalog(def -> def.type() == CardType.UNIT),
                                (ctx, cardId) -> ctx.spawn(cardId, ctx.memo(), Targets.randomRow(ctx)))));
    }

    private static List<ScriptedCard> hunter() {
        return List.of(
                // Deploy: Play a random card from your deck.
                card(HUNTER_PLAY, CardScript.builder()
                        .deploy(ctx -> ctx.random(ctx.deck()).ifPresent(ctx::playFromDeck))),
                // Deploy: Damage 3 random enemy units by 3.
                card(HUNTER_DAMAGE, CardScript.builder()
                        .deploy(ctx -> ctx.random(ctx.enemyUnits(), HUNTER_TARGETS)
                                .forEach(unit -> ctx.damage(unit, HUNTER_DAMAGE_AMOUNT)))),
                // Deploy: Destroy an enemy artifact.
                card(HUNTER_ARTIFACT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Board.cards(ctx.state(), ctx.enemy()).stream()
                                .filter(id -> ctx.state().def(id).type() == CardType.ARTIFACT).toList(),
                                (ctx, artifact) -> ctx.destroy(artifact))),
                // Deploy: Destroy a random enemy unit.
                card(HUNTER_DESTROY, CardScript.builder()
                        .deploy(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(ctx::destroy))),
                // Deploy: Spawn a random row effect on an enemy row for 3 turns. (The row is chosen.)
                card(HUNTER_ROW_EFFECT, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()),
                                (ctx, code) -> ctx.spawnRowEffect(code, randomRowEffect(ctx), ROW_EFFECT_TURNS))));
    }

    private static List<ScriptedCard> knight() {
        return List.of(
                // Deploy: Damage an enemy unit by 4.
                card(KNIGHT_DAMAGE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, KNIGHT_DAMAGE_AMOUNT))),
                // Deploy: Lock a unit.
                card(KNIGHT_LOCK, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Deploy: Boost a random unit in your hand by 2.
                card(KNIGHT_HAND_BOOST, CardScript.builder()
                        .deploy(ctx -> ctx.random(Targets.hand(ctx, Targets::unit))
                                .ifPresent(unit -> ctx.boost(unit, KNIGHT_HAND_BOOST_AMOUNT)))),
                // Deploy: Gain Resilience.
                card(KNIGHT_RESILIENCE, CardScript.builder()
                        .deploy(ctx -> ctx.give(ctx.self(), Status.RESILIENCE))),
                // Deploy: Boost an allied unit by 4.
                card(KNIGHT_BOOST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, KNIGHT_BOOST_AMOUNT))));
    }

    /// The controller first, then the opponent ("each player", "each side").
    private static int[] players(EffectContext ctx) {
        return new int[]{ctx.side(), ctx.enemy()};
    }

    /// "a random row effect": any of the engine's row effects, drawn with the match PRNG.
    private static RowEffect randomRowEffect(EffectContext ctx) {
        var effects = RowEffect.values();
        return effects[ctx.random(IntStream.range(0, effects.length).boxed().toList()).orElseThrow()];
    }
}
