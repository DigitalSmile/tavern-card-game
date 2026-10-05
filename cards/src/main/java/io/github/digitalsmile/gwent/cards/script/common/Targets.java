package io.github.digitalsmile.gwent.cards.script.common;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.script.Choice;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

/// Target lists for `Choice`s, named after the card text ("an enemy unit", "a unit").
///
/// "A unit" means any unit on either side except the card itself.
public final class Targets {

    private Targets() {
    }

    /// "an enemy unit"
    public static List<Integer> enemyUnit(EffectContext ctx) {
        return ctx.enemyUnits();
    }

    /// "an allied unit" (not the card itself)
    public static List<Integer> alliedUnit(EffectContext ctx) {
        return ctx.otherAllyUnits();
    }

    /// "a unit"
    public static List<Integer> anyUnit(EffectContext ctx) {
        return ctx.otherUnits();
    }

    /// Units in the controller's deck, bottom to top ("a unit from your deck").
    public static List<Integer> deckUnits(EffectContext ctx) {
        return ctx.deck().stream().filter(id -> ctx.state().def(id).type() == CardType.UNIT).toList();
    }

    /// Allied units with `category` on the board, e.g. "each Knight you control".
    public static List<Integer> alliedWithCategory(EffectContext ctx, String category) {
        return ctx.allyUnits().stream().filter(id -> ctx.state().hasCategory(id, category)).toList();
    }

    /// Cards in the controller's hand matching `filter`, in hand order.
    public static List<Integer> hand(EffectContext ctx, BiPredicate<GameState, Integer> filter) {
        return ctx.hand().stream().filter(id -> filter.test(ctx.state(), id)).toList();
    }

    /// Cards in the controller's deck matching `filter`, bottom to top.
    public static List<Integer> deck(EffectContext ctx, BiPredicate<GameState, Integer> filter) {
        return ctx.deck().stream().filter(id -> filter.test(ctx.state(), id)).toList();
    }

    /// Cards in `side`'s graveyard matching `filter`, oldest first.
    public static List<Integer> graveyard(EffectContext ctx, int side, BiPredicate<GameState, Integer> filter) {
        return Arrays.stream(ctx.state().cards(side, Zone.GRAVEYARD)).boxed()
                .filter(id -> filter.test(ctx.state(), id)).toList();
    }

    /// Whether the card has `category` ("a Tactic", "a Soldier").
    public static BiPredicate<GameState, Integer> category(String category) {
        return (s, id) -> s.hasCategory(id, category);
    }

    /// Whether the card's text has `keyword` ("a Crew unit", "a unit with an Inspired ability").
    public static BiPredicate<GameState, Integer> keyword(String keyword) {
        return (s, id) -> s.def(id).keywords().contains(keyword);
    }

    /// The top `n` cards of `player`'s deck, top first ("look at the top 2 cards from your deck").
    public static List<Integer> topOfDeck(EffectContext ctx, int player, int n) {
        int size = ctx.state().zoneSize(player, Zone.DECK);
        var ids = new ArrayList<Integer>();
        for (int i = size - 1; i >= Math.max(0, size - n); i--) {
            ids.add(ctx.state().cardAt(player, Zone.DECK, i));
        }
        return ids;
    }

    /// The topmost card of `player`'s deck matching `filter` ("the top unit from your deck").
    public static Optional<Integer> topOfDeck(EffectContext ctx, int player, BiPredicate<GameState, Integer> filter) {
        for (int i = ctx.state().zoneSize(player, Zone.DECK) - 1; i >= 0; i--) {
            int id = ctx.state().cardAt(player, Zone.DECK, i);
            if (filter.test(ctx.state(), id)) {
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }

    /// The top `n` units of `player`'s deck, top first ("look at the top 3 units in your opponent's
    /// deck").
    public static List<Integer> topUnits(EffectContext ctx, int player, int n) {
        var units = new ArrayList<Integer>();
        for (int i = ctx.state().zoneSize(player, Zone.DECK) - 1; i >= 0 && units.size() < n; i--) {
            int id = ctx.state().cardAt(player, Zone.DECK, i);
            if (unit(ctx.state(), id)) {
                units.add(id);
            }
        }
        return units;
    }

    /// `cards` (off the board) without those whose card has a printed Immunity, with rule variant
    /// `IMMUNITY_IN_DECK` (patch 10.11: Spotter respects Immunity, ADR 0036); `cards` otherwise.
    public static List<Integer> respectingImmunity(EffectContext ctx, List<Integer> cards) {
        if (!ctx.state().rules().has(RuleVariant.IMMUNITY_IN_DECK)) {
            return cards;
        }
        return cards.stream().filter(id -> ctx.script(id)
                .map(script -> !Status.IMMUNITY.in(script.statuses())).orElse(true)).toList();
    }

    /// "a random row": melee or ranged, drawn with the match PRNG.
    public static Row randomRow(EffectContext ctx) {
        return Row.values()[ctx.random(Arrays.stream(Row.values()).map(Row::ordinal).toList()).orElseThrow()];
    }

    /// Whether the card is bronze.
    public static boolean bronze(GameState state, int id) {
        return state.def(id).color() == CardColor.BRONZE;
    }

    /// "A Bonded unit": a unit whose text has the Bonded keyword (cards that only mention it count
    /// too, as the dump tags them alike; ADR 0028).
    public static boolean bondedUnit(GameState state, int id) {
        return unit(state, id) && state.def(id).keywords().contains("bonded");
    }

    /// Whether the card is a unit.
    public static boolean unit(GameState state, int id) {
        return state.def(id).type() == CardType.UNIT;
    }

    /// "the highest-power enemy unit": on a tie [Board#pickTied]; empty without enemies.
    public static Optional<Integer> highestEnemy(EffectContext ctx) {
        return Board.highestOne(ctx.state(), ctx.enemyUnits());
    }

    /// `base` narrowed by `filter`, e.g. "an enemy unit with 9 or more power".
    public static Choice.Targets where(Choice.Targets base, BiPredicate<GameState, Integer> filter) {
        return ctx -> base.list(ctx).stream().filter(id -> filter.test(ctx.state(), id)).toList();
    }
}
