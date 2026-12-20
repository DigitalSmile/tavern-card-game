package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/// "Plays a card of a category not yet on his board whenever one is available" (Chireadan, ADR 0116):
/// when he can play a hand card with a category (printed or infused) that none of his units on the
/// board has, his card is one such. A card without categories brings none.
public record NewCategoryFirst() implements SignatureRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        if (state.pendingChoice().isPresent()) {
            return legal;
        }
        var shown = new HashSet<String>();
        for (int unit : Plays.units(state, me, _ -> true)) {
            shown.addAll(categories(state, unit));
        }
        if (!Plays.plays(legal, id -> brings(state, id, shown))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> brings(state, id, shown));
    }

    /// Whether card `id` has a category none of `shown` is.
    private static boolean brings(GameState state, int id, Set<String> shown) {
        return categories(state, id).stream().anyMatch(category -> !shown.contains(category));
    }

    /// The categories of card `id`, printed and infused.
    private static List<String> categories(GameState state, int id) {
        var printed = state.def(id).categories();
        if (!state.infused(id)) {
            return printed;
        }
        var all = new ArrayList<>(printed);
        all.addAll(state.addedCategories(id));
        return all;
    }
}
