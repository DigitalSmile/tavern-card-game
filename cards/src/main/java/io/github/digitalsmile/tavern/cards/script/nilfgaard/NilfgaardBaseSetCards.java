package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Statuses;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.BATTLE_PREPARATION;
import static io.github.digitalsmile.tavern.rules.card.Faction.NILFGAARD;

/// Nilfgaard cards of the base set (ADR 0023), its Unmillable cards included, with the tokens they make (The Guardian,
/// Ace up the Sleeve, Cow Carcass), and Alba Spearman; Jan Calveit uses the start placements (ADR 0024), Combat
/// Engineer the banked charges (ADR 0034).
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
    public static final int PETER_SAAR_GWYNLEVE = 162204;
    public static final int VANHEMAR = 162207;
    public static final int NILFGAARDIAN_KNIGHT = 162318;
    public static final int STANDARD_BEARER = 200294;
    public static final int ALBA_ARMORED_CAVALRY = 200296;
    public static final int IMPERA_BRIGADE = 162307;
    public static final int EMISSARY = 162314;
    public static final int MASTER_OF_DISGUISE = 201616;
    public static final int CAHIR_DYFFRYN = 162104;
    public static final int RECRUIT = 201617;
    public static final int CADAVERINE = 201662;
    public static final int IMPERA_ENFORCERS = 162308;
    public static final int SWEERS = 162206;
    public static final int VATTIER_DE_RIDEAUX = 162103;
    public static final int IMPERIAL_DIPLOMACY = 162315;
    public static final int BRIBERY = 163201;
    public static final int DAZHBOG_RUNESTONE = 201583;
    public static final int MANGONEL = 162317;
    public static final int ASSASSINATION = 200115;
    public static final int NAUZICAA_SERGEANT = 162309;
    public static final int CEALLACH_DYFFRYN = 162213;
    public static final int TREASON = 163101;
    public static final int LEO_BONHART = 200031;
    public static final int RAINFARN_OF_ATTRE = 200032;
    public static final int VREEMDE = 200050;
    public static final int EXPERIMENTAL_REMEDY = 162304;
    public static final int ROT_TOSSER = 162302;
    public static final int COW_CARCASS = 162402;
    public static final int FIRE_SCORPION = 162306;
    public static final int HEFTY_HELGE = 200041;
    public static final int MAGNE_DIVISION = 200044;
    public static final int VENENDAL_ELITE = 200518;
    public static final int MENNO_COEHOORN = 162102;
    public static final int SERRIT = 162209;
    public static final int AUCKES = 162208;
    public static final int LETHO_KINGSLAYER = 201603;
    public static final int SLAVE_INFANTRY = 201610;
    public static final int DEITHWEN_ARBALEST = 162305;
    public static final int TIBOR_EGGEBRACHT = 162107;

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
    private static final int DEITHWEN_COUNTER = 6;
    /// Tibor Eggebracht: "Whenever this card enters the battlefield, your opponent draws a card. If your
    /// opponent has already passed or their hand is full, damage self by 12 instead."
    private static final Ability TIBOR_ENTERS = ctx -> {
        var state = ctx.state();
        if (state.hasPassed(ctx.enemy()) || state.zoneSize(ctx.enemy(), Zone.HAND) >= state.rules().handLimit()) {
            ctx.damage(ctx.self(), 12);
        } else {
            ctx.draw(ctx.enemy());
        }
    };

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
                        .deployTarget(Targets.where(Targets::alliedUnit, Targets::bronze), (ctx, target) -> {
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
                        .deployTarget(ctx -> Targets.respectingImmunity(ctx,
                                        Targets.topUnits(ctx, ctx.enemy(), SPOTTER_LOOK)),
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
                        })),
                // Deploy: Boost an enemy unit by 2.
                card(NILFGAARDIAN_KNIGHT, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.boost(target, 2))),
                // Deploy: Boost self by 1 for each boosted enemy unit.
                card(STANDARD_BEARER, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(),
                                (int) ctx.enemyUnits().stream().filter(id -> Board.isBoosted(ctx.state(), id)).count()))),
                // Deploy (Melee): Lock an enemy unit.
                card(ALBA_ARMORED_CAVALRY, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Deploy: Damage all Spying units on the opposite row by 1.
                card(IMPERA_BRIGADE, CardScript.builder()
                        .deploy(ctx -> ctx.oppositeRow().stream()
                                .filter(id -> ctx.state().hasStatus(id, Status.SPYING))
                                .forEach(id -> ctx.damage(id, 1)))),
                // Disloyal. Deploy: Boost an allied unit by 7.
                card(EMISSARY, CardScript.builder()
                        .disloyal()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 7))),
                // At the end of your turn, if there is a Locked enemy unit, boost self by 1.
                card(MASTER_OF_DISGUISE, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.enemyUnits().stream().anyMatch(id -> ctx.state().hasStatus(id, Status.LOCK))) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Order: Play a bronze Soldier from your deck, then shuffle self into your deck.
                card(RECRUIT, CardScript.builder()
                        .orderTarget(OrderSpec.once(),
                                Targets.where(Targets::deckUnits, (s, id) -> s.def(id).color() == CardColor.BRONZE
                                        && s.hasCategory(id, "Soldier")),
                                (ctx, target) -> {
                                    ctx.playFromDeck(target);
                                    ctx.shuffleIntoDeck(ctx.self());
                                })),
                // Zeal. Order: Damage an enemy unit by 1. Charge: 1. Deathblow: Gain 1 Armor.
                // Whenever an enemy unit gains Spying, gain 1 Charge.
                card(IMPERA_ENFORCERS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.charges(1), Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> ctx.gainArmor(ctx.self(), 1))
                        .whenever(Reaction.STATUS_GAINED, (ctx, player, _, status) -> {
                            if (player == ctx.enemy() && status == Status.SPYING.ordinal()) {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })),
                // Create and play a bronze card from your opponent's faction.
                card(IMPERIAL_DIPLOMACY, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.opponentFaction(Sources.bronze()), EffectContext::createAndPlay)),
                // Zeal. Order: Damage an enemy unit by 1. For each Spying unit adjacent to it, increase the
                // damage by 1. Charges: 2.
                card(MANGONEL, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.charges(2), Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1
                                + (int) Board.adjacent(ctx.state(), target).stream()
                                .filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count()))),
                // Damage a unit by 6. Decrease the damage by 1 for each adjacent non-Spying unit.
                card(ASSASSINATION, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.damage(target, 6
                                - (int) Board.adjacent(ctx.state(), target).stream()
                                .filter(id -> !ctx.state().hasStatus(id, Status.SPYING)).count()))),
                // Deploy: If your opponent has won a round this game, Spawn and play Battle Preparation.
                card(NAUZICAA_SERGEANT, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.state().roundWins(ctx.enemy()) > 0) {
                                ctx.createAndPlay(BATTLE_PREPARATION);
                            }
                        })),
                // Play a Bronze unit from your opponent's graveyard.
                card(EXPERIMENTAL_REMEDY, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.enemy(),
                                        (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, target) -> ctx.playFromGraveyard(target))),
                // Order: Spawn and play a Cow Carcass. Charge: 1.
                card(ROT_TOSSER, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.createAndPlay(COW_CARCASS))),
                // Order: Damage a unit by 1. Charge: 1. Whenever you play a Tactic, gain 1 Charge.
                card(FIRE_SCORPION, CardScript.builder()
                        .orderTarget(OrderSpec.charges(1), Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.SPECIAL_PLAYED, chargeOnTactic())),
                // Deploy: Play a Tactic from your hand, then draw a card.
                card(MAGNE_DIVISION, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.draw(ctx.side());
                        })
                        .choice(1, ctx -> Targets.hand(ctx, Targets.category(TACTIC)), (ctx, target) -> ctx.playFromHand(target))),
                // Deploy: Boost self by 1 for each Tactic in your hand.
                card(VENENDAL_ELITE, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), Targets.hand(ctx, Targets.category(TACTIC)).size()))),
                // Deploy: Transform an allied unit into Slave Infantry.
                card(SLAVE_INFANTRY, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> ctx.transform(target, SLAVE_INFANTRY))),
                // Whenever an enemy unit gains a status during your turn, damage it by 1. Counter: 6. The
                // Counter goes first: a unit whose damage is a status (Sigvald's Bleeding) reacts again at
                // once, and must see the Counter already spent (ADR 0147).
                card(DEITHWEN_ARBALEST, CardScript.builder()
                        .whenever(Reaction.STATUS_GAINED, (ctx, _, unit, _) -> {
                            var state = ctx.state();
                            if (state.sideOf(unit) != ctx.side() && state.activePlayer() == ctx.side()
                                    && ctx.counter() < DEITHWEN_COUNTER) {
                                ctx.addCounter(ctx.self(), 1);
                                ctx.damage(unit, 1);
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
                        .deployTarget(ctx -> Targets.hand(ctx, (s, id) -> Targets.bronze(s, id)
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
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.side(),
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
                        .deployTarget(Targets::enemyUnit,
                                (ctx, target) -> ctx.moveToDeck(target, ctx.side(), DeckPosition.TOP))),
                // Deploy: Sort the cards in your deck from the highest to the lowest provision cost. At the start of
                // the game, move self up by one position in the deck for each Tactic in your starting deck. (ADR
                // 0024.)
                card(JAN_CALVEIT, CardScript.builder()
                        .deploy(ctx -> ctx.sortDeck(ctx.side()))
                        .startPlacement(ctx -> ctx.moveInDeck(ctx.self(), tactics(ctx)))),
                // Deploy: Reset the power of a unit.
                card(PETER_SAAR_GWYNLEVE, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.reset(target))),
                // Deploy (Ranged): Destroy a Locked enemy unit.
                card(VANHEMAR, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.hasStatus(id, Status.LOCK)),
                                (ctx, target) -> ctx.destroy(target))),
                // Melee: Whenever an enemy unit receives a boost during your turn, boost self by the same amount.
                card(CAHIR_DYFFRYN, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, player, _, amount) -> {
                            if (player == ctx.enemy() && ctx.state().activePlayer() == ctx.side()
                                    && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                ctx.boost(ctx.self(), amount);
                            }
                        })),
                // Poison an enemy unit, then Spawn a base copy of it on the opposite row.
                card(CADAVERINE, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target);
                            ctx.poison(target);
                            row.ifPresent(r -> ctx.spawn(ctx.state().def(target).id(), ctx.side(), r));
                        })),
                // Deploy (Melee): Seize an enemy unit with 3 or less power.
                card(SWEERS, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 3),
                                (ctx, target) -> ctx.seize(target))),
                // Order: Lock an enemy unit. Conspiracy: Seize it instead.
                card(VATTIER_DE_RIDEAUX, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.conspiracy(ctx.state(), target)) {
                                ctx.seize(target);
                            } else {
                                ctx.give(target, Status.LOCK);
                            }
                        })),
                // Create and play a unit from your opponent's starting deck.
                card(BRIBERY, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.startingDeck(true, Sources.unit()), EffectContext::createAndPlay)),
                // Create and play a bronze Nilfgaard card.
                card(DAZHBOG_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(NILFGAARD))),
                                EffectContext::createAndPlay)),
                // Deploy: Purify all allied units on this row.
                card(CEALLACH_DYFFRYN, CardScript.builder()
                        .deploy(ctx -> ctx.thisRow().forEach(ctx::purify))),
                // Give Spying to an enemy unit and damage adjacent units by its power.
                card(TREASON, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            int power = ctx.state().power(target);
                            ctx.give(target, Status.SPYING);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.damage(id, power));
                        })),
                // Deploy (Melee): Destroy an enemy unit with 9 or more power. Deploy (Ranged): Destroy an enemy Witcher.
                card(LEO_BONHART, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))
                        .choice(2, Targets.where(Targets::enemyUnit, (s, id) -> s.hasCategory(id, "Witcher")),
                                (ctx, target) -> ctx.destroy(target))),
                // Disloyal. Deploy: Boost an allied unit by the combined power of units adjacent to self.
                card(RAINFARN_OF_ATTRE, CardScript.builder()
                        .disloyal()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.adjacent().stream()
                                .mapToInt(ctx.state()::power).sum()))),
                // Deploy: Boost an allied Soldier and all copies of it by 2.
                card(VREEMDE, CardScript.builder()
                        .deployTarget(Targets.where(Targets::alliedUnit, (s, id) -> s.hasCategory(id, "Soldier")),
                                (ctx, target) -> ctx.allyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> ctx.boost(id, 2)))),
                // Shield. Order: Damage a unit by 2. Charge: 1. Whenever you play a Tactic, gain 1 Charge.
                card(HEFTY_HELGE, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .orderTarget(OrderSpec.charges(1), Targets::anyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .whenever(Reaction.SPECIAL_PLAYED, chargeOnTactic())),
                // Deploy (Ranged): Play a Tactic from your deck.
                card(MENNO_COEHOORN, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category(TACTIC)), (ctx, target) -> ctx.playFromDeck(target))),
                // Deploy: Damage an enemy unit by 2. If Auckes is in your hand, damage that unit by 4 instead.
                card(SERRIT, CardScript.builder()
                        .deployTarget(Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, Conditions.cardInHand(ctx, AUCKES) ? 4 : 2))),
                // Deploy: Lock an enemy unit. If Serrit is in your hand, Lock all copies of that unit on your
                // opponent's side instead.
                card(AUCKES, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.cardInHand(ctx, SERRIT)) {
                                ctx.enemyUnits().stream().filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> ctx.give(id, Status.LOCK));
                            } else {
                                ctx.give(target, Status.LOCK);
                            }
                        })),
                // Deploy: Transform into a base copy of a unit without changing power.
                card(LETHO_KINGSLAYER, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            int power = ctx.state().power(ctx.self());
                            ctx.transform(ctx.self(), ctx.state().def(target).id());
                            ctx.setPower(ctx.self(), power);
                        })),
                // Immunity. At the end of your turn, Infuse a random enemy unit with "Whenever this unit receives
                // a status, damage self by 1". Whenever this card enters the battlefield, your opponent draws a
                // card. If your opponent has already passed or their hand is full, damage self by 12 instead.
                card(TIBOR_EGGEBRACHT, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .turnEnd(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.infuse(id, Infusions.STATUS_PAIN)))
                        .deploy(TIBOR_ENTERS)
                        .summoned(TIBOR_ENTERS)));
    }

    private static List<ScriptedCard> tokens() {
        return List.of(
                // Doomed.
                card(THE_GUARDIAN, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed. Damage an enemy unit by 2.
                card(ACE_UP_THE_SLEEVE, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Doomed. Disloyal. At the end of your turn, Poison adjacent units and destroy self.
                card(COW_CARCASS, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .disloyal()
                        .turnEnd(ctx -> {
                            ctx.adjacent().forEach(ctx::poison);
                            ctx.destroy(ctx.self());
                        })));
    }

    /// Tactics in the controller's starting deck, by definition.
    private static int tactics(EffectContext ctx) {
        GameView state = ctx.state();
        return (int) ctx.startingDeck(ctx.side()).stream().filter(id -> state.def(id).categories().contains(TACTIC))
                .count();
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: Give 1 Charge to all allied Machines in hand, deck, and on the battlefield. (Hand and
                // deck cards bank the Charge until they enter the board.)
                card(COMBAT_ENGINEER, CardScript.builder()
                        .deploy(ctx -> Stream.of(ctx.allyUnits(), ctx.hand(), ctx.deck()).flatMap(List::stream)
                                .filter(id -> ctx.state().hasCategory(id, MACHINE)).forEach(id -> ctx.gainCharges(id, 1)))));
    }

    /// "Whenever you play a Tactic, gain 1 Charge."
    private static ReactionAbility chargeOnTactic() {
        return (ctx, player, subject, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(subject, TACTIC)) {
                ctx.gainCharges(ctx.self(), 1);
            }
        };
    }
}
