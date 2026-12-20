package io.github.digitalsmile.tavern.rules.fixture;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.EffectResolver;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.ArrayList;
import java.util.List;

/// Drives an [Engine] and an [EffectResolver] built from the same scripts and catalog, and checks
/// the invariants ([InvariantChecker#requireValid]) after every action and every resolved effect
/// (the `Unchecked` variants of resolving skip the check).
public final class EngineHarness {

    private final Engine engine;
    private final EffectResolver resolver;

    public EngineHarness(CardScripts scripts, CardCatalog catalog) {
        engine = new Engine(scripts, catalog);
        resolver = new EffectResolver(scripts, catalog);
    }

    /// The harness over the synthetic scripted cards of [TestScripts].
    public static EngineHarness testScripts() {
        return new EngineHarness(TestScripts.SCRIPTS, TestScripts.CATALOG);
    }

    public Engine engine() {
        return engine;
    }

    public EffectResolver resolver() {
        return resolver;
    }

    /// Applies `action`, then checks the invariants.
    public List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// Plays hand card `id` of the player to act at the right end of `row`.
    public List<Event> play(GameState state, int id, Row row) {
        return apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
    }

    /// Resolves `effect` and everything it causes, reactions included, as player 0's turn; then
    /// checks the invariants.
    public List<Event> resolve(GameState state, Effect effect) {
        var events = resolveUnchecked(state, effect);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// [#resolve] without the invariant check, for a test that passes through states the invariants
    /// reject, such as the player to act with an empty hand.
    public List<Event> resolveUnchecked(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        var queue = new ArrayList<Effect>(List.of(effect));
        while (!queue.isEmpty()) {
            var produced = new ArrayList<Effect>();
            var happened = new ArrayList<Event>();
            resolver.resolve(state, queue.removeFirst(), 0, produced, happened);
            resolver.reactions(state, happened, produced);
            events.addAll(happened);
            queue.addAll(0, produced);
        }
        return events;
    }

    /// Resolves `effect` alone as player 0's turn, dropping the effects it produces and running no
    /// reactions; then checks the invariants.
    public List<Event> resolveAlone(GameState state, Effect effect) {
        var events = resolveAloneUnchecked(state, effect);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// [#resolveAlone] without the invariant check (see [#resolveUnchecked]).
    public List<Event> resolveAloneUnchecked(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        resolver.resolve(state, effect, 0, new ArrayList<>(), events);
        return events;
    }
}
