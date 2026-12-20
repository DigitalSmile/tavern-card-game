package io.github.digitalsmile.tavern.cards.script;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/// Plays scripted cards through the real engine with the standard registry and the card values
/// of the dump (`data.json`, located by `cards.data.DataFile`).
public final class Harness {

    public static final ScriptRegistry REGISTRY = ScriptRegistry.standard();
    public static final CardData DATA = CardData.standard();
    private static final EngineHarness HARNESS = new EngineHarness(REGISTRY, DATA.pool());
    public static final Engine ENGINE = HARNESS.engine();

    private Harness() {
    }

    /// Definition of a card as the dump has it.
    public static CardDef card(int cardId) {
        return DATA.pool().require(cardId);
    }

    /// Plays hand card `id` at the right end of `row`.
    public static List<Event> play(GameState state, int id, Row row) {
        return HARNESS.play(state, id, row);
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

    /// Applies `action`, then checks the invariants.
    public static List<Event> apply(GameState state, Action action) {
        return HARNESS.apply(state, action);
    }

    /// Answers every pending choice with its first option.
    public static void answerFirst(GameState state) {
        while (state.pendingChoice().isPresent()) {
            choose(state, options(state).getFirst());
        }
    }

    /// The dump's power of card `cardId`.
    public static int power(int cardId) {
        return card(cardId).power();
    }

    /// The powers of instances `ids`, in order.
    public static List<Integer> powers(GameState state, int... ids) {
        return Arrays.stream(ids).map(state::power).boxed().toList();
    }

    /// The instances on `side`'s `row`, left to right.
    public static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    /// The card ids of instances `ids`, in order.
    public static List<Integer> cardIds(GameState state, List<Integer> ids) {
        return ids.stream().map(id -> state.def(id).id()).toList();
    }

    /// Every instance of card `cardId`, in id order, wherever it is.
    public static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }
}
