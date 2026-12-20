package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.MAD_CHARGE;

/// Northern Realms cards of the Cursed Toad set (ADR 0031) and the tokens they create; the knights who Infuse
/// their companions (ADR 0019).
public final class NorthernRealmsCursedToadCards {

    public static final int THE_MAIDENS_SHIELD = 203076;
    public static final int BRONWEN_THE_BOLD = 203077;
    public static final int MUTAGENERATOR = 203116;
    public static final int TRAVELING_PRIESTESS = 203117;
    public static final int BOHOLT = 203154;
    public static final int KENNET_AND_GAR = 203155;
    public static final int REAVER_HUNTERS = 203156;
    public static final int MELITELE = 203197;
    public static final int TEMPLE_OF_MELITELE_CONGREGATION = 203198;
    public static final int TEMPLE_OF_MELITELE_PILGRIMAGE = 203207;
    public static final int REAVER_SCOUT = 203157;
    public static final int DAMSEL_IN_DISTRESS = 203075;
    public static final int KNIGHT_ERRANT = 203078;
    public static final int SQUIRE = 203079;

    private static final String SOLDIER = "Soldier";
    private static final int SHIELD_SPAWN_GRACE = 8;
    private static final int SHIELD_BOOST_GRACE = 14;
    private static final int SHIELD_BOOST = 3;
    private static final int BRONWEN_GRACE = 5;
    private static final int MUTAGENERATOR_TARGETS = 5;
    private static final int PRIESTESS_DECK_CHARGES = 2;
    private static final int BOHOLT_BOOST = 2;
    private static final int KENNET_LIMIT = 2;
    private static final int MELITELE_DEPLOY = 5;
    private static final int MELITELE_MOTHER_PROVISION = 4;
    private static final int CONGREGATION_CREATES = 3;
    /// Melitele's counter: the bonus of her ability values times [#MELITELE_PHASES], plus the next
    /// ability of the cycle (0 Maiden, 1 Mother, 2 Crone).
    private static final int MELITELE_PHASES = 3;
    private static final int MAIDEN = 0;
    private static final int MOTHER = 1;
    private static final String KNIGHT = "Knight";

    private NorthernRealmsCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Shield. Grace 8: Spawn Bronwen the Bold to the right of self. Grace 14: Boost the allied Bronwen
                // the Bold by 3. Deathwish: Lock the allied Bronwen the Bold.
                card(THE_MAIDENS_SHIELD, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .grace(SHIELD_SPAWN_GRACE, ctx -> ctx.spawnAt(BRONWEN_THE_BOLD, ctx.side(), ctx.row().orElseThrow(),
                                ctx.state().indexOf(ctx.self()) + 1))
                        .grace(SHIELD_BOOST_GRACE, ctx -> bronwens(ctx).forEach(id -> ctx.boost(id, SHIELD_BOOST)))
                        .deathwish(ctx -> bronwens(ctx).forEach(id -> ctx.give(id, Status.LOCK)))),
                // Immunity. Order (Grace 5): Infuse an allied unit with "Whenever this unit receives a boost from
                // other abilities, boost self by the same amount".
                card(BRONWEN_THE_BOLD, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .graceOrder(BRONWEN_GRACE, OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> ctx.infuse(unit, Infusions.BOLD_ECHO))),
                // Whenever you play a unit on your Melee row, boost 5 random units on your side of battlefield with
                // the same provision cost by 1. Whenever you play a unit on your Ranged row, boost 5 random units in
                // your deck with the same provision cost by 1.
                card(MUTAGENERATOR, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player != ctx.side() || state.sideOf(unit) != ctx.side() || !state.zoneOf(unit).isRow()) {
                                return;
                            }
                            int cost = state.def(unit).provision();
                            var pool = state.zoneOf(unit) == Row.MELEE.zone() ? ctx.allyUnits() : Targets.deckUnits(ctx);
                            ctx.random(pool.stream().filter(id -> state.def(id).provision() == cost).toList(),
                                    MUTAGENERATOR_TARGETS).forEach(id -> ctx.boost(id, 1));
                        })),
                // Veil. Deploy: Gain 1 Charges. Whenever this unit is moved back into your deck, increase the number
                // of Charges by 2. Order: Boost an allied unit by 1. Whenever this unit is Inspired, gain Zeal.
                // Charge: 0. (Charges gained in the deck are banked until she enters the board, ADR 0034.)
                card(TRAVELING_PRIESTESS, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> ctx.gainCharges(ctx.self(), 1))
                        .orderTarget(OrderSpec.charges(0), Targets::alliedUnit, (ctx, unit) -> ctx.boost(unit, 1))
                        .wheneverIn(Zone.DECK, Reaction.DECK_CHANGED, (ctx, _, card, _) -> {
                            if (card == ctx.self()) {
                                ctx.gainCharges(ctx.self(), PRIESTESS_DECK_CHARGES);
                            }
                        })
                        .whenever(Reaction.BOOSTED, (ctx, _, unit, _) -> {
                            if (unit == ctx.self() && Abilities.inspired(ctx)) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })),
                // Formation. Order: Spawn a base copy of an allied bronze Soldier on its row. Whenever you Spawn a
                // Soldier, boost self by 2.
                card(BOHOLT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(),
                                Targets.where(Targets::alliedUnit, (s, id) -> Targets.bronze(s, id) && s.hasCategory(id, SOLDIER)),
                                (ctx, soldier) -> ctx.spawn(ctx.state().def(soldier).id(), ctx.side(),
                                        Board.rowOf(ctx.state(), soldier).orElseThrow()))
                        .whenever(Reaction.UNIT_SPAWNED, soldierSpawned(ctx -> ctx.boost(ctx.self(), BOHOLT_BOOST)))),
                // Formation. Order: Destroy an enemy unit with 2 or less power. Whenever you Spawn a Soldier, increase
                // the limit by 1. (The counter keeps the increase.)
                card(KENNET_AND_GAR, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), ctx -> ctx.enemyUnits().stream()
                                        .filter(id -> ctx.state().power(id) <= KENNET_LIMIT + ctx.counter()).toList(),
                                (ctx, unit) -> ctx.destroy(unit))
                        .whenever(Reaction.UNIT_SPAWNED, soldierSpawned(ctx -> ctx.addCounter(ctx.self(), 1)))),
                // Order: Spawn a base copy of self on this row and set its base power to 1 less than self. Bonded
                // (Melee): At the end of your turn, damage the highest-power enemy unit by 1. (The copy enters with
                // that power; its printed power stays its base power.)
                card(REAVER_HUNTERS, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            int power = ctx.state().power(ctx.self()) - 1;
                            if (power > 0) {
                                ctx.spawnAt(REAVER_HUNTERS, ctx.side(), Board.rowOf(ctx.state(), ctx.self()).orElseThrow(),
                                        -1, power);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.bonded(ctx) && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                Targets.highestEnemy(ctx).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Deploy: Boost an allied unit by 5. Whenever this unit is moved back into your deck, trigger an
                // ability from the cycle: Maiden - Boost all allied units by 0. Mother - Spawn a random 4-provision
                // Northern Realms unit on a random row where you control a unit. Crone - Boost self by 1, then
                // increase ability values by 1. (Every number of her abilities but the provision cost grows.)
                card(MELITELE, CardScript.builder()
                        .deployTarget(Targets::alliedUnit,
                                (ctx, unit) -> ctx.boost(unit, MELITELE_DEPLOY + meliteleBonus(ctx)))
                        .wheneverIn(Zone.DECK, Reaction.DECK_CHANGED, (ctx, _, card, _) -> {
                            if (card != ctx.self()) {
                                return;
                            }
                            int bonus = meliteleBonus(ctx);
                            int phase = ctx.counter() % MELITELE_PHASES;
                            switch (phase) {
                                case MAIDEN -> ctx.allyUnits().forEach(id -> ctx.boost(id, bonus));
                                case MOTHER -> ctx.createRandom(2, 0);
                                default -> {
                                    ctx.boost(ctx.self(), 1 + bonus);
                                    ctx.addCounter(ctx.self(), MELITELE_PHASES);
                                }
                            }
                            ctx.addCounter(ctx.self(), phase == MELITELE_PHASES - 1 ? -phase : 1);
                        })
                        .creation(2, Sources.catalog(Sources.faction(Faction.NORTHERN_REALMS).and(Sources.unit())
                                        .and(def -> def.provision() == MELITELE_MOTHER_PROVISION)),
                                (ctx, cardId) -> {
                                    var rows = Arrays.stream(Row.values())
                                            .filter(row -> Board.row(ctx.state(), ctx.side(), row).stream()
                                                    .anyMatch(id -> Targets.unit(ctx.state(), id)))
                                            .map(Row::ordinal).toList();
                                    ctx.random(rows).ifPresent(row -> ctx.spawn(cardId, ctx.side(), Row.values()[row]));
                                })),
                // Doomed. Immunity. Resilience. Deploy: Create a legendary unit from your faction that is not in your
                // starting deck 3 times, then shuffle them into your deck. Order: Draw a unit of your choice and
                // boost it by your hand size, then shuffle a card back into your deck. While in hand or deck, evolve
                // after you win a round.
                card(TEMPLE_OF_MELITELE_CONGREGATION, Abilities.evolveAfterWin(TEMPLE_OF_MELITELE_PILGRIMAGE, CardScript.builder())
                        .statuses(Status.DOOMED, Status.IMMUNITY, Status.RESILIENCE)
                        .deploy(ctx -> {
                            for (int i = 0; i < CONGREGATION_CREATES; i++) {
                                ctx.create(1);
                            }
                        })
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                                        .filter(Sources.faction(ctx.state().leader(ctx.side()).faction())
                                                .and(Sources.unit()).and(Sources.legendary()))
                                        .filter(def -> ctx.startingDeck(ctx.side()).stream()
                                                .noneMatch(id -> ctx.state().def(id).id() == def.id()))
                                        .toList(),
                                (ctx, cardId) -> ctx.createInDeck(cardId))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::deckUnits, (ctx, unit) -> {
                            ctx.drawCard(unit);
                            ctx.then(3, unit);
                        })
                        .step(3, ctx -> {
                            if (ctx.state().zoneOf(ctx.memo()) == Zone.HAND) {
                                ctx.boost(ctx.memo(), ctx.state().zoneSize(ctx.side(), Zone.HAND));
                            }
                            ctx.choose(4);
                        })
                        .choice(4, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))),
                // Doomed. Immunity. Resilience. Deploy: Shuffle an allied unit back into your deck, then shuffle an
                // enemy unit of the same power or less back into your opponent's deck. Order: Play the shuffled unit
                // from your deck. (The counter keeps the allied unit's instance id + 1.)
                card(TEMPLE_OF_MELITELE_PILGRIMAGE, CardScript.builder()
                        .statuses(Status.DOOMED, Status.IMMUNITY, Status.RESILIENCE)
                        .deployTarget(Targets::alliedUnit, (ctx, unit) -> {
                            ctx.addCounter(ctx.self(), unit + 1 - ctx.counter());
                            ctx.shuffleIntoDeck(unit);
                            ctx.choose(2, ctx.state().power(unit));
                        })
                        .choice(2, ctx -> ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) <= ctx.memo()).toList(),
                                (ctx, unit) -> ctx.shuffleIntoDeck(unit))
                        .order(OrderSpec.once(), ctx -> {
                            int unit = ctx.counter() - 1;
                            var state = ctx.state();
                            if (unit >= 0 && state.zoneOf(unit) == Zone.DECK && state.sideOf(unit) == ctx.side()) {
                                ctx.playFromDeck(unit);
                            }
                        })),
                // Order: Spawn and play a base copy of an allied Bronze Soldier, excluding self.
                card(REAVER_SCOUT, CardScript.builder()
                        .orderTarget(OrderSpec.once(),
                                Targets.where(Targets::alliedUnit, (s, id) -> Targets.bronze(s, id)
                                        && s.hasCategory(id, "Soldier")),
                                (ctx, target) -> ctx.createAndPlay(ctx.state().def(target).id()))),
                // Doomed. Scenario: Progress whenever you play a Knight. Prologue: Summon a bronze Knight from
                // your deck to this row. Chapter 1: Whenever an allied unit triggers Grace, boost its adjacent
                // units by 2. Chapter 2: Spawn and play Mad Charge.
                card(DAMSEL_IN_DISTRESS, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().hasCategory(unit, KNIGHT),
                                ctx -> Targets.topOfDeck(ctx, ctx.side(),
                                                (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                                        && s.hasCategory(id, KNIGHT))
                                        .ifPresent(knight -> ctx.summon(knight, ctx.row().orElseThrow())),
                                _ -> {
                                },
                                ctx -> ctx.createAndPlay(MAD_CHARGE))
                        .statuses(Status.DOOMED)
                        .whenever(Reaction.GRACE_TRIGGERED, (ctx, _, unit, _) -> {
                            if (ctx.counter() >= 1 && ctx.state().sideOf(unit) == ctx.side()) {
                                Board.adjacent(ctx.state(), unit).forEach(id -> ctx.boost(id, 2));
                            }
                        })),
                // At the end of your turn, boost self by 1 for each adjacent boosted unit and damage self by 1
                // for each adjacent damaged unit. Grace 9: Give adjacent units Shield, then Infuse them with
                // "Whenever this unit loses Shield, boost it by 2".
                card(KNIGHT_ERRANT, CardScript.builder()
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            int boosted = 0;
                            int damaged = 0;
                            for (int id : ctx.adjacent()) {
                                int base = state.def(id).power();
                                boosted += state.power(id) > base ? 1 : 0;
                                damaged += state.power(id) < base ? 1 : 0;
                            }
                            ctx.boost(ctx.self(), boosted);
                            if (damaged > 0) {
                                ctx.damage(ctx.self(), damaged);
                            }
                        })
                        .grace(9, ctx -> ctx.adjacent().forEach(id -> {
                            ctx.give(id, Status.SHIELD);
                            ctx.infuse(id, Infusions.SHIELD_GUARD);
                        }))),
                // Order: Boost the next unit you play by 2. If it is a Knight, also Infuse it with "At the end of
                // your turn, boost self by 1". (The counter marks the waiting boost.)
                card(SQUIRE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.addCounter(ctx.self(), 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player != ctx.side() || ctx.counter() == 0) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), -1);
                            ctx.boost(unit, 2);
                            if (ctx.state().hasCategory(unit, "Knight")) {
                                ctx.infuse(unit, Infusions.SQUIRE_DRILL);
                            }
                        })));
    }

    /// The allied Bronwens the Bold.
    private static List<Integer> bronwens(EffectContext ctx) {
        return ctx.allyUnits().stream().filter(id -> ctx.state().def(id).id() == BRONWEN_THE_BOLD).toList();
    }

    /// "Whenever you Spawn a Soldier": a Soldier Spawned on the controller's side during their turn.
    private static ReactionAbility soldierSpawned(Ability ability) {
        return (ctx, player, unit, _) -> {
            if (player == ctx.side() && ctx.state().activePlayer() == ctx.side() && unit != ctx.self()
                    && ctx.state().hasCategory(unit, SOLDIER)) {
                ability.run(ctx);
            }
        };
    }

    /// How much Melitele's Crone raised her ability values.
    private static int meliteleBonus(EffectContext ctx) {
        return ctx.counter() / MELITELE_PHASES;
    }
}
