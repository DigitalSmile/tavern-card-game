package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Statuses;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.infusion.Infusions.CULTIST;

/// Nilfgaard cards of the Cursed Toad set (ADR 0031), with Prophet and Torres var Emreis: Founder
/// and his Highest Priest (ADR 0034), and The Eternal Eclipse's Cultists (Infuse, ADR 0019).
public final class NilfgaardCursedToadCards {

    public static final int OBSIDIAN_MIRROR = 203110;
    public static final int BEAUCLAIR = 203141;
    public static final int GUILLAUME_DE_LAUNFAL = 203142;
    public static final int ARD_FEAINN = 203191;
    public static final int PROPHET = 203111;
    public static final int TORRES_VAR_EMREIS_FOUNDER = 203192;
    public static final int TORRES_VAR_EMREIS_HIGHEST_PRIEST = 203204;
    public static final int KNIGHT_CHALLENGER = 203144;
    public static final int BUHURT = 203143;
    public static final int THE_ETERNAL_ECLIPSE = 203063;
    public static final int MASTER_OF_CEREMONIES = 203064;
    public static final int ETERNAL_ECLIPSE_DEACON = 203065;
    public static final int ETERNAL_ECLIPSE_INITIATE = 203066;

    private static final int MIRROR_COPIES = 3;
    private static final int PROPHET_SELF_DAMAGE = 2;
    private static final int PROPHET_ADRENALINE = 2;
    private static final int TORRES_PICKS = 3;
    private static final int TORRES_LIMIT = 10;
    private static final int TORRES_SPY = 80;
    private static final int TORRES_BANISH = 81;
    private static final int PRIEST_TARGET = 82;
    private static final int PRIEST_PLAY = 83;
    private static final int PRIEST_CREATE = 84;
    private static final int PRIEST_BOOST_CREATED = 85;
    private static final int PRIEST_BOOST = 2;
    private static final int GUILLAUME_GRACE = 14;
    private static final int ARD_FEAINN_LOOK = 2;
    private static final int ARD_FEAINN_BLEEDING = 2;
    private static final String KNIGHT = "Knight";
    private static final String AGENT = "Agent";
    private static final String ARISTOCRAT = "Aristocrat";
    private static final int CEREMONY_TARGETS = 2;

    private NilfgaardCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Spawn 1-power copies of 3 enemy bronze units on their opposite row.
                card(OBSIDIAN_MIRROR, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, MIRROR_COPIES))
                        .choice(1, Targets.where(Targets::enemyUnit, Targets::bronze), (ctx, unit) -> ctx.spawnAt(
                                ctx.state().def(unit).id(), ctx.side(), Board.rowOf(ctx.state(), unit).orElseThrow(), -1, 1))),
                // Resilience. Deploy: Set an allied unit's power to match the highest-power enemy unit. Order: Reset
                // the power of a unit.
                card(BEAUCLAIR, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> {
                            if (!ctx.enemyUnits().isEmpty()) {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> Targets.highestEnemy(ctx)
                                .ifPresent(enemy -> ctx.setPower(unit, ctx.state().power(enemy))))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::anyUnit, (ctx, unit) -> ctx.reset(unit))),
                // Deploy: Boost self by the number of allied Knights on this row, then boost self and an enemy unit by
                // half of both units' power. Order (Grace 14): Move all statuses from an enemy unit to self. (Half of
                // the sum, rounded down, each, or up with rule variant HALVES_ROUND_UP; Vitality and Bleeding move only
                // with rule variant BLEEDING_AND_VITALITY_ARE_STATUSES, ADR 0036.)
                card(GUILLAUME_DE_LAUNFAL, CardScript.builder()
                        .deploy(ctx -> {
                            int knights = (int) ctx.thisRow().stream()
                                    .filter(id -> id != ctx.self() && ctx.state().hasCategory(id, KNIGHT)).count();
                            ctx.boost(ctx.self(), knights);
                            ctx.choose(1);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, enemy) -> {
                            int half = Abilities.half(ctx.state(), ctx.state().power(ctx.self()) + ctx.state().power(enemy));
                            ctx.boost(ctx.self(), half);
                            ctx.boost(enemy, half);
                        })
                        .graceOrder(GUILLAUME_GRACE, OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, enemy) -> {
                            if (Statuses.bleedingOrVitality(ctx.state(), enemy)) {
                                int vitality = ctx.state().vitality(enemy);
                                ctx.giveVitality(enemy, -vitality);
                                ctx.giveVitality(ctx.self(), vitality);
                            }
                            for (var status : Status.values()) {
                                if (ctx.state().hasStatus(enemy, status)) {
                                    ctx.remove(enemy, status);
                                    ctx.give(ctx.self(), status);
                                }
                            }
                        })),
                // Resilience. Order: Look at the top 2 cards from your deck, and choose one to move to the bottom. If
                // it was an Agent, give an enemy unit Spying. If it was an Aristocrat, give an enemy unit Bleeding
                // (2). Whenever you play an Aristocrat, refresh the Order. While in deck, when you play a gold
                // Aristocrat, Summon self to your Melee row.
                card(ARD_FEAINN, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .orderTarget(OrderSpec.once(), ctx -> Targets.topOfDeck(ctx, ctx.side(), ARD_FEAINN_LOOK),
                                (ctx, card) -> {
                                    ctx.putOnBottom(card);
                                    if (ctx.state().hasCategory(card, AGENT)) {
                                        ctx.choose(2);
                                    }
                                    if (ctx.state().hasCategory(card, ARISTOCRAT)) {
                                        ctx.choose(3);
                                    }
                                })
                        .choice(2, Targets::enemyUnit, (ctx, unit) -> ctx.give(unit, Status.SPYING))
                        .choice(3, Targets::enemyUnit, (ctx, unit) -> ctx.giveBleeding(unit, ARD_FEAINN_BLEEDING))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, ARISTOCRAT)) {
                                ctx.resetOrder(ctx.self());
                            }
                        })
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.hasCategory(unit, ARISTOCRAT)
                                    && state.def(unit).color() == CardColor.GOLD) {
                                ctx.summon(ctx.self(), Row.MELEE);
                            }
                        })),
                // Deploy: Gain Vitality equal to the amount of boost an enemy unit has.
                // Grace 8: Boost all units by 1.
                card(KNIGHT_CHALLENGER, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.giveVitality(ctx.self(),
                                Math.max(0, ctx.state().power(target) - ctx.state().def(target).power())))
                        .grace(8, ctx -> ctx.allUnits().forEach(id -> ctx.boost(id, 1)))),
                // Boost an enemy unit by 3, then an allied unit by 9.
                card(BUHURT, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.choose(2);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.boost(target, 3))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 9))),
                // Doomed. Scenario: Progress whenever you play a gold Cultist. Prologue: Spawn Eternal Eclipse
                // Initiate on this row. Chapter 1: Infuse all your non-Disloyal Cultists on the battlefield, in
                // your hand and in your deck with "Whenever you play a Cultist, boost self by 1, then increase
                // this value by 1 if it was a bronze". Chapter 2: Spawn and play Eternal Eclipse Deacon.
                card(THE_ETERNAL_ECLIPSE, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().def(unit).color() == CardColor.GOLD
                                        && ctx.state().hasCategory(unit, CULTIST),
                                ctx -> ctx.spawn(ETERNAL_ECLIPSE_INITIATE, ctx.side(), ctx.row().orElseThrow()),
                                ctx -> Stream.of(Board.units(ctx.state(), ctx.side()), ctx.hand(), ctx.deck())
                                        .flatMap(List::stream)
                                        .filter(id -> ctx.state().hasCategory(id, CULTIST)
                                                && !Targets.keyword("disloyal").test(ctx.state(), id))
                                        .forEach(id -> ctx.infuse(id, Infusions.CULTIST_FERVOR)),
                                ctx -> ctx.createAndPlay(ETERNAL_ECLIPSE_DEACON))
                        .statuses(Status.DOOMED)),
                // At the start of the game, Infuse 2 random gold non-Cultist units in your starting deck with
                // Cultist category and Infuse them with "After this card is played or Summoned, if you control 3
                // or more Cultists, damage the lowest-power Infused enemy unit by 3".
                card(MASTER_OF_CEREMONIES, CardScript.builder()
                        .gameStart(ctx -> {
                            var candidates = new ArrayList<>(ctx.startingDeck(ctx.side()).stream()
                                    .filter(id -> ctx.state().zoneOf(id) == Zone.DECK
                                            && Targets.unit(ctx.state(), id)
                                            && ctx.state().def(id).color() == CardColor.GOLD
                                            && !ctx.state().hasCategory(id, CULTIST))
                                    .toList());
                            for (int i = 0; i < CEREMONY_TARGETS && !candidates.isEmpty(); i++) {
                                int picked = ctx.random(candidates).orElseThrow();
                                candidates.remove(Integer.valueOf(picked));
                                ctx.infuseCategory(picked, CULTIST);
                                ctx.infuse(picked, Infusions.CEREMONY);
                            }
                        })),
                // Deploy: Infuse a unit in your hand with the Cultist category. Order: Infuse a unit in your deck
                // with the Cultist category.
                card(ETERNAL_ECLIPSE_DEACON, CardScript.builder()
                        .deployTarget(ctx -> Targets.hand(ctx, Targets::unit), NilfgaardCursedToadCards::makeCultist)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> Targets.deck(ctx, Targets::unit), NilfgaardCursedToadCards::makeCultist)),
                // Order: Infuse a bronze enemy unit with "Whenever your opponent plays a Cultist, damage self by
                // 1. Deathwish: Spawn a base copy of self on the opposite row, Infuse it with the Cultist
                // category, then set its power to the number of Cultists your opponent controls".
                card(ETERNAL_ECLIPSE_INITIATE, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets.where(Targets::enemyUnit, Targets::bronze),
                                (ctx, target) -> ctx.infuse(target, Infusions.INITIATE_MARK))));
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: Damage self by 2, then Lock all units in your opponent's hand until the end of round. The
                // next time your opponent plays a Locked unit, remove Lock from all units in your opponent's hand.
                // Adrenaline 2: Lock self instead. (The counter is 1 while the hand Lock waits for its first play.)
                card(PROPHET, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.damage(ctx.self(), PROPHET_SELF_DAMAGE);
                            if (Conditions.adrenaline(ctx, PROPHET_ADRENALINE)) {
                                ctx.give(ctx.self(), Status.LOCK);
                                return;
                            }
                            enemyHandUnits(ctx).forEach(id -> ctx.give(id, Status.LOCK));
                            ctx.addCounter(ctx.self(), 1 - ctx.counter());
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy() && ctx.counter() == 1 && ctx.state().hasStatus(unit, Status.LOCK)) {
                                ctx.addCounter(ctx.self(), -1);
                                Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.HAND))
                                        .forEach(id -> ctx.remove(id, Status.LOCK));
                            }
                        })),
                // Doomed. Deploy: Give Spying to 3 units with provision costs of 10 or less from your opponent's deck,
                // then Spawn base copies of them into your deck. Boost self by 1 for each provision below the limit.
                // Order: Banish up to 3 cards from your starting deck from your deck. While in hand or deck, evolve
                // after you win a round. (The 3 units are chosen.)
                card(TORRES_VAR_EMREIS_FOUNDER, Abilities.evolveAfterWin(TORRES_VAR_EMREIS_HIGHEST_PRIEST, CardScript.builder())
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.chooseUpTo(TORRES_SPY, TORRES_PICKS))
                        .choice(TORRES_SPY, ctx -> Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.DECK)).boxed()
                                        .filter(id -> Targets.unit(ctx.state(), id)
                                                && ctx.state().def(id).provision() <= TORRES_LIMIT).toList(),
                                (ctx, unit) -> {
                                    ctx.give(unit, Status.SPYING);
                                    ctx.createInDeck(ctx.state().def(unit).id());
                                    ctx.boost(ctx.self(), TORRES_LIMIT - ctx.state().def(unit).provision());
                                })
                        .order(OrderSpec.once(), ctx -> ctx.chooseUpToOptional(TORRES_BANISH, TORRES_PICKS))
                        .choice(TORRES_BANISH, ctx -> Targets.deck(ctx, GameView::fromStartingDeck),
                                (ctx, card) -> ctx.banish(card))),
                // Doomed. Assimilate. Deploy: Move a non-Doomed allied unit that is not from your starting deck,
                // excluding self, back to your hand, boost it by 2 and give it Doomed, then play a card. If there is
                // no valid target, Create and play a bronze unit from your opponent's faction and boost it by 2
                // instead.
                card(TORRES_VAR_EMREIS_HIGHEST_PRIEST, Abilities.assimilate(1, CardScript.builder())
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> {
                            if (priestTargets(ctx).isEmpty()) {
                                ctx.create(PRIEST_CREATE);
                            } else {
                                ctx.choose(PRIEST_TARGET);
                            }
                        })
                        .choice(PRIEST_TARGET, NilfgaardCursedToadCards::priestTargets, (ctx, unit) -> {
                            ctx.returnToHand(unit);
                            ctx.boost(unit, PRIEST_BOOST);
                            ctx.give(unit, Status.DOOMED);
                            ctx.choose(PRIEST_PLAY);
                        })
                        .choice(PRIEST_PLAY, EffectContext::hand, (ctx, card) -> ctx.playFromHand(card))
                        .creation(PRIEST_CREATE, Sources.opponentFaction(Sources.bronze().and(Sources.unit())), (ctx, cardId) -> {
                            int created = ctx.state().instanceCount();
                            ctx.createAndPlay(cardId);
                            ctx.then(PRIEST_BOOST_CREATED, created);
                        })
                        .step(PRIEST_BOOST_CREATED, ctx -> ctx.boost(ctx.memo(), PRIEST_BOOST))));
    }

    private static List<Integer> enemyHandUnits(EffectContext ctx) {
        return Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.HAND)).boxed()
                .filter(id -> Targets.unit(ctx.state(), id)).toList();
    }

    /// Highest Priest's targets: non-Doomed allied units that weren't in a starting deck.
    private static List<Integer> priestTargets(EffectContext ctx) {
        return ctx.otherAllyUnits().stream().filter(id -> !ctx.state().hasStatus(id, Status.DOOMED)
                && !ctx.state().fromStartingDeck(id)).toList();
    }

    private static void makeCultist(EffectContext ctx, int target) {
        ctx.infuseCategory(target, CULTIST);
    }
}
