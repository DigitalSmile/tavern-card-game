package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelWayOfTheWitcherCards.SABER_TOOTH_TIGER;

/// The Scoia'tael tokens the base set's cards Spawn (Elven Deadeye, Rowdy Dwarf, Young Dryad,
/// Wandering Treant) and the cards of later sets it Spawns and plays: Tempering (Mahakam Forge,
/// Saskia), Dryad's Caress (Saskia) and Brokilon Sentinel (Precision Strike); Dana Méadbh (Call of
/// Harmony) and Treant Mantis: Strike (Treant Mantis: Stalk) of the Crimson Curse set (ADR 0112); Saber-Tooth
/// Tiger: Stealth (Saber-Tooth Tiger) of the Way of the Witcher set; Eithné's evolutions (Eithné: Young Queen) and
/// the three modes of Shaping Nature of the Master Mirror set; Saov Ainmhi'dh: Unity (Saov Ainmhi'dh) of the Price of
/// Power set; Lake Guardian: Dawn Aspect, Loc Feainn: Convergence and Dana Méadbh: Caretaker (Mysteries of Loc Feainn,
/// Quarixis, Dana Méadbh: Provider) and the Frog (Frog Mating Season) of the Cursed Toad set, Cargo (The Heist) of the
/// Uroboros set. Tempering is an Iron Judgment card. Each entry quotes the card text it implements.
public final class ScoiataelTokenCards {

    public static final int ELVEN_DEADEYE = 202184;
    public static final int ROWDY_DWARF = 202477;
    public static final int YOUNG_DRYAD = 202682;
    public static final int WANDERING_TREANT = 202683;
    public static final int BROKILON_SENTINEL = 202273;
    public static final int TEMPERING = 202473;
    public static final int DRYADS_CARESS = 202269;
    public static final int DANA_MEADBH = 202705;
    public static final int TREANT_MANTIS_STRIKE = 202293;
    public static final int SABER_TOOTH_TIGER_STEALTH = 202872;
    public static final int EITHNE_MOTHER = 202671;
    public static final int EITHNE_WRATH_OF_BROKILON = 202672;
    public static final int SHAPING_NATURE_VEIL = 202700;
    public static final int SHAPING_NATURE_BOOST = 202701;
    public static final int SHAPING_NATURE_VITALITY = 202702;
    public static final int SAOV_AINMHIDH_UNITY = 203021;
    public static final int LAKE_GUARDIAN_DAWN_ASPECT = 203127;
    public static final int FROG = 203153;
    public static final int LOC_FEAINN_CONVERGENCE = 203169;
    public static final int DANA_MEADBH_CARETAKER = 203206;
    public static final int CARGO = 203237;

    /// The unit question of Shaping Nature: Veil ([#shapingNatureModes]).
    static final int SHAPING_VEIL_STEP = 71;
    /// The unit question of Shaping Nature: Boost.
    static final int SHAPING_BOOST_STEP = 72;
    /// The unit question of Shaping Nature: Vitality.
    static final int SHAPING_VITALITY_STEP = 73;

    private static final String DWARF = "Dwarf";
    private static final String DRYAD = "Dryad";
    private static final int STEALTH_DAMAGE = 2;
    private static final int MOTHER_DRYADS = 2;
    private static final int SHAPING_VEIL_BOOST = 7;
    private static final int SHAPING_BOOST = 9;
    private static final int SHAPING_VITALITY_BOOST = 6;
    private static final int SHAPING_VITALITY = 6;
    private static final int UNITY_COUNTER = 2;
    private static final int CARETAKER_BOOST = 2;
    private static final Set<String> CARGO_CATEGORIES = Set.of("Agent", "Bandit", "Soldier");
    /// A card's own target question (the cards of the Uroboros and Cursed Toad sets).
    private static final int TARGET_STEP = 1;
    /// A Create question.
    private static final int CREATE_STEP = 2;

    private ScoiataelTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(ELVEN_DEADEYE, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(ROWDY_DWARF, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed. Symbiosis.
                card(YOUNG_DRYAD, ScoiataelKeywords.symbiosis(CardScript.builder().statuses(Status.DOOMED))),
                // Doomed.
                card(WANDERING_TREANT, CardScript.builder().statuses(Status.DOOMED)),
                // Deploy: Damage an enemy unit by 2. Deathblow: Also Summon all copies of self from your deck to
                // this row.
                card(BROKILON_SENTINEL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> {
                            var row = ctx.row().orElse(Row.MELEE);
                            Targets.deck(ctx, (s, id) -> s.def(id).id() == BROKILON_SENTINEL)
                                    .forEach(id -> ctx.summon(id, row));
                        })),
                // Boost an allied unit by 5. If it's a Dwarf, also give it 2 Armor.
                card(TEMPERING, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            if (ctx.state().hasCategory(target, DWARF)) {
                                ctx.gainArmor(target, 2);
                            }
                        })),
                // Purify an allied unit and boost it by 3. If you control a Dryad, also give it Vitality (3).
                card(DRYADS_CARESS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.boost(target, 3);
                            if (!Targets.alliedWithCategory(ctx, DRYAD).isEmpty()) {
                                ctx.giveVitality(target, 3);
                            }
                        })),
                // Doomed. Harmony.
                card(DANA_MEADBH, ScoiataelKeywords.harmony(CardScript.builder().statuses(Status.DOOMED))),
                // No ability.
                card(TREANT_MANTIS_STRIKE, CardScript.builder()),
                // At the start of your turn, damage all enemy units that are alone on their row by 2 and transform
                // self into Saber-Tooth Tiger.
                card(SABER_TOOTH_TIGER_STEALTH, CardScript.builder()
                        .turnStart(ctx -> {
                            for (var row : Row.values()) {
                                var units = Board.row(ctx.state(), ctx.enemy(), row);
                                if (units.size() == 1) {
                                    ctx.damage(units.getFirst(), STEALTH_DAMAGE);
                                }
                            }
                            ctx.transform(ctx.self(), SABER_TOOTH_TIGER);
                        })),
                // Deploy: Spawn 2 Young Dryads on this row. Devotion: At the start of the round, while in hand or deck,
                // evolve.
                card(EITHNE_MOTHER, Abilities.evolveWithDevotion(EITHNE_WRATH_OF_BROKILON, CardScript.builder()
                        .deploy(ctx -> {
                            for (int i = 0; i < MOTHER_DRYADS; i++) {
                                ctx.spawn(YOUNG_DRYAD, ctx.side(), ctx.row().orElseThrow());
                            }
                        }))),
                // Immunity. Symbiosis 3. (She counts as 3 Symbioses: ScoiataelKeywords.symbioses.)
                card(EITHNE_WRATH_OF_BROKILON, ScoiataelKeywords.symbiosis(CardScript.builder()
                        .statuses(Status.IMMUNITY))),
                // Boost an allied unit by 7 and give it Veil.
                card(SHAPING_NATURE_VEIL, shapingNatureModes(CardScript.builder()
                        .deploy(ctx -> shapeNature(ctx, SHAPING_NATURE_VEIL)))),
                // Boost an allied unit by 9.
                card(SHAPING_NATURE_BOOST, shapingNatureModes(CardScript.builder()
                        .deploy(ctx -> shapeNature(ctx, SHAPING_NATURE_BOOST)))),
                // Boost an allied unit by 6 and give it Vitality (6).
                card(SHAPING_NATURE_VITALITY, shapingNatureModes(CardScript.builder()
                        .deploy(ctx -> shapeNature(ctx, SHAPING_NATURE_VITALITY)))),
                // While in your graveyard, remove a Counter whenever you play a special card. When the Counter reaches
                // 0, Summon self from your graveyard to your Ranged row. Counter: 2 (The state counts the Counters
                // removed; they are back when it is Summoned, for its next stay in the graveyard.)
                card(SAOV_AINMHIDH_UNITY, CardScript.builder()
                        .wheneverIn(Zone.GRAVEYARD, Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player != ctx.side()) {
                                return;
                            }
                            if (ctx.counter() + 1 < UNITY_COUNTER) {
                                ctx.addCounter(ctx.self(), 1);
                            } else {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.RANGED, -1);
                            }
                        })),
                // Doomed.
                card(LAKE_GUARDIAN_DAWN_ASPECT, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed. At the end of your turn, trigger Vitality for adjacent units. Order: Move self to the other
                // row. (Triggered, a unit's Vitality acts as at the end of its controller's turn: a boost by 1 and a
                // turn less.)
                card(FROG, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .turnEnd(ctx -> ctx.adjacent().stream().filter(unit -> ctx.state().vitality(unit) > 0)
                                .forEach(unit -> {
                                    ctx.giveVitality(unit, -1);
                                    ctx.boost(unit, 1);
                                }))
                        .order(OrderSpec.once(), ctx -> ctx.row().ifPresent(row -> ctx.move(ctx.self(), row.other())))),
                // Doomed. Create a bronze Scoia'tael unit with a primary category that you don't control.
                card(LOC_FEAINN_CONVERGENCE, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.create(CREATE_STEP))
                        .creation(CREATE_STEP, (ctx, catalog) -> {
                            var controlled = ScoiataelKeywords.primaryCategories(ctx.state(), ctx.allyUnits());
                            return catalog.creatable().stream()
                                    .filter(Sources.bronze().and(Sources.unit()).and(Sources.faction(Faction.SCOIATAEL)))
                                    .filter(def -> !def.categories().isEmpty()
                                            && !controlled.contains(def.categories().getFirst()))
                                    .toList();
                        }, EffectContext::createAndPlay)),
                // Doomed. Harmony. Deploy: Boost the lowest power allied unit of each unique non-Neutral primary
                // category your control by 2. Whenever you play a non-Neutral unit of a primary category you don't
                // control, boost it by 2. (Each distinct primary category of her allies.)
                card(DANA_MEADBH_CARETAKER, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> {
                            var state = ctx.state();
                            var byCategory = new LinkedHashMap<String, List<Integer>>();
                            ctx.otherAllyUnits().stream().filter(id -> state.def(id).faction() != Faction.NEUTRAL)
                                    .forEach(id -> ScoiataelKeywords.primaryCategory(state, id).ifPresent(category ->
                                            byCategory.computeIfAbsent(category, _ -> new ArrayList<>()).add(id)));
                            byCategory.values().forEach(units -> Board.lowestOne(state, units)
                                    .ifPresent(unit -> ctx.boost(unit, CARETAKER_BOOST)));
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (ScoiataelKeywords.newPrimaryCategory(ctx, player, unit)) {
                                ctx.boost(ctx.self(), 1);
                                ctx.boost(unit, CARETAKER_BOOST);
                            }
                        })),
                // Doomed. Order: Replay a non-Neutral Agent, Bandit, or Soldier that wasn't played this turn and give it
                // Doomed. (An allied unit; one Spawned this turn wasn't played.)
                card(CARGO, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .order(OrderSpec.once(), ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> ctx.allyUnits().stream().filter(id -> cargoTarget(ctx.state(), id))
                                .toList(), (ctx, unit) -> {
                            Abilities.replay(ctx, unit);
                            ctx.give(unit, Status.DOOMED);
                        })));
    }

    /// What Cargo replays: a non-Neutral Agent, Bandit or Soldier that was not played this turn.
    private static boolean cargoTarget(GameState state, int id) {
        boolean playedThisTurn = state.enteredTurn(id) == state.turn() && state.playedFrom(id).isPresent();
        return state.def(id).faction() != Faction.NEUTRAL && !playedThisTurn
                && CARGO_CATEGORIES.stream().anyMatch(category -> state.hasCategory(id, category));
    }

    /// Registers the questions of Shaping Nature's three modes on `script`: [#SHAPING_VEIL_STEP],
    /// [#SHAPING_BOOST_STEP] and [#SHAPING_VITALITY_STEP], each an allied unit.
    static CardScript.Builder shapingNatureModes(CardScript.Builder script) {
        return script
                .choice(SHAPING_VEIL_STEP, Targets::alliedUnit, (ctx, target) -> {
                    ctx.boost(target, SHAPING_VEIL_BOOST);
                    ctx.give(target, Status.VEIL);
                })
                .choice(SHAPING_BOOST_STEP, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, SHAPING_BOOST))
                .choice(SHAPING_VITALITY_STEP, Targets::alliedUnit, (ctx, target) -> {
                    ctx.boost(target, SHAPING_VITALITY_BOOST);
                    ctx.giveVitality(target, SHAPING_VITALITY);
                });
    }

    /// Runs Shaping Nature's `mode` (one of its three mode cards) from a script with [#shapingNatureModes].
    static void shapeNature(EffectContext ctx, int mode) {
        ctx.choose(switch (mode) {
            case SHAPING_NATURE_VEIL -> SHAPING_VEIL_STEP;
            case SHAPING_NATURE_BOOST -> SHAPING_BOOST_STEP;
            default -> SHAPING_VITALITY_STEP;
        });
    }
}
