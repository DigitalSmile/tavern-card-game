package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.List;

/// Plays scripted cards through the real engine with the standard registry and the card values
/// of the dump (`data.json`, located by `cards.data.DataFile`).
public final class Harness {

    public static final ScriptRegistry REGISTRY = ScriptRegistry.standard();
    public static final CardData DATA = CardData.standard();
    public static final Engine ENGINE = new Engine(REGISTRY, DATA.pool());

    private Harness() {
    }

    /// Definition of a card as the dump has it.
    public static CardDef card(int cardId) {
        return DATA.pool().require(cardId);
    }

    /// Plays hand card `id` at the right end of `row`.
    public static List<Event> play(GameState state, int id, Row row) {
        return apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
    }

    public static List<Event> special(GameState state, int id) {
        return apply(state, new PlaySpecial(id));
    }

    public static List<Event> order(GameState state, int id) {
        return apply(state, new UseOrder(id));
    }

    public static List<Event> leader(GameState state) {
        return apply(state, new UseLeader());
    }

    public static List<Event> choose(GameState state, int option) {
        return apply(state, new Choose(List.of(option)));
    }

    /// The options of the pending choice.
    public static List<Integer> options(GameState state) {
        return state.pendingChoice().orElseThrow().options();
    }

    public static boolean canUseOrder(GameState state, int id) {
        return ENGINE.legalActions(state).contains(new UseOrder(id));
    }

    public static List<Event> apply(GameState state, Action action) {
        var events = ENGINE.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }
}
