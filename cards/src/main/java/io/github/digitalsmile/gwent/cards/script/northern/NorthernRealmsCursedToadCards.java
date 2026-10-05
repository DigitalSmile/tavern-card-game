package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.Faction;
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

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Northern Realms cards of M2 slice 19 (ADR 0031): the Cursed Toad set's unscripted Northern Realms
/// cards and the tokens they create.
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
                        .order(OrderSpec.once(), Abilities.grace(BRONWEN_GRACE), ctx -> ctx.choose(1))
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
                // Charge: 0. (The counter banks the Charges gained in the deck until the next Deploy.)
                card(TRAVELING_PRIESTESS, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> {
                            ctx.gainCharges(ctx.self(), 1 + ctx.counter());
                            ctx.addCounter(ctx.self(), -ctx.counter());
                        })
                        .order(OrderSpec.charges(0), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> ctx.boost(unit, 1))
                        .wheneverIn(Zone.DECK, Reaction.DECK_CHANGED, (ctx, _, card, _) -> {
                            if (card == ctx.self()) {
                                ctx.addCounter(ctx.self(), PRIESTESS_DECK_CHARGES);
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
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> Targets.bronze(s, id) && s.hasCategory(id, SOLDIER)),
                                (ctx, soldier) -> ctx.spawn(ctx.state().def(soldier).id(), ctx.side(),
                                        Board.rowOf(ctx.state(), soldier).orElseThrow()))
                        .whenever(Reaction.UNIT_SPAWNED, soldierSpawned(ctx -> ctx.boost(ctx.self(), BOHOLT_BOOST)))),
                // Formation. Order: Destroy an enemy unit with 2 or less power. Whenever you Spawn a Soldier, increase
                // the limit by 1. (The counter keeps the increase.)
                card(KENNET_AND_GAR, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.enemyUnits().stream()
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
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> ctx.boost(unit, MELITELE_DEPLOY + meliteleBonus(ctx)))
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
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> {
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
