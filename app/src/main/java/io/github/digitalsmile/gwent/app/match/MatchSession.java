package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.IllegalActionException;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.replay.ReplayRecorder;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// One match on the board (ADR 0043): the engine, the live state, the AI opponent and the replay
/// of every action. The human sits at [#HUMAN], the AI at [#AI]. With a stand-in, an agent plays
/// the human's seat too (`--autoplay`).
///
/// Confined to one thread (the UI thread). The AI's search runs elsewhere on a copy: [#aiTurn()]
/// takes the copy here, the search answers with an action, and [#play] applies it here again.
public final class MatchSession {

    public static final int HUMAN = 0;
    public static final int AI = 1;

    private final Engine engine;
    private final GameState state;
    private final Agent[] agents;
    private final ReplayRecorder recorder;
    private final List<Event> events = new ArrayList<>();
    private long revision;

    public MatchSession(Engine engine, MatchSetup setup, Agent opponent) {
        this(engine, setup, opponent, Optional.empty());
    }

    /// @param standIn an agent playing the human's seat, if any
    public MatchSession(Engine engine, MatchSetup setup, Agent opponent, Optional<Agent> standIn) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.agents = new Agent[]{standIn.orElse(null), Objects.requireNonNull(opponent, "opponent")};
        this.recorder = new ReplayRecorder(setup);
        var match = engine.newMatch(setup);
        this.state = match.state();
        events.addAll(match.events());
    }

    /// A match of the starter decks with every scripted card, against `config`'s tier.
    public static MatchSession starter(CardData data, MatchConfig config) {
        var pool = data.pool();
        return of(data, StarterDecks.NORTHERN_REALMS.deck(pool), StarterDecks.NILFGAARD.deck(pool), config);
    }

    /// A match of `human`'s deck against `opponent`'s with every scripted card, against `config`'s
    /// tier (ADR 0076: the profile's selected deck).
    public static MatchSession of(CardData data, Deck human, Deck opponent, MatchConfig config) {
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var setup = new MatchSetup(RuleSet.STANDARD, config.matchSeed(), human, opponent);
        var standIn = config.autoplay() ? Optional.of(config.tier().create(engine, ~config.agentSeed())) : Optional.<Agent>empty();
        return new MatchSession(engine, setup, config.tier().create(engine, config.agentSeed()), standIn);
    }

    /// The card definitions of the match: the offers of a Create effect are card ids (ADR 0057).
    public CardCatalog catalog() {
        return engine.catalog();
    }

    /// The live state. Read it; never change it.
    public GameState state() {
        return state;
    }

    /// Legal actions of the player to act; empty once the match is over.
    public List<Action> legalActions() {
        return engine.legalActions(state);
    }

    public boolean isOver() {
        return state.isOver();
    }

    /// Whether the human is to act (and no stand-in plays for them).
    public boolean humanToAct() {
        return !state.isOver() && agents[state.activePlayer()] == null;
    }

    /// Whether an agent is to act: the AI, or the human's stand-in.
    public boolean aiToAct() {
        return !state.isOver() && agents[state.activePlayer()] != null;
    }

    /// Applies `action` of the player to act and returns its events.
    ///
    /// @throws IllegalActionException when it is not legal; nothing changes then
    public List<Event> play(Action action) {
        var produced = engine.apply(state, action);
        recorder.record(action);
        events.addAll(produced);
        revision++;
        return produced;
    }

    /// The AI's next move to work out: a copy of the state and the legal actions, taken now, and
    /// the search over them, which may run on another thread. The answer goes to [#play] if the
    /// session's [#revision()] is still the one the turn was taken at.
    public AiTurn aiTurn() {
        if (!aiToAct()) {
            throw new IllegalStateException("no agent is to act");
        }
        var snapshot = state.copy();
        var legal = engine.legalActions(state);
        var agent = agents[state.activePlayer()];
        return new AiTurn(revision, () -> agent.choose(snapshot, legal));
    }

    /// Goes up with every action: an answer computed for an older revision is stale.
    public long revision() {
        return revision;
    }

    /// Every event since the match started, in order.
    public List<Event> events() {
        return List.copyOf(events);
    }

    /// The replay so far: the setup and every action applied.
    public Replay replay() {
        return recorder.toReplay();
    }
}
