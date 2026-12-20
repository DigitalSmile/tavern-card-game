package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.host.match.Deliberation;
import io.github.digitalsmile.tavern.host.match.Intent;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.match.Verdict.Applied;
import io.github.digitalsmile.tavern.host.match.Verdict.Rejected;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.Occupant;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.IllegalActionException;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/// One match on the board (ADR 0043) behind the Match Host (ADR 0094): the human sits at the first
/// Seat and sees only that Seat's Views; the opponent, a tier or a Character, sits at the second.
/// A stand-in can play the human's Seat from the start (`--autoplay`) or take it over mid-match.
/// The screen continues to see the first Seat's View.
///
/// Confined to one thread (the UI thread). A Character's search runs elsewhere: [#aiTurn()] takes
/// the host's deliberation here, the search answers with an action, and [#answer] hands it back
/// here again. While the human is to act, a pondering Character thinks ahead on a virtual thread,
/// stopped before the human's action is submitted (ADR 0106).
public final class MatchSession {

    public static final int HUMAN = 0;
    public static final int AI = 1;

    private final MatchHost host;
    private final CardCatalog catalog;
    private final Deck deck;
    private final Supplier<Agent> standInAgent;
    private final boolean resumed;
    private final List<Event> events = new ArrayList<>();
    private boolean standIn;
    private View latest;
    private Optional<Prompt> prompt = Optional.empty();
    private Optional<Deliberation> deliberation = Optional.empty();
    private AtomicBoolean stopPondering = new AtomicBoolean(true);
    private Thread thinker;

    /// A match against `opponent` with View aliases drawn from a secure source.
    public MatchSession(Engine engine, MatchSetup setup, Agent opponent) {
        this(engine, setup, opponent, Optional.empty(), new SecureRandom().nextLong());
    }

    /// A match against `opponent`, `standIn` playing the human's Seat if present.
    public MatchSession(Engine engine, MatchSetup setup, Agent opponent, Optional<Agent> standIn) {
        this(engine, setup, opponent, standIn, new SecureRandom().nextLong());
    }

    /// @param standIn  an agent playing the human's Seat, if any
    /// @param viewSeed the seed of the View aliases
    public MatchSession(Engine engine, MatchSetup setup, Agent opponent, Optional<Agent> standIn, long viewSeed) {
        this(engine, setup, opponent, standIn, viewSeed, List.of());
    }

    /// @param resume the actions of a saved match to play first (ADR 0102); none for a new match
    public MatchSession(Engine engine, MatchSetup setup, Agent opponent, Optional<Agent> standIn, long viewSeed,
                        List<Action> resume) {
        this(engine, setup, opponent, standIn, viewSeed, resume,
                () -> Tier.LOOKAHEAD.create(engine, ~setup.seed()));
    }

    private MatchSession(Engine engine, MatchSetup setup, Agent opponent, Optional<Agent> standIn, long viewSeed,
                         List<Action> resume, Supplier<Agent> standInAgent) {
        Objects.requireNonNull(opponent, "opponent");
        this.catalog = engine.catalog();
        this.deck = setup.deck0();
        this.standInAgent = standInAgent;
        this.standIn = standIn.isPresent();
        this.resumed = !resume.isEmpty();
        Occupant human = standIn.<Occupant>map(CharacterOccupant::new).orElseGet(Local::new);
        host = MatchHost.builder(engine, setup)
                .seat(Seat.FIRST, human)
                .seat(Seat.SECOND, new CharacterOccupant(opponent))
                .watch(Viewer.FIRST, this::see)
                .viewSeed(viewSeed)
                .resume(resume)
                .start();
        settle();
    }

    /// Whether it went on from a saved match: its history was played before it was shown.
    public boolean resumed() {
        return resumed;
    }

    /// A match of the starter decks with every scripted card, against `config`'s opponent.
    public static MatchSession starter(CardData data, MatchConfig config) {
        var pool = data.pool();
        return of(data, StarterDecks.NORTHERN_REALMS.deck(pool), StarterDecks.NILFGAARD.deck(pool), config);
    }

    /// A match of `human`'s deck against `opponent`'s with every scripted card, against `config`'s
    /// opponent: a tier or a Character (ADR 0099).
    public static MatchSession of(CardData data, Deck human, Deck opponent, MatchConfig config) {
        return of(data, human, opponent, config, List.of());
    }

    /// Like [#of(CardData, Deck, Deck, MatchConfig)], playing `resume`, a saved match's actions, first
    /// (ADR 0102).
    public static MatchSession of(CardData data, Deck human, Deck opponent, MatchConfig config, List<Action> resume) {
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var setup = new MatchSetup(RuleSet.STANDARD, config.matchSeed(), human, opponent);
        var agents = config.opponent().agents();
        var standIns = config.opponent().standInAgents();
        Supplier<Agent> standInAgent = () -> standIns.create(engine, ~config.agentSeed());
        var standIn = config.autoplay() ? Optional.of(standInAgent.get()) : Optional.<Agent>empty();
        return new MatchSession(engine, setup, agents.create(engine, config.agentSeed()), standIn,
                new SecureRandom().nextLong(), resume, standInAgent);
    }

    /// The card definitions of the match: the offers of a Create effect are card ids (ADR 0057).
    public CardCatalog catalog() {
        return catalog;
    }

    /// The human's own deck list, which they know (the faces to make ahead).
    public Deck deck() {
        return deck;
    }

    /// The table as the human's Seat sees it now.
    public Snapshot snapshot() {
        return latest.snapshot();
    }

    /// The human's legal actions, in their aliases; empty unless they are to act.
    public List<Action> legalActions() {
        return prompt.map(Prompt::legalActions).orElse(List.of());
    }

    public boolean isOver() {
        return host.over();
    }

    /// Whether both Seats are controlled by agents.
    public boolean watching() {
        return standIn;
    }

    /// Whether the player can hand off their Seat for the rest of this session.
    public boolean canAutoplay() {
        return !standIn && !host.over();
    }

    /// Gives the player's Seat to an agent without applying a move. A pending opponent answer
    /// can still be applied to the same position.
    boolean enableAutoplay() {
        if (!canAutoplay()) {
            return false;
        }
        var agent = standInAgent.get();
        stopPondering();
        host.handOffToAi(Seat.FIRST, agent);
        standIn = true;
        prompt = Optional.empty();
        return true;
    }

    /// Whether the human is to act (and no stand-in plays for them).
    public boolean humanToAct() {
        return prompt.isPresent();
    }

    /// Whether a Character is to act: the AI, or the human's stand-in.
    public boolean aiToAct() {
        return !host.over() && (host.toAct() == Seat.SECOND || standIn);
    }

    /// Applies the human's `action` and returns its events as their Seat sees them.
    ///
    /// @throws IllegalActionException when the host rejects it; nothing changes then
    public List<Event> play(Action action) {
        if (prompt.isEmpty()) {
            throw new IllegalActionException(action, "the opponent is to act");
        }
        stopPondering();
        return switch (host.submit(new Intent(Seat.FIRST, action))) {
            case Applied _ -> settle();
            case Rejected(String reason) -> throw new IllegalActionException(action, reason);
        };
    }

    /// The human gives the match up (ADR 0095) and returns the step's events as their Seat sees them.
    ///
    /// @throws IllegalStateException once the match is over
    public List<Event> concede() {
        deliberation = Optional.empty();
        stopPondering();
        return switch (host.concede(Seat.FIRST)) {
            case Applied _ -> settle();
            case Rejected(String reason) -> throw new IllegalStateException(reason);
        };
    }

    /// The Character's next move to work out: the host's deliberation, taken now; its search may
    /// run on another thread. The answer goes to [#answer] with the same revision.
    public AiTurn aiTurn() {
        if (!aiToAct()) {
            throw new IllegalStateException("no Character is to act");
        }
        var taken = host.deliberation().orElseThrow();
        deliberation = Optional.of(taken);
        return new AiTurn(taken.sequence(), taken.search());
    }

    /// Applies a Character's answer to the turn taken at `revision`; nothing for a stale one.
    public List<Event> answer(long revision, Action action) {
        if (deliberation.isEmpty() || deliberation.get().sequence() != revision) {
            return List.of();
        }
        var taken = deliberation.get();
        deliberation = Optional.empty();
        return switch (host.decide(taken, action)) {
            case Applied _ -> settle();
            case Rejected(String reason) -> throw new IllegalActionException(action, reason);
        };
    }

    /// The sequence of the human's latest View: an answer worked out for an older one is stale.
    public long revision() {
        return latest.sequence();
    }

    /// Every event the human's Seat has seen since the match started, in order.
    public List<Event> events() {
        return List.copyOf(events);
    }

    /// The replay so far: the setup and every action applied.
    public Replay replay() {
        return host.replay();
    }

    /// The hash of the host's state, to compare the replay with (tests).
    public long hash() {
        return host.hash();
    }

    private void see(View view) {
        latest = view;
        events.addAll(view.events());
    }

    /// After a step: prompts the human if they are to act, and returns the step's events.
    private List<Event> settle() {
        prompt = Optional.empty();
        if (!standIn && !host.over() && host.toAct() == Seat.FIRST) {
            host.step();
        }
        if (prompt.isPresent()) {
            ponder();
        }
        return latest.events();
    }

    /// Whether the Character is thinking ahead while the human is to act (ADR 0106).
    public boolean pondering() {
        return thinker != null && thinker.isAlive();
    }

    /// Lets the Character think ahead on a virtual thread while the human is to act (ADR 0106).
    private void ponder() {
        stopPondering();
        host.pondering().ifPresent(thinking -> {
            var stop = new AtomicBoolean();
            stopPondering = stop;
            thinker = Thread.ofVirtual().name("ponder").start(() -> thinking.think().accept(stop::get));
        });
    }

    /// Stops the Character's pondering and waits for it: it steps no further than one iteration.
    void stopPondering() {
        stopPondering.set(true);
        if (thinker != null) {
            try {
                thinker.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            thinker = null;
        }
    }

    /// The human at the first Seat: keeps the host's prompt until they answer with a click.
    private final class Local implements PlayerOccupant {

        @Override
        public void see(View view) {
        }

        @Override
        public Optional<Action> act(Prompt asked) {
            prompt = Optional.of(asked);
            return Optional.empty();
        }
    }
}
