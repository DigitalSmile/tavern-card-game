package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.common.Statuses;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.AUCKES;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.SERRIT;

/// Nilfgaard cards of M2 slice 13 (ADR 0023): the base set's unscripted Nilfgaard cards with the
/// tokens they make (The Guardian, Ace up the Sleeve), and Alba Spearman; Jan Calveit came with the
/// start placements of slice 14 (ADR 0024), Combat Engineer with the banked charges of slice 22
/// (ADR 0034).
public final class NilfgaardBaseSetCards {

    public static final int ALBA_SPEARMAN = 162312;
    public static final int INFILTRATOR = 200118;
    public static final int NAUZICAA_BRIGADE = 162310;
    public static final int SLAVE_DRIVER = 201612;
    public static final int SPOTTER = 162303;
    public static final int ARDAL_AEP_DAHY = 203094;
    public static final int ASSIRE_VAR_ANAHID = 162202;
    public static final int CANTARELLA = 162210;
    public static final int CYNTHIA = 162203;
    public static final int THE_GUARDIAN = 162401;
    public static final int EMHYR_VAR_EMREIS = 202881;
    public static final int FALSE_CIRI = 162212;
    public static final int FRINGILLA_VIGO = 162205;
    public static final int LETHO_OF_GULET = 162101;
    public static final int STEFAN_SKELLEN = 162106;
    public static final int ACE_UP_THE_SLEEVE = 203188;
    public static final int VILGEFORTZ = 162105;
    public static final int YENNEFERS_INVOCATION = 201601;
    public static final int JAN_CALVEIT = 203092;
    public static final int COMBAT_ENGINEER = 162313;

    private static final String SOLDIER = "Soldier";
    private static final String MACHINE = "Machine";
    private static final String ARISTOCRAT = "Aristocrat";
    private static final String TACTIC = "Tactic";
    private static final String MAGE = "Mage";
    private static final String CONSTRUCT = "Construct";
    private static final int SPOTTER_LOOK = 3;
    private static final int ARDAL_POWER = 2;
    private static final int TACTICS_PER_ACE = 3;
    private static final int FALSE_CIRI_GRACE = 8;

    private NilfgaardBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return Stream.of(bronzes(), golds(), tokens()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Deploy: Damage 2 enemy units by the number of statuses on units adjacent to the targets.
                card(ALBA_SPEARMAN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 2))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target,
                                Board.adjacent(ctx.state(), target).stream()
                                        .mapToInt(id -> Statuses.count(ctx.state(), id)).sum()))),
                // Melee: At the end of the round, shuffle self into your opponent's deck.
                card(INFILTRATOR, CardScript.builder()
                        .roundEnd(ctx -> {
                            if (ctx.state().zoneOf(ctx.self()) == Zone.MELEE) {
                                ctx.moveToDeck(ctx.self(), ctx.enemy(), DeckPosition.RANDOM);
                            }
                        })),
                // If your opponent has won a round this game, Summon self from your deck to a random allied row
                // when you play a Soldier.
                card(NAUZICAA_BRIGADE, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, SOLDIER)
                                    && ctx.state().roundWins(ctx.enemy()) > 0) {
                                ctx.summon(ctx.self(), Targets.randomRow(ctx));
                            }
                        })),
                // Deploy: Damage a bronze allied unit by 1, then Spawn a 1-power copy of it on this row. If it was
                // a Soldier, Spawn and play the copy instead.
                card(SLAVE_DRIVER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, Targets::bronze), (ctx, target) -> {
                            int cardId = ctx.state().def(target).id();
                            ctx.damage(target, 1);
                            if (ctx.state().hasCategory(target, SOLDIER)) {
                                ctx.createAndPlay(cardId, 1);
                            } else {
                                ctx.spawnAt(cardId, ctx.side(), ctx.row().orElseThrow(), -1, 1);
                            }
                        })),
                // Deploy: Look at the top 3 units in your opponent's deck, then choose one and gain Armor equal to
                // its power. Order: Lose all Armor and look at the top units in your deck up to that amount, then
                // choose one and gain Vitality equal to its power. If it's a bronze Soldier, boost self by its
                // power instead.
                card(SPOTTER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.respectingImmunity(ctx, Targets.topUnits(ctx, ctx.enemy(), SPOTTER_LOOK)),
                                (ctx, unit) -> ctx.gainArmor(ctx.self(), ctx.state().power(unit)))
                        .order(OrderSpec.once(), ctx -> {
                            int armor = ctx.state().armor(ctx.self());
                            ctx.loseArmor(ctx.self(), armor);
                            ctx.choose(2, armor);
                        })
                        .choice(2, ctx -> Targets.respectingImmunity(ctx, Targets.topUnits(ctx, ctx.side(), ctx.memo())), (ctx, unit) -> {
                            int power = ctx.state().power(unit);
                            if (Targets.bronze(ctx.state(), unit) && ctx.state().hasCategory(unit, SOLDIER)) {
                                ctx.boost(ctx.self(), power);
                            } else {
                                ctx.giveVitality(ctx.self(), power);
                            }
                        })));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Deploy (Ranged): If neither player has passed and your opponent's hand is not full, move a
                // non-Doomed enemy unit with power up to 2 to your opponent's hand, then draw a card. Increase the
                // maximum value by the number of Tactics in your starting deck.
                card(ARDAL_AEP_DAHY, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            var state = ctx.state();
                            if (!state.hasPassed(0) && !state.hasPassed(1)
                                    && state.zoneSize(ctx.enemy(), Zone.HAND) < state.rules().handLimit()) {
                                ctx.choose(1);
                            }
                        }))
                        .choice(1, ctx -> ctx.enemyUnits().stream()
                                        .filter(id -> !ctx.state().hasStatus(id, Status.DOOMED)
                                                && ctx.state().power(id) <= ARDAL_POWER + tactics(ctx)).toList(),
                                (ctx, target) -> {
                                    ctx.returnToHand(target);
                                    ctx.draw(ctx.side());
                                })),
                // Deploy (Melee): Shuffle a card from your opponent's graveyard into their deck. Deploy (Ranged):
                // Shuffle a card from your graveyard into your deck.
                card(ASSIRE_VAR_ANAHID, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true),
                                (ctx, target) -> ctx.shuffleIntoDeck(target))
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(), (_, _) -> true),
                                (ctx, target) -> ctx.shuffleIntoDeck(target))),
                // Disloyal. Deploy: Play the top card from your opponent's deck.
                card(CANTARELLA, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> Targets.topOfDeck(ctx, ctx.enemy(), (_, _) -> true).ifPresent(ctx::playFromDeck))),
                // Deploy (Melee): Spawn The Guardian on top of your opponent's deck.
                card(CYNTHIA, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE,
                                ctx -> ctx.createInDeck(THE_GUARDIAN, ctx.enemy(), DeckPosition.TOP)))),
                // Deploy: Play a bronze Soldier or Aristocrat from your hand, then draw a card. Whenever your
                // opponent plays a unit, give it Spying. Order: Seize a 1-power enemy unit with Spying. Devotion:
                // At the end of your turn, refresh this card's Order.
                card(EMHYR_VAR_EMREIS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.bronze(s, id)
                                        && (s.hasCategory(id, SOLDIER) || s.hasCategory(id, ARISTOCRAT))),
                                (ctx, card) -> {
                                    ctx.playFromHand(card);
                                    ctx.draw(ctx.side());
                                })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.give(unit, Status.SPYING);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets.where(Targets::enemyUnit,
                                        (s, id) -> s.power(id) == 1 && s.hasStatus(id, Status.SPYING)),
                                (ctx, target) -> ctx.seize(target))
                        .turnEnd(ctx -> {
                            if (Conditions.devotion(ctx)) {
                                ctx.resetOrder(ctx.self());
                            }
                        })),
                // Disloyal. Deploy: Play a bronze Tactic from your graveyard and give it Doomed. At the end of
                // your turn, boost self by 1. Grace 8: Move self to the opposite row and Purify self.
                card(FALSE_CIRI, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(),
                                        (s, id) -> Targets.bronze(s, id) && s.hasCategory(id, TACTIC)),
                                (ctx, tactic) -> {
                                    ctx.give(tactic, Status.DOOMED);
                                    ctx.playFromGraveyard(tactic);
                                })
                        .turnEnd(ctx -> ctx.boost(ctx.self(), 1))
                        .grace(FALSE_CIRI_GRACE, ctx -> {
                            ctx.moveAcross(ctx.self());
                            ctx.purify(ctx.self());
                        })),
                // Deploy: Damage an enemy unit by 2. Increase the number of targets by 1 for each adjacent Mage or
                // Construct.
                card(FRINGILLA_VIGO, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 1 + (int) ctx.adjacent().stream()
                                .filter(id -> ctx.state().hasCategory(id, MAGE) || ctx.state().hasCategory(id, CONSTRUCT))
                                .count()))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Deploy: If Auckes is in your hand, Lock an enemy unit. If Serrit is in your hand, damage an enemy
                // unit by 3. If both are in your hand, Lock a unit and damage it by 3.
                card(LETHO_OF_GULET, CardScript.builder()
                        .deploy(ctx -> {
                            boolean auckes = Conditions.cardInHand(ctx, AUCKES);
                            boolean serrit = Conditions.cardInHand(ctx, SERRIT);
                            if (auckes && serrit) {
                                ctx.choose(3);
                            } else if (auckes) {
                                ctx.choose(1);
                            } else if (serrit) {
                                ctx.choose(2);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .choice(3, Targets::anyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })),
                // Deploy: Spawn and play Ace up the Sleeve for each 3 Tactics in your starting deck.
                card(STEFAN_SKELLEN, CardScript.builder()
                        .deploy(ctx -> {
                            for (int i = 0; i < tactics(ctx) / TACTICS_PER_ACE; i++) {
                                ctx.createAndPlay(ACE_UP_THE_SLEEVE);
                            }
                        })),
                // Deploy (Melee): Destroy an enemy unit, then your opponent Summons the top bronze unit from their
                // deck to their random row. Deploy (Ranged): Destroy an allied unit, then Summon the top unit from
                // your deck to a random allied row.
                card(VILGEFORTZ, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.destroy(target);
                            ctx.then(3);
                        })
                        .choice(2, Targets::alliedUnit, (ctx, target) -> {
                            ctx.destroy(target);
                            ctx.then(4);
                        })
                        .step(3, ctx -> Targets.topOfDeck(ctx, ctx.enemy(), (s, id) -> Targets.unit(s, id)
                                && Targets.bronze(s, id)).ifPresent(id -> ctx.summonFor(id, ctx.enemy(), Targets.randomRow(ctx))))
                        .step(4, ctx -> Targets.topOfDeck(ctx, ctx.side(), Targets::unit)
                                .ifPresent(id -> ctx.summon(id, Targets.randomRow(ctx))))),
                // Move an enemy unit to the top of your deck.
                card(YENNEFERS_INVOCATION, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.moveToDeck(target, ctx.side(), DeckPosition.TOP))),
                // Deploy: Sort the cards in your deck from the highest to the lowest provision cost. At the start of
                // the game, move self up by one position in the deck for each Tactic in your starting deck. (M2
                // slice 14, ADR 0024.)
                card(JAN_CALVEIT, CardScript.builder()
                        .deploy(ctx -> ctx.sortDeck(ctx.side()))
                        .startPlacement(ctx -> ctx.moveInDeck(ctx.self(), tactics(ctx)))));
    }

    private static List<ScriptedCard> tokens() {
        return List.of(
                // Doomed.
                card(THE_GUARDIAN, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed. Damage an enemy unit by 2.
                card(ACE_UP_THE_SLEEVE, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))));
    }

    /// Tactics in the controller's starting deck, by definition.
    private static int tactics(EffectContext ctx) {
        GameState state = ctx.state();
        return (int) ctx.startingDeck(ctx.side()).stream().filter(id -> state.def(id).categories().contains(TACTIC))
                .count();
    }

    /// Cards of M2 slice 22 (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: Give 1 Charge to all allied Machines in hand, deck, and on the battlefield. (Hand and
                // deck cards bank the Charge until they enter the board.)
                card(COMBAT_ENGINEER, CardScript.builder()
                        .deploy(ctx -> Stream.of(ctx.allyUnits(), ctx.hand(), ctx.deck()).flatMap(List::stream)
                                .filter(id -> ctx.state().hasCategory(id, MACHINE)).forEach(id -> ctx.gainCharges(id, 1)))));
    }
}
