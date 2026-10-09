package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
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
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.ELF;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.MELEE_STEP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.RANGED_STEP;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;

/// The rest of the Scoia'tael base set (sets `BaseSet` and `Unmillable` of dump 14.4.0) after the
/// starter deck: the Dwarves and their Armor (Barricade), the hand buffs, the Elves and Dryads, and
/// the specials. Ambush and the Traps are not here (Iorveth, Iorveth's Gambit, Eldain, Elven Scout
/// and the five Traps wait for face-down cards). Each entry quotes the card text it implements.
/// Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
public final class ScoiataelBaseSetCards {

    public static final int MORANA_RUNESTONE = 201585;
    public static final int ISENGRIMS_COUNCIL = 201615;
    public static final int CALL_OF_THE_FOREST = 201779;

    public static final int VRIHEDD_SAPPERS = 142307;
    public static final int DWARVEN_SKIRMISHER = 142305;
    public static final int MAHAKAM_DEFENDER = 142306;
    public static final int DWARVEN_MERCENARY = 142311;
    public static final int HAWKER_SUPPORT = 142312;
    public static final int MAHAKAM_GUARD = 142317;
    public static final int SCOIATAEL_NEOPHYTE = 142401;
    public static final int PYROTECHNICIAN = 200135;
    public static final int ELVEN_SCRIBE = 200138;
    public static final int PANTHER = 200139;
    public static final int DWARVEN_AGITATOR = 200293;
    public static final int ELVEN_SWORDMASTER = 200535;
    public static final int MAHAKAM_VOLUNTEERS = 201559;
    public static final int HALF_ELF_HUNTER = 201636;
    public static final int DOL_BLATHANNA_BOMBER = 142304;
    public static final int MAHAKAM_MARAUDER = 200042;
    public static final int HAWKER_SMUGGLER = 142315;
    public static final int FARSEER = 200136;

    public static final int BRAENN = 142209;
    public static final int MORENN = 142208;
    public static final int EIBHEAR_HATTORI = 200520;
    public static final int PAULIE_DAHLBERG = 201696;
    public static final int BARCLAY_ELS = 142207;
    public static final int AELIRENN = 142211;
    public static final int SHELDON_SKAGGS = 142212;
    public static final int XAVIER_MORAN = 200080;
    public static final int DENNIS_CRANMER = 142201;
    public static final int YARPEN_ZIGRIN = 142213;
    public static final int ELEYAS = 142214;
    public static final int PAVKO_GALE = 201676;
    public static final int SAESENTHESSIS = 142101;
    public static final int ZOLTAN_CHIVAY = 142105;
    public static final int AGLAIS = 142106;
    public static final int ITHLINNE_AEGLI = 142107;
    public static final int SASKIA = 200209;
    public static final int BROUVER_HOOG = 202884;
    public static final int MILVA_SHARPSHOOTER = 203097;
    public static final int SCHIRRU = 142108;
    public static final int SASKIA_COMMANDER = 203090;

    private static final String DWARF = "Dwarf";
    private static final String DRYAD = "Dryad";
    /// The categories Isengrim's Council looks for, one random card of each.
    private static final List<String> COUNCIL_CATEGORIES = List.of(DWARF, DRYAD, ELF);
    private static final int SCRIBE_COUNTER = 3;
    private static final int AELIRENN_ELVES = 5;
    private static final int BRAENN_DRYADS = 2;
    private static final int COMMANDER_CATEGORIES = 10;
    private static final int COMMANDER_TIMER = 3;
    /// Saskia's Spawns and, in the same order, the specials her Order then Spawns and plays.
    private static final List<Integer> SASKIA_SPAWNS = List.of(ELVEN_DEADEYE, ROWDY_DWARF, YOUNG_DRYAD);
    private static final List<Integer> SASKIA_ORDERS = List.of(WAYLAY, TEMPERING, DRYADS_CARESS);
    /// The Skirmisher's "If it survived" continuation and its Order's question.
    private static final int SURVIVED_STEP = 3;
    private static final int ORDER_STEP = 4;

    private ScoiataelBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specials(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Create and play a bronze Scoia'tael card.
                card(MORANA_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.faction(Faction.SCOIATAEL).and(Sources.bronze())),
                                (ctx, cardId) -> ctx.createAndPlay(cardId))),
                // Look at a random Dwarf, Dryad, and Elf from your deck, then play one and boost it by 2. (The
                // card remembers the three it looked at until one is picked.)
                card(ISENGRIMS_COUNCIL, CardScript.builder()
                        .deploy(ctx -> {
                            for (var category : COUNCIL_CATEGORIES) {
                                ctx.random(Targets.deck(ctx, Targets.category(category))).ifPresent(ctx::remember);
                            }
                            ctx.choose(1);
                        })
                        .choice(1, ctx -> ctx.state().remembered(ctx.self()).stream().distinct()
                                        .filter(id -> ctx.state().zoneOf(id) == Zone.DECK).toList(),
                                (ctx, unit) -> {
                                    ctx.state().remembered(ctx.self()).forEach(ctx::forget);
                                    ctx.playFromDeck(unit);
                                    ctx.boost(unit, 2);
                                })),
                // Play a non-Neutral unit from your deck and boost it by 1.
                card(CALL_OF_THE_FOREST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && !neutral(s, id)),
                                (ctx, unit) -> {
                                    ctx.playFromDeck(unit);
                                    ctx.boost(unit, 1);
                                })));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Deploy: Purify an allied unit. If you control an Elf, Purify any unit instead. (Sappers are an
                // Elf themselves, so on the board the second reading always holds.)
                card(VRIHEDD_SAPPERS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.alliedWithCategory(ctx, ELF).isEmpty()
                                ? Targets.alliedUnit(ctx) : Targets.anyUnit(ctx), (ctx, target) -> ctx.purify(target))),
                // Deploy (Melee): Damage an enemy unit by 3. If it survived, gain 1 Armor. Order (Barricade):
                // Damage an enemy unit by 3.
                card(DWARVEN_SKIRMISHER, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(MELEE_STEP)))
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 3);
                            ctx.then(SURVIVED_STEP, target);
                        })
                        .step(SURVIVED_STEP, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.memo())) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })
                        .order(OrderSpec.once(), ScoiataelKeywords.BARRICADE_ORDER, ctx -> ctx.choose(ORDER_STEP))
                        .choice(ORDER_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))),
                // Barricade: At the end of your turn, boost self by 1.
                card(MAHAKAM_DEFENDER, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Damage self by 1 for each non-Dwarf unit in your hand.
                card(DWARVEN_MERCENARY, CardScript.builder()
                        .deploy(ctx -> ctx.damage(ctx.self(), (int) Board.handUnits(ctx.state(), ctx.side()).stream()
                                .filter(id -> !ctx.state().hasCategory(id, DWARF)).count()))),
                // Deploy: Boost a unit in your hand by 1. If that unit was already boosted, boost by 3 instead.
                card(HAWKER_SUPPORT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Board.handUnits(ctx.state(), ctx.side()),
                                (ctx, unit) -> ctx.boost(unit, Board.isBoosted(ctx.state(), unit) ? 3 : 1))),
                // Deploy: Boost self by the number of allied Dwarves on this row. (The Guard counts itself.)
                card(MAHAKAM_GUARD, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), count(ctx, ctx.thisRow(), DWARF)))),
                // Deploy: Spawn a base copy of self on the other row. Order: Transform an allied Elf into an Elven
                // Deadeye. (The Neophyte may transform itself.)
                card(SCOIATAEL_NEOPHYTE, CardScript.builder()
                        .deploy(ctx -> ctx.row().ifPresent(row -> ctx.spawn(SCOIATAEL_NEOPHYTE, ctx.side(), row.other())))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.alliedWithCategory(ctx, ELF),
                                (ctx, elf) -> ctx.transform(elf, ELVEN_DEADEYE))),
                // Order: Damage a random enemy unit and self by 4.
                card(PYROTECHNICIAN, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 4));
                            ctx.damage(ctx.self(), 4);
                        })),
                // Whenever you play a special card, remove a Counter. Counter: 3. When the Counter reaches 0, boost
                // self by 6. (The state counts the Counters removed.)
                card(ELVEN_SCRIBE, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && ctx.counter() < SCRIBE_COUNTER) {
                                ctx.addCounter(ctx.self(), 1);
                                if (ctx.counter() + 1 == SCRIBE_COUNTER) {
                                    ctx.boost(ctx.self(), 6);
                                }
                            }
                        })),
                // Deploy (Melee): Damage an enemy unit by 2. Deploy (Ranged): Give an enemy unit Bleeding (4).
                card(PANTHER, CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .choice(RANGED_STEP, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 4))),
                // Deploy: Give 1 Armor to 2 Dwarves in your hand. Whenever you play a Dwarf, give it 1 Armor.
                card(DWARVEN_AGITATOR, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 2))
                        .choice(1, ctx -> Targets.hand(ctx, Targets.category(DWARF)), (ctx, dwarf) -> ctx.gainArmor(dwarf, 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, DWARF)) {
                                ctx.gainArmor(unit, 1);
                            }
                        })),
                // Order (Melee): Damage an enemy unit by 1. Cooldown: 2. Whenever you play an Elf, decrease the
                // Cooldown by 1.
                card(ELVEN_SWORDMASTER, CardScript.builder()
                        .order(OrderSpec.cooldown(2), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, ELF)) {
                                ctx.reduceCooldown(ctx.self(), 1);
                            }
                        })),
                // Deploy: If you control a Dwarf, Summon all copies of self from your deck to this row. (Another
                // Dwarf: the Volunteers do not count themselves.)
                card(MAHAKAM_VOLUNTEERS, CardScript.builder()
                        .deploy(ctx -> {
                            if (count(ctx, ctx.otherAllyUnits(), DWARF) > 0) {
                                var row = ctx.row().orElseThrow();
                                Targets.deck(ctx, (s, id) -> s.def(id).id() == MAHAKAM_VOLUNTEERS)
                                        .forEach(id -> ctx.summon(id, row));
                            }
                        })),
                // Harmony. Deploy: Spawn an Elven Deadeye on this row.
                card(HALF_ELF_HUNTER, ScoiataelKeywords.harmony(CardScript.builder()
                        .deploy(ctx -> ctx.row().ifPresent(row -> ctx.spawn(ELVEN_DEADEYE, ctx.side(), row))))),
                // Deploy: Damage 2 random enemy units by 2.
                card(DOL_BLATHANNA_BOMBER, CardScript.builder()
                        .deploy(ctx -> ctx.random(ctx.enemyUnits(), 2).forEach(target -> ctx.damage(target, 2)))),
                // Deploy: Gain Vitality equal to an allied unit's Armor. Barricade: Boost self by that amount instead.
                card(MAHAKAM_MARAUDER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            int armor = ctx.state().armor(target);
                            if (Conditions.barricade(ctx)) {
                                ctx.boost(ctx.self(), armor);
                            } else if (armor > 0) {
                                ctx.giveVitality(ctx.self(), armor);
                            }
                        })),
                // Melee: At the end of your turn, boost a random unit in your hand by 1.
                card(HAWKER_SMUGGLER, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.zone() == Zone.MELEE) {
                                ctx.random(Board.handUnits(ctx.state(), ctx.side())).ifPresent(unit -> ctx.boost(unit, 1));
                            }
                        })),
                // Deploy: Boost an unboosted unit in your hand by the number of boosted units in your hand.
                card(FARSEER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Board.handUnits(ctx.state(), ctx.side()).stream()
                                        .filter(id -> !Board.isBoosted(ctx.state(), id)).toList(),
                                (ctx, unit) -> ctx.boost(unit, (int) Board.handUnits(ctx.state(), ctx.side()).stream()
                                        .filter(id -> Board.isBoosted(ctx.state(), id)).count()))));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Deploy: If you control 2 or more allied Dryads, gain Zeal. Order: Damage an enemy unit by 1.
                // Charges: 3 (Braenn counts herself among the Dryads.)
                card(BRAENN, CardScript.builder()
                        .deploy(ctx -> {
                            if (count(ctx, ctx.allyUnits(), DRYAD) >= BRAENN_DRYADS) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Deploy (Melee): Damage an enemy unit by 2. Deploy (Ranged): Lock a unit.
                card(MORENN, CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .choice(RANGED_STEP, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Whenever you play an artifact, boost the lowest-power allied unit by 3.
                card(EIBHEAR_HATTORI, CardScript.builder()
                        .whenever(Reaction.ARTIFACT_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                Board.lowestOne(ctx.state(), ctx.allyUnits()).ifPresent(unit -> ctx.boost(unit, 3));
                            }
                        })),
                // Deploy: Move a unit to the other row. Order: Give an allied unit 2 Armor.
                card(PAULIE_DAHLBERG, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, ScoiataelStarterCards::moveToOtherRow)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, 2))),
                // Deploy: Give each allied Dwarf 1 Armor. If they already had Armor, boost them by 1 instead.
                card(BARCLAY_ELS, CardScript.builder()
                        .deploy(ctx -> Targets.alliedWithCategory(ctx, DWARF).forEach(dwarf -> {
                            if (ctx.state().armor(dwarf) > 0) {
                                ctx.boost(dwarf, 1);
                            } else {
                                ctx.gainArmor(dwarf, 1);
                            }
                        }))),
                // At the end of your turn, if you control 5 or more Elves, Summon self from your deck to your Melee
                // row.
                card(AELIRENN, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && count(ctx, ctx.allyUnits(), ELF) >= AELIRENN_ELVES) {
                                ctx.summon(ctx.self(), Row.MELEE);
                            }
                        })),
                // Deploy (Melee): Damage an enemy unit by the amount Sheldon is boosted.
                card(SHELDON_SKAGGS, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, boostOn(ctx.state(), ctx.self())))),
                // Melee: Whenever you play a Dwarf, gain 1 Armor. Barricade: At the end of your turn, boost self by 1.
                card(XAVIER_MORAN, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (ctx.zone() == Zone.MELEE && player == ctx.side() && ctx.state().hasCategory(unit, DWARF)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Boost adjacent units by an amount equal to their Armor.
                card(DENNIS_CRANMER, CardScript.builder()
                        .deploy(ctx -> ctx.adjacent().forEach(unit -> ctx.boost(unit, ctx.state().armor(unit))))),
                // Deploy: Damage an enemy unit by 3. Barricade: At the end of your turn, lose Armor and boost self by
                // that much.
                card(YARPEN_ZIGRIN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .turnEnd(ctx -> {
                            int armor = ctx.state().armor(ctx.self());
                            if (armor > 0) {
                                ctx.loseArmor(ctx.self(), armor);
                                ctx.boost(ctx.self(), armor);
                            }
                        })),
                // Deploy: Destroy an allied unit, then Spawn 2 Elven Deadeyes on this row.
                card(ELEYAS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.destroy(target);
                            ctx.row().ifPresent(row -> {
                                ctx.spawn(ELVEN_DEADEYE, ctx.side(), row);
                                ctx.spawn(ELVEN_DEADEYE, ctx.side(), row);
                            });
                        })),
                // Harmony. Order (Ranged): Damage a unit by 1. If you control only non-Neutral units, damage by 2
                // instead. Cooldown: 1
                card(PAVKO_GALE, ScoiataelKeywords.harmony(CardScript.builder()
                        .order(OrderSpec.cooldown(1), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target,
                                ctx.allyUnits().stream().noneMatch(id -> neutral(ctx.state(), id)) ? 2 : 1)))),
                // Immunity. Order: Remove this unit's Immunity until the start of your next turn. (The counter
                // marks an Immunity to give back.)
                card(SAESENTHESSIS, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .order(OrderSpec.once(), ctx -> {
                            ctx.remove(ctx.self(), Status.IMMUNITY);
                            ctx.addCounter(ctx.self(), 1);
                        })
                        .turnStart(ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.give(ctx.self(), Status.IMMUNITY);
                                ctx.addCounter(ctx.self(), -1);
                            }
                        })),
                // Resilience. Deploy: Boost adjacent Dwarves by 2.
                card(ZOLTAN_CHIVAY, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.adjacent().stream().filter(id -> ctx.state().hasCategory(id, DWARF))
                                .forEach(dwarf -> ctx.boost(dwarf, 2)))),
                // Deploy: At the end of this turn, double the amount of boost on self. (The counter marks the turn
                // end to act on.)
                card(AGLAIS, CardScript.builder()
                        .deploy(ctx -> ctx.addCounter(ctx.self(), 1))
                        .turnEnd(ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.addCounter(ctx.self(), -1);
                                ctx.boost(ctx.self(), boostOn(ctx.state(), ctx.self()));
                            }
                        })),
                // Deploy: Boost a non-Neutral unit in hand by 4.
                card(ITHLINNE_AEGLI, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && !neutral(s, id)),
                                (ctx, unit) -> ctx.boost(unit, 4))),
                // Deploy: Spawn an Elven Deadeye, Rowdy Dwarf, or Young Dryad on this row. Gain an Order ability
                // based on the unit you Spawned: Elven Deadeye - Order: Spawn and play Waylay. Rowdy Dwarf - Order:
                // Spawn and play Tempering. Young Dryad - Order: Spawn and play Dryad's Caress. (The counter keeps
                // the choice: 1, 2 or 3; the Order needs one.)
                card(SASKIA, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(ELVEN_DEADEYE, ROWDY_DWARF, YOUNG_DRYAD), (ctx, cardId) -> {
                            ctx.row().ifPresent(row -> ctx.spawn(cardId, ctx.side(), row));
                            ctx.addCounter(ctx.self(), SASKIA_SPAWNS.indexOf(cardId) + 1 - ctx.counter());
                        })
                        .order(OrderSpec.once(), (state, self) -> state.counter(self) > 0,
                                ctx -> ctx.createAndPlay(SASKIA_ORDERS.get(ctx.counter() - 1)))),
                // Deploy: Gain 1 Armor for each Dwarf in your hand. Barricade: At the end of your turn, boost all
                // Dwarves with Armor on this row by 1, then lose 1 Armor.
                card(BROUVER_HOOG, CardScript.builder()
                        .deploy(ctx -> ctx.gainArmor(ctx.self(), Targets.hand(ctx, Targets.category(DWARF)).size()))
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.thisRow().stream()
                                        .filter(id -> ctx.state().hasCategory(id, DWARF) && ctx.state().armor(id) > 0)
                                        .forEach(dwarf -> ctx.boost(dwarf, 1));
                                ctx.loseArmor(ctx.self(), 1);
                            }
                        })),
                // Zeal. Order: Damage an enemy unit by 1. Deathblow: Shuffle self back into your deck. Whenever an
                // enemy unit moves during your turn, Summon self from your deck to the opposite row, then damage it
                // by 1. (The opposite row: the row of the controller facing the one the unit moved to.)
                card(MILVA_SHARPSHOOTER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> ctx.shuffleIntoDeck(ctx.self()))
                        .wheneverIn(Zone.DECK, Reaction.UNIT_MOVED, (ctx, side, unit, _) -> {
                            if (side == ctx.enemy() && ctx.state().activePlayer() == ctx.side()) {
                                Board.rowOf(ctx.state(), unit).ifPresent(row -> {
                                    ctx.summon(ctx.self(), row);
                                    ctx.damage(unit, 1);
                                });
                            }
                        })),
                // Zeal. Order: Destroy all other units with power equal to Schirrú.
                card(SCHIRRU, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            int power = ctx.state().power(ctx.self());
                            ctx.otherUnits().stream().filter(id -> ctx.state().power(id) == power).forEach(ctx::destroy);
                        })),
                // Immunity. Deploy: If you have at least 10 different primary categories in your starting deck,
                // Summon a random bronze non-Neutral unit with a primary category that is not on your side of the
                // battlefield from your deck to this row. Timer 3: Repeat the Deploy ability and reset the Timer.
                card(SASKIA_COMMANDER, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .deploy(ScoiataelBaseSetCards::commanderSummon)
                        .timer(COMMANDER_TIMER, ctx -> {
                            ctx.repeatDeploy(ctx.self());
                            ctx.setTimer(ctx.self(), COMMANDER_TIMER);
                        })));
    }

    /// Saskia: Commander's Deploy: with 10 primary categories in the starting deck (every card's
    /// counts), a random bronze non-Neutral deck unit whose primary category no allied unit has.
    private static void commanderSummon(EffectContext ctx) {
        var state = ctx.state();
        if (ScoiataelKeywords.primaryCategories(state, ctx.startingDeck(ctx.side())).size() < COMMANDER_CATEGORIES) {
            return;
        }
        var onBoard = ScoiataelKeywords.primaryCategories(state, ctx.allyUnits());
        var candidates = Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id) && !neutral(s, id)
                && ScoiataelKeywords.primaryCategory(s, id).map(category -> !onBoard.contains(category)).orElse(false));
        ctx.random(candidates).ifPresent(unit -> ctx.summon(unit, ctx.row().orElseThrow()));
    }

    /// Cards of `category` among `ids` ("the number of allied Dwarves on this row").
    private static int count(EffectContext ctx, List<Integer> ids, String category) {
        return (int) ids.stream().filter(id -> ctx.state().hasCategory(id, category)).count();
    }

    /// "The amount `id` is boosted": its power above its base power, 0 if not boosted.
    private static int boostOn(GameState state, int id) {
        return Math.max(0, state.power(id) - state.basePower(id));
    }

    private static boolean neutral(GameState state, int id) {
        return state.def(id).faction() == Faction.NEUTRAL;
    }
}
