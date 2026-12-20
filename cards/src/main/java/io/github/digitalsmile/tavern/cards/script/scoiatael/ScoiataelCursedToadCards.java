package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.PRIMARY_CATEGORIES;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.harmony;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.harmonyReaction;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MELEE_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.RANGED_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.DANA_MEADBH_CARETAKER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.FROG;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.LAKE_GUARDIAN_DAWN_ASPECT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.LOC_FEAINN_CONVERGENCE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;

/// The Scoia'tael cards of the Cursed Toad set: Loc Feainn's Relicts and Lake Guardians, the Naiads and Aucwenn,
/// and their Harmony and Symbiosis helpers. Lake Guardian: Dawn Aspect, the Frog, Loc Feainn: Convergence and Dana
/// Méadbh: Caretaker are in [ScoiataelTokenCards]. Each entry quotes the card text it implements.
/// Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
public final class ScoiataelCursedToadCards {

    public static final int MYSTERIES_OF_LOC_FEAINN = 203071;
    public static final int LAKE_GUARDIAN_DUSK_ASPECT = 203072;
    public static final int ANTHERION = 203073;
    public static final int CHAMELEON = 203074;
    public static final int PRISM_PENDANT = 203114;
    public static final int GIANTSLAYER = 203115;
    public static final int AUCWENN = 203149;
    public static final int FROG_MATING_SEASON = 203150;
    public static final int NAIAD_PONDKEEPER = 203151;
    public static final int NAIAD_FLEDGLING = 203152;
    public static final int DANA_MEADBH_PROVIDER = 203195;
    public static final int QUARIXIS = 203196;

    private static final String NAIAD = "Naiad";
    private static final String NATURE = "Nature";
    private static final String DRYAD = "Dryad";
    private static final String RELICT = "Relict";
    private static final int GIANTSLAYER_ARMOR = 3;
    private static final int FROG_TARGETS = 2;
    private static final int FROG_VITALITY = 4;
    private static final int FLEDGLING_VITALITY = 2;
    /// The Scenario's chapter whose "whenever" lasts until the next progress.
    private static final int LASTING_CHAPTER = 1;
    /// A card's own target question (the second question of Naiad Pondkeeper's melee half).
    private static final int TARGET_STEP = 3;
    /// A "then" continuation.
    private static final int THEN_STEP = 4;

    private ScoiataelCursedToadCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specialsAndArtifacts(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specialsAndArtifacts() {
        return List.of(
                // Doomed. Scenario: Progress whenever you play a unit with Harmony. Prologue: Spawn Lake Guardian: Dawn
                // Aspect on this row and set its power to the number of non-Neutral units with unique primary
                // categories in your starting deck. Chapter 1: Whenever you play a non-Neutral unit, boost it by 1 for
                // each category it has. Chapter 2: Spawn and play Loc Feainn: Convergence. (The number is that of the
                // distinct primary categories of the deck's non-Neutral units. Chapter 1 lasts from its progress to the
                // next, whose unit it still boosts; printed and Infused categories count.)
                card(MYSTERIES_OF_LOC_FEAINN, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.row().ifPresent(row -> {
                            int categories = startingDeckCategories(ctx);
                            ctx.spawnAt(LAKE_GUARDIAN_DAWN_ASPECT, ctx.side(), row, -1, categories > 0 ? categories : -1);
                        }))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            int chapter = ctx.counter();
                            if (player != ctx.side() || chapter >= Scenarios.CHAPTERS) {
                                return;
                            }
                            if (chapter == LASTING_CHAPTER && state.zoneOf(unit).isRow()
                                    && state.def(unit).faction() != Faction.NEUTRAL) {
                                ctx.boost(unit, state.def(unit).categories().size() + state.addedCategories(unit).size());
                            }
                            if (ScoiataelKeywords.hasHarmony(state, unit)) {
                                ctx.addCounter(ctx.self(), 1);
                                if (chapter + 1 == Scenarios.CHAPTERS) {
                                    ctx.createAndPlay(LOC_FEAINN_CONVERGENCE);
                                    ctx.destroy(ctx.self());
                                }
                            }
                        })),
                // Whenever you target an allied unit with a special, give it Vitality equal to the special's provision
                // cost. Whenever you target an enemy unit with a special, give it Bleeding equal to the special's
                // provision cost. (A board unit picked by your special card's question.)
                card(PRISM_PENDANT, CardScript.builder()
                        .whenever(Reaction.TARGETED, (ctx, player, target, source) -> {
                            var state = ctx.state();
                            if (player != ctx.side() || !instance(state, source) || !instance(state, target)
                                    || state.def(source).type() != CardType.SPECIAL || !Targets.unit(state, target)
                                    || !state.zoneOf(target).isRow() || state.def(source).provision() == 0) {
                                return;
                            }
                            int cost = state.def(source).provision();
                            if (state.sideOf(target) == ctx.side()) {
                                ctx.giveVitality(target, cost);
                            } else {
                                ctx.giveBleeding(target, cost);
                            }
                        })),
                // Choose 2 allied units, then give them Vitality (4) and Spawn a Frog on each side of the chosen units.
                // (Left and right of each, the left one first.)
                card(FROG_MATING_SEASON, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(TARGET_STEP, FROG_TARGETS))
                        .choice(TARGET_STEP, EffectContext::allyUnits, (ctx, unit) -> {
                            var state = ctx.state();
                            ctx.giveVitality(unit, FROG_VITALITY);
                            Board.rowOf(state, unit).ifPresent(row -> ctx.spawnAt(FROG, state.sideOf(unit), row,
                                    state.indexOf(unit)));
                            ctx.then(THEN_STEP, unit);
                        })
                        .step(THEN_STEP, ctx -> {
                            var state = ctx.state();
                            int unit = ctx.memo();
                            Board.rowOf(state, unit).ifPresent(row -> ctx.spawnAt(FROG, state.sideOf(unit), row,
                                    state.indexOf(unit) + 1));
                        })));
    }

    private static List<ScriptedCard> bronzes() {
        ReactionAbility fledgling = (ctx, player, card, _) -> {
            if (ScoiataelKeywords.natureCardPlayed(ctx, player, card) && ScoiataelKeywords.symbioses(ctx) > 0) {
                unitToTheLeft(ctx).ifPresent(unit -> ctx.giveVitality(unit, FLEDGLING_VITALITY));
            }
        };
        return List.of(
                // Harmony. Order: Infuse an allied unit with "Harmony".
                card(ANTHERION, harmony(CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::alliedUnit, (ctx, unit) -> ctx.infuse(unit, Infusions.HARMONY)))),
                // Deploy: Infuse self with a random Scoia'tael primary category that you don't control. Order: Replay
                // self, then reduce own base power by 1. (The category becomes its primary category; its counter keeps
                // it, and the replay takes it along into the play: ScoiataelKeywords.chameleonCategory.)
                card(CHAMELEON, CardScript.builder()
                        .deploy(ctx -> {
                            var controlled = ScoiataelKeywords.primaryCategories(ctx.state(), ctx.allyUnits());
                            var options = IntStream.range(0, PRIMARY_CATEGORIES.size())
                                    .filter(i -> !controlled.contains(PRIMARY_CATEGORIES.get(i))).boxed().toList();
                            ctx.random(options).ifPresent(index -> {
                                ctx.addCounter(ctx.self(), index + 1 - ctx.counter());
                                ctx.infuseCategory(ctx.self(), PRIMARY_CATEGORIES.get(index));
                            });
                        })
                        .order(OrderSpec.once(), ctx -> {
                            var category = ScoiataelKeywords.chameleonCategory(ctx.state(), ctx.self());
                            ctx.returnToHand(ctx.self());
                            category.ifPresent(name -> ctx.infuseCategory(ctx.self(), name));
                            ctx.playFromHand(ctx.self());
                            ctx.increaseBasePower(ctx.self(), -1);
                        })),
                // Deploy: Choose an enemy unit. If its base power is higher than self's, gain 3 Armor. Barricade: At the
                // end of your turn, damage chosen unit by 1. Deathblow: Gain Resilience. (The counter keeps the chosen
                // unit's instance id + 1.)
                card(GIANTSLAYER, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.addCounter(ctx.self(), -ctx.counter());
                            ctx.choose(TARGET_STEP);
                        })
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> {
                            var state = ctx.state();
                            ctx.addCounter(ctx.self(), target + 1 - ctx.counter());
                            if (state.basePower(target) > state.basePower(ctx.self())) {
                                ctx.gainArmor(ctx.self(), GIANTSLAYER_ARMOR);
                            }
                        })
                        .turnEnd(ctx -> {
                            int chosen = ctx.counter() - 1;
                            if (Conditions.barricade(ctx) && chosen >= 0 && Board.isOnBoard(ctx.state(), chosen)) {
                                ctx.damage(chosen, 1);
                            }
                        })
                        .deathblow((ctx, _) -> ctx.give(ctx.self(), Status.RESILIENCE))),
                // Deploy (Melee): Damage an enemy unit by an allied Wandering Treant's power, then reset the Wandering
                // Treant. Deploy (Ranged): Infuse a non-Symbiosis allied unit with "Symbiosis". (The Treant is picked
                // first.)
                card(NAIAD_PONDKEEPER, CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, ctx -> ctx.allyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() == WANDERING_TREANT).toList(),
                                (ctx, treant) -> ctx.choose(TARGET_STEP, treant))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> {
                            int treant = ctx.memo();
                            if (Board.isOnBoard(ctx.state(), treant)) {
                                ctx.damage(target, ctx.state().power(treant));
                                ctx.reset(treant);
                            }
                        })
                        .choice(RANGED_STEP, ctx -> ctx.otherAllyUnits().stream()
                                        .filter(id -> !ScoiataelKeywords.hasSymbiosis(ctx.state(), id)).toList(),
                                (ctx, unit) -> ctx.infuse(unit, Infusions.SYMBIOSIS))),
                // Whenever your Symbiosis is triggered, give the unit to the left Vitality (2). Order: Remove all
                // Vitality from an allied unit, then boost self by the same amount. (Once for each Nature card you play
                // while you have a Symbiosis, however many you have.)
                card(NAIAD_FLEDGLING, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, fledgling)
                        .whenever(Reaction.ARTIFACT_PLAYED, fledgling)
                        .whenever(Reaction.UNIT_PLAYED, fledgling)
                        .order(OrderSpec.once(), ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> ctx.otherAllyUnits().stream()
                                .filter(id -> ctx.state().vitality(id) > 0).toList(), (ctx, unit) -> {
                            int vitality = ctx.state().vitality(unit);
                            ctx.giveVitality(unit, -vitality);
                            ctx.boost(ctx.self(), vitality);
                        })));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Harmony. This unit's Harmony is also triggered in hand and deck.
                card(LAKE_GUARDIAN_DUSK_ASPECT, harmony(CardScript.builder())
                        .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, harmonyReaction(1))
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, harmonyReaction(1))),
                // Symbiosis. Deploy: Infuse all your Naiads with the Nature category, wherever they are. Whenever you
                // Spawn a Wandering Treant, give it Vitality equal to the number of Dryads you control. (On the board,
                // in the hand and in the deck: a graveyard card can't be Infused. A Naiad with Nature played
                // triggers Symbiosis.)
                card(AUCWENN, ScoiataelKeywords.symbiosis(CardScript.builder()
                        .deploy(ctx -> Stream.of(ctx.allyUnits(), ctx.hand(), ctx.deck()).flatMap(List::stream)
                                .filter(id -> ctx.state().hasCategory(id, NAIAD))
                                .forEach(id -> ctx.infuseCategory(id, NATURE)))
                        .whenever(Reaction.UNIT_SPAWNED, (ctx, player, unit, _) -> {
                            int dryads = Targets.alliedWithCategory(ctx, DRYAD).size();
                            if (player == ctx.side() && ctx.state().def(unit).id() == WANDERING_TREANT && dryads > 0) {
                                ctx.giveVitality(unit, dryads);
                            }
                        }))),
                // Doomed. Harmony. At the end of your turn, boost all non-Neutral units in your hand with primary
                // categories that you don't control by 1. While in hand or deck, evolve after you win a round.
                card(DANA_MEADBH_PROVIDER, Abilities.evolveAfterWin(DANA_MEADBH_CARETAKER, harmony(CardScript.builder()
                        .statuses(Status.DOOMED)
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            var controlled = ScoiataelKeywords.primaryCategories(state, ctx.allyUnits());
                            Board.handUnits(state, ctx.side()).stream()
                                    .filter(id -> state.def(id).faction() != Faction.NEUTRAL)
                                    .filter(id -> ScoiataelKeywords.primaryCategory(state, id)
                                            .filter(category -> !controlled.contains(category)).isPresent())
                                    .forEach(id -> ctx.boost(id, 1));
                        })))),
                // Harmony. Whenever you play another Relict, Spawn and play Loc Feainn: Convergence.
                card(QUARIXIS, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, amount) -> {
                            harmonyReaction(1).react(ctx, player, unit, amount);
                            if (player == ctx.side() && ctx.state().hasCategory(unit, RELICT)) {
                                ctx.createAndPlay(LOC_FEAINN_CONVERGENCE);
                            }
                        })));
    }

    /// "The number of non-Neutral units with unique primary categories in your starting deck": the distinct primary
    /// categories of its non-Neutral units.
    private static int startingDeckCategories(EffectContext ctx) {
        var state = ctx.state();
        return ScoiataelKeywords.primaryCategories(state, ctx.startingDeck(ctx.side()).stream()
                .filter(id -> Targets.unit(state, id) && state.def(id).faction() != Faction.NEUTRAL).toList()).size();
    }

    /// The unit directly left of the card on its row; empty off the board or with an artifact there.
    private static Optional<Integer> unitToTheLeft(EffectContext ctx) {
        var state = ctx.state();
        var zone = state.zoneOf(ctx.self());
        int index = state.indexOf(ctx.self());
        if (!zone.isRow() || index == 0) {
            return Optional.empty();
        }
        int left = state.cardAt(state.sideOf(ctx.self()), zone, index - 1);
        return Targets.unit(state, left) ? Optional.of(left) : Optional.empty();
    }

    private static boolean instance(GameView state, int id) {
        return id >= 0 && id < state.instanceCount();
    }
}
