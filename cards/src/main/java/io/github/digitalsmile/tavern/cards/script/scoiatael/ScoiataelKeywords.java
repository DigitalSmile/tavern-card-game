package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScript.Availability;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCursedToadCards.CHAMELEON;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCursedToadCards.NAIAD_FLEDGLING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCursedToadCards.NAIAD_PONDKEEPER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.EITHNE_WRATH_OF_BROKILON;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;

/// The Scoia'tael keywords as script pieces: Symbiosis, Harmony, `Order (Barricade)` (the Barricade
/// condition itself is `Conditions.barricade`) and the Traps' Ambush and Spring (ADR 0111).
/// Definitions follow the client's keyword glossary (dump 14.4.0); a card's primary category is the
/// first of its definition (Chameleon's is the one it Infused itself with). A unit Infused with "Harmony" or
/// "Symbiosis" (Antherion, Naiad Pondkeeper) has the keyword like one that prints it.
public final class ScoiataelKeywords {

    /// The dump's keyword key of Symbiosis.
    public static final String SYMBIOSIS = "symbiosis";

    /// The dump's keyword key of Harmony.
    public static final String HARMONY = "harmony";

    /// The primary categories of the Scoia'tael units (the first category of every collectible Scoia'tael unit of
    /// the dump; `ScoiataelKeywordsTest` checks it), in a fixed order: Chameleon's counter holds an index into it.
    public static final List<String> PRIMARY_CATEGORIES = List.of("Beast", "Dragon", "Dryad", "Dwarf", "Elf", "Gnome",
            "Human", "Machine", "Relict", "Treant", "Witcher");

    /// `Order (Barricade)`: the Order is usable only while the unit has armor.
    public static final Availability BARRICADE_ORDER = (state, self) -> state.armor(self) > 0;

    /// The category of the Ambush artifacts.
    public static final String TRAP = "Trap";

    /// The continuation a Trap's Ambush runs as, once it flipped.
    public static final int AMBUSH_STEP = 1;

    /// The continuation a Trap's Spring runs as, once it flipped.
    public static final int SPRING_STEP = 2;

    private static final String NATURE = "Nature";
    /// The cards whose text names Symbiosis without having it (the dump tags them with the keyword alike).
    private static final Set<Integer> NAMES_SYMBIOSIS = Set.of(NAIAD_PONDKEEPER, NAIAD_FLEDGLING);
    /// "Symbiosis 3" (Eithné: Wrath of Brokilon): she counts as that many Symbioses.
    private static final int WRATH_SYMBIOSES = 3;

    private ScoiataelKeywords() {
    }

    /// `Symbiosis` on a unit: adds "whenever you play a Nature card, Spawn a Wandering Treant on a
    /// random allied row with power equal to the number of Symbioses you control" to `script`. A Nature card is
    /// a special, an artifact or a unit Infused with the Nature category (Aucwenn's Naiads).
    public static CardScript.Builder symbiosis(CardScript.Builder script) {
        return script.whenever(Reaction.SPECIAL_PLAYED, symbiosis()).whenever(Reaction.ARTIFACT_PLAYED, symbiosis())
                .whenever(Reaction.UNIT_PLAYED, symbiosis());
    }

    /// `Symbiosis` on a leader ability: the same reaction from the command zone.
    public static CardScript.Builder leaderSymbiosis(CardScript.Builder script) {
        return script.wheneverIn(Zone.COMMAND, Reaction.SPECIAL_PLAYED, symbiosis())
                .wheneverIn(Zone.COMMAND, Reaction.ARTIFACT_PLAYED, symbiosis())
                .wheneverIn(Zone.COMMAND, Reaction.UNIT_PLAYED, symbiosis());
    }

    /// The Symbiosis reaction: a Nature card (special, artifact or unit) played by the controller Spawns a
    /// Wandering Treant with power [#symbioses]. Each Symbiosis the controller has reacts on its own.
    public static ReactionAbility symbiosis() {
        return (ctx, player, card, _) -> {
            if (natureCardPlayed(ctx, player, card)) {
                ctx.spawnAt(WANDERING_TREANT, ctx.side(), Targets.randomRow(ctx), -1, symbioses(ctx));
            }
        };
    }

    /// "The number of Symbioses you control": the allied units with the keyword (Locked ones too)
    /// and the leader ability if it has it; a `Symbiosis 3` unit counts 3 times.
    public static int symbioses(EffectContext ctx) {
        int units = ctx.allyUnits().stream().mapToInt(id -> symbiosesOf(ctx.state(), id)).sum();
        return units + (hasSymbiosis(ctx.state(), ctx.leader()) ? 1 : 0);
    }

    /// `Harmony`: adds "boost self by 1 whenever you play a non-Neutral unit whose primary category is
    /// unique among your units" to `script`. The unit is counted after its play: it is the only one
    /// of its primary category on the controller's side (a Disloyal unit lands on the other side and
    /// does not count).
    public static CardScript.Builder harmony(CardScript.Builder script) {
        return harmony(1, script);
    }

    /// `Harmony n` (Percival Schuttenbach): [#harmony(CardScript.Builder)] boosting self by `amount`.
    public static CardScript.Builder harmony(int amount, CardScript.Builder script) {
        return script.whenever(Reaction.UNIT_PLAYED, harmonyReaction(amount));
    }

    /// The `Harmony n` reaction, for a card that reacts to plays in other ways too or from its hand and deck.
    public static ReactionAbility harmonyReaction(int amount) {
        return (ctx, player, unit, _) -> {
            if (newPrimaryCategory(ctx, player, unit)) {
                ctx.boost(ctx.self(), amount);
            }
        };
    }

    /// What triggers Harmony: the controller played `unit`, a non-Neutral unit of theirs that is now the only
    /// allied unit of its primary category ("a non-Neutral unit of a primary category you don't control").
    public static boolean newPrimaryCategory(EffectContext ctx, int player, int unit) {
        var state = ctx.state();
        return player == ctx.side() && state.zoneOf(unit).isRow() && state.sideOf(unit) == ctx.side()
                && state.def(unit).faction() != Faction.NEUTRAL && uniquePrimaryCategory(ctx, unit);
    }

    /// Whether the controller just played a Nature card: what triggers their Symbiosis.
    public static boolean natureCardPlayed(EffectContext ctx, int player, int card) {
        return player == ctx.side() && ctx.state().hasCategory(card, NATURE);
    }

    /// Whether a card has Harmony: printed, or Infused (Antherion).
    public static boolean hasHarmony(GameView state, int id) {
        return state.def(id).keywords().contains(HARMONY) || infusedWith(state, id, Infusions.HARMONY);
    }

    /// A Trap: `Ambush` (played face down), its Ambush effect as step [#AMBUSH_STEP] and `Spring` as an
    /// Order usable once while it lies face down, which flips it and runs `spring` as step
    /// [#SPRING_STEP]. The conditions that flip it (`ctx.flip(AMBUSH_STEP)`) are the card's own
    /// reactions or Timer.
    public static CardScript.Builder trap(Ability ambush, Ability spring) {
        return CardScript.builder()
                .ambush()
                .step(AMBUSH_STEP, ambush)
                .step(SPRING_STEP, spring)
                .order(OrderSpec.once(), Availability.SPRING, ctx -> ctx.flip(SPRING_STEP));
    }

    /// The units directly left and right of a board card, units and artifacts alike ("boost adjacent
    /// units" of an artifact), left first.
    public static List<Integer> adjacentUnits(GameView state, int id) {
        var zone = state.zoneOf(id);
        if (!zone.isRow()) {
            return List.of();
        }
        int side = state.sideOf(id);
        int index = state.indexOf(id);
        var units = new ArrayList<Integer>(2);
        for (int at : new int[]{index - 1, index + 1}) {
            if (at >= 0 && at < state.zoneSize(side, zone) && state.def(state.cardAt(side, zone, at)).type() == CardType.UNIT) {
                units.add(state.cardAt(side, zone, at));
            }
        }
        return units;
    }

    /// The primary category of a card: the first category of its definition; empty for a card
    /// without categories. Chameleon's is the category it Infused itself with ([#chameleonCategory]).
    public static Optional<String> primaryCategory(GameView state, int id) {
        var infused = chameleonCategory(state, id);
        if (infused.isPresent()) {
            return infused;
        }
        var categories = state.def(id).categories();
        return categories.isEmpty() ? Optional.empty() : Optional.of(categories.getFirst());
    }

    /// The primary category Chameleon Infused itself with: its counter holds the index into
    /// [#PRIMARY_CATEGORIES] plus one, and the category is its own while it is Infused with it (a Purify takes it).
    public static Optional<String> chameleonCategory(GameView state, int id) {
        int index = state.counter(id) - 1;
        if (state.def(id).id() != CHAMELEON || index < 0 || index >= PRIMARY_CATEGORIES.size()) {
            return Optional.empty();
        }
        var category = PRIMARY_CATEGORIES.get(index);
        return state.hasCategory(id, category) ? Optional.of(category) : Optional.empty();
    }

    /// The distinct primary categories of `ids`, in first-seen order ("10 different primary
    /// categories in your starting deck", "a primary category that is not on your side").
    public static Set<String> primaryCategories(GameView state, Collection<Integer> ids) {
        var categories = new LinkedHashSet<String>();
        for (int id : ids) {
            primaryCategory(state, id).ifPresent(categories::add);
        }
        return categories;
    }

    /// How many Symbioses a unit is: 0 without the keyword, 3 for `Symbiosis 3`, else 1.
    private static int symbiosesOf(GameView state, int id) {
        if (!hasSymbiosis(state, id)) {
            return 0;
        }
        return state.def(id).id() == EITHNE_WRATH_OF_BROKILON ? WRATH_SYMBIOSES : 1;
    }

    /// Whether a card has Symbiosis: printed (not only named in its text, as by the Naiads), or Infused (Naiad
    /// Pondkeeper).
    public static boolean hasSymbiosis(GameView state, int id) {
        return (state.def(id).keywords().contains(SYMBIOSIS) && !NAMES_SYMBIOSIS.contains(state.def(id).id()))
                || infusedWith(state, id, Infusions.SYMBIOSIS);
    }

    private static boolean infusedWith(GameView state, int id, int infusion) {
        return (state.infusions(id) & 1 << infusion) != 0;
    }

    /// Whether `unit` is the only allied unit of its primary category.
    private static boolean uniquePrimaryCategory(EffectContext ctx, int unit) {
        var primary = primaryCategory(ctx.state(), unit);
        return primary.isPresent() && ctx.allyUnits().stream()
                .filter(id -> primaryCategory(ctx.state(), id).equals(primary)).count() == 1;
    }
}
