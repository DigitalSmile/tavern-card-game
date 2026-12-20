package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.RUNEWORD;

/// Northern Realms cards of the Price of Power set (ADR 0029; Tissaia de Vries: ADR 0034): the Ban Ard and
/// Aretuza mages with Patience (ADR 0018). A Patience value is the card's base value (the number in brackets)
/// plus its counter.
public final class NorthernRealmsPriceOfPowerCards {

    public static final int CASTING_CONTEST = 202919;
    public static final int CHAPTER_OF_WIZARDS = 203049;
    public static final int RAFFARDS_VENGEANCE = 203050;
    public static final int TISSAIA_DE_VRIES = 202989;
    public static final int GERHART_OF_AELLE = 202917;
    public static final int ISTREDD = 202918;
    public static final int BAN_ARD_STUDENT = 202920;
    public static final int LETICIA_CHARBONNEAU = 202990;
    public static final int PRACTICE_MAKES_PERFECT = 202991;
    public static final int ARETUZA_STUDENT = 202992;
    public static final int ALUMNI = 203051;
    public static final int MEDITATING_MAGE = 203052;

    private static final String MAGE = "Mage";
    private static final String SOLDIER = "Soldier";
    private static final int CONTEST_BOOST = 5;
    private static final int RAFFARD_COOLDOWN = 5;
    private static final int RAFFARD_DAMAGE = 2;
    private static final String SPELL = "Spell";
    private static final int ISTREDD_SHUFFLE = 3;
    private static final int LETICIA_GROWTH = 1;

    private NorthernRealmsPriceOfPowerCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Boost an allied unit by 5. If it's bronze, reset its Order ability and give it Zeal.
                card(CASTING_CONTEST, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, unit) -> {
                            ctx.boost(unit, CONTEST_BOOST);
                            if (Targets.bronze(ctx.state(), unit)) {
                                ctx.resetOrder(unit);
                                ctx.give(unit, Status.ZEAL);
                            }
                        })),
                // Resilience. Deploy: Spawn and play Runeword. Order: Spawn on this row a base copy of the last bronze
                // allied Mage you played. (The counter keeps that card id, from the plays it saw.)
                card(CHAPTER_OF_WIZARDS, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.createAndPlay(RUNEWORD))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && Targets.bronze(state, unit) && state.hasCategory(unit, MAGE)) {
                                ctx.addCounter(ctx.self(), state.def(unit).id() - ctx.counter());
                            }
                        })
                        .order(OrderSpec.once(), (state, self) -> state.counter(self) > 0,
                                ctx -> ctx.spawn(ctx.counter(), ctx.side(), ctx.row().orElseThrow()))),
                // Order: Play a bronze unit from your hand, then draw a card. Cooldown: 5. Crew: Whenever you play a
                // unit next to this card, damage a random enemy unit by 2. Mages contribute to this card's Crew
                // ability.
                card(RAFFARDS_VENGEANCE, CardScript.builder()
                        .order(OrderSpec.cooldown(RAFFARD_COOLDOWN), ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, unit) -> ctx.playFromHand(unit))
                        .step(2, ctx -> ctx.draw(ctx.side()))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && Board.adjacent(ctx.state(), ctx.self()).contains(unit) && crew(ctx)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, RAFFARD_DAMAGE));
                            }
                        })),
                // Patience. Zeal. Order: Create and play a [4]-provision cost Spell.
                card(GERHART_OF_AELLE, CardScript.builder()
                        .patience()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.create(1))
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                                        .filter(Sources.category(SPELL))
                                        .filter(def -> def.provision() == 4 + ctx.counter()).toList(),
                                EffectContext::createAndPlay)),
                // Patience. Zeal. Order: Draw up to [1] card(s), then shuffle the same number of cards back
                // into your deck. Whenever you draw a unit card, boost it by 1, if it's not a unit, boost self
                // by 1 instead.
                card(ISTREDD, CardScript.builder()
                        .patience()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            int draws = Math.min(1 + ctx.counter(), ctx.deck().size());
                            for (int i = 0; i < draws; i++) {
                                ctx.draw(ctx.side());
                            }
                            if (draws > 0) {
                                ctx.then(ISTREDD_SHUFFLE, draws);
                            }
                        })
                        .step(ISTREDD_SHUFFLE, ctx -> ctx.chooseUpTo(2, ctx.memo()))
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))
                        .whenever(Reaction.CARD_DRAWN, (ctx, player, drawn, _) -> {
                            if (player == ctx.side()) {
                                ctx.boost(Targets.unit(ctx.state(), drawn) ? drawn : ctx.self(), 1);
                            }
                        })),
                // Patience (Melee). Order (Melee): Damage an enemy unit by [0].
                card(BAN_ARD_STUDENT, CardScript.builder()
                        .patience(Abilities.ON_MELEE)
                        .orderTarget(OrderSpec.once(), Abilities.ON_MELEE, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, ctx.counter()))),
                // Patience. Order (Ranged): At the end of this turn, the Patience value of allied units is
                // increased by [1] instead. (At the end of the turn, for the allies whose Order is unused
                // then; her own Order was used, so she doesn't grow; ADR 0035.)
                card(LETICIA_CHARBONNEAU, CardScript.builder()
                        .patience()
                        .order(OrderSpec.once(), Abilities.ON_RANGED,
                                ctx -> ctx.setPatienceGrowth(LETICIA_GROWTH + ctx.counter()))),
                // Shuffle an allied bronze Mage back into your deck, then play a random bronze Mage from your
                // deck and boost it by 0. Increase the boost by 1 for each unit with Patience you played this
                // game.
                card(PRACTICE_MAKES_PERFECT, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> Targets.bronze(s, id) && isMage(s, id)),
                                (ctx, mage) -> ctx.shuffleIntoDeck(mage))
                        .step(2, ctx -> ctx.random(Targets.deck(ctx,
                                        (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id) && isMage(s, id)))
                                .ifPresent(mage -> {
                                    ctx.playFromDeck(mage);
                                    ctx.boost(mage, patienceUnitsPlayed(ctx));
                                }))),
                // Patience (Ranged). Order (Ranged): Boost an allied unit by [0].
                card(ARETUZA_STUDENT, CardScript.builder()
                        .patience(Abilities.ON_RANGED)
                        .orderTarget(OrderSpec.once(), Abilities.ON_RANGED, Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, ctx.counter()))),
                // Deploy: If the damage and boost values are equal to, or higher than 4, gain Zeal. Order (Melee):
                // Damage an enemy unit by 0. Order (Ranged): Boost an allied unit by 0. The damage and boost
                // values correspond to the highest Patience achieved by your Ban Ard Students or Aretuza
                // Students this game, respectively.
                card(ALUMNI, CardScript.builder()
                        .deploy(ctx -> {
                            if (highestPatience(ctx, BAN_ARD_STUDENT) >= 4 && highestPatience(ctx, ARETUZA_STUDENT) >= 4) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(ctx.state().zoneOf(ctx.self()) == Zone.MELEE ? 1 : 2))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, highestPatience(ctx, BAN_ARD_STUDENT)))
                        .choice(2, Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, highestPatience(ctx, ARETUZA_STUDENT)))),
                // Patience. Order: Gain Vitality [0]. Bonded: Also gain Resilience.
                card(MEDITATING_MAGE, CardScript.builder()
                        .patience()
                        .order(OrderSpec.once(), ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.giveVitality(ctx.self(), ctx.counter());
                            }
                            if (Conditions.bonded(ctx)) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                            }
                        })));
    }

    /// `Crew` with Mages counting as Soldiers.
    private static boolean crew(EffectContext ctx) {
        var neighbours = Board.adjacent(ctx.state(), ctx.self());
        return Conditions.crew(ctx) || neighbours.size() == 2 && neighbours.stream()
                .allMatch(id -> ctx.state().hasCategory(id, SOLDIER) || ctx.state().hasCategory(id, MAGE));
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: At the end of this turn, reset the Order of all allied Mages that used their Order during
                // this turn. (The counter keeps the turn she was deployed.)
                card(TISSAIA_DE_VRIES, CardScript.builder()
                        .deploy(ctx -> ctx.addCounter(ctx.self(), ctx.state().turn() - ctx.counter()))
                        .whenever(Reaction.TURN_ENDED, (ctx, _, _, _) -> {
                            var state = ctx.state();
                            if (ctx.counter() != state.turn()) {
                                return;
                            }
                            Arrays.stream(state.ordersThisTurn()).distinct()
                                    .filter(id -> state.zoneOf(id).isRow() && state.sideOf(id) == ctx.side()
                                            && state.hasCategory(id, MAGE))
                                    .forEach(ctx::resetOrder);
                        })));
    }

    private static boolean isMage(GameView state, int id) {
        return state.hasCategory(id, MAGE);
    }

    /// Whether the card has Patience: its script says so (the keyword also marks cards that only
    /// mention Patience, such as Aretuza Adept).
    private static boolean hasPatience(EffectContext ctx, int id) {
        return ctx.script(id).flatMap(CardScript::patience).isPresent();
    }

    /// Units with Patience the controller played this game: their own Patience units that left the
    /// hand and deck for the board, the graveyard or banishment (ADR 0018).
    private static int patienceUnitsPlayed(EffectContext ctx) {
        var state = ctx.state();
        int count = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            var zone = state.zoneOf(id);
            if (state.owner(id) == ctx.side() && state.def(id).type() == CardType.UNIT && hasPatience(ctx, id)
                    && (zone.isRow() || zone == Zone.GRAVEYARD || zone == Zone.BANISHED)) {
                count++;
            }
        }
        return count;
    }

    /// The highest Patience any of the controller's copies of `student` reached this game. Counters
    /// never shrink, so the current highest is the highest ever reached.
    private static int highestPatience(EffectContext ctx, int student) {
        var state = ctx.state();
        int highest = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.owner(id) == ctx.side() && state.def(id).id() == student) {
                highest = Math.max(highest, state.counter(id));
            }
        }
        return highest;
    }
}
