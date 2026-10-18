package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.AbilityEnd;
import io.github.digitalsmile.gwent.rules.effect.Effect.Continue;
import io.github.digitalsmile.gwent.rules.effect.Effect.Fire;
import io.github.digitalsmile.gwent.rules.effect.Effect.GraceReached;
import io.github.digitalsmile.gwent.rules.effect.Effect.PlayCreated;
import io.github.digitalsmile.gwent.rules.effect.Effect.React;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReactInZone;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardKept;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.event.Event.Chosen;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.Conceded;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.gwent.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.gwent.rules.event.Event.MatchEnded;
import io.github.digitalsmile.gwent.rules.event.Event.MulliganEnded;
import io.github.digitalsmile.gwent.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.gwent.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.gwent.rules.event.Event.OrderUsed;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RoundStarted;
import io.github.digitalsmile.gwent.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.StatusChanged;
import io.github.digitalsmile.gwent.rules.event.Event.TurnEnded;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// The rules: match start, legal actions and action application (plan section 4.1).
///
/// The engine is stateless; all match data lives in [GameState], which [#apply] mutates in
/// place. Rules resolve instantly — an action is fully resolved (including automatic follow-ups
/// such as auto-pass, round end and the next round's draws) before `apply` returns, and the
/// returned event list describes everything that happened. Copy the state first to explore
/// actions without committing (AI search).
///
/// ## Effects
/// Card abilities come from [CardScripts]. Playing a card, using an order or answering a choice
/// queues effects in the state's resolution queue; the engine resolves them depth-first until the
/// queue is empty or an effect asks for a choice ([EffectResolver] applies each one). A unit
/// without a script is a vanilla body; a special card without a script is not playable.
///
/// ## Turn
/// Orders and the leader ability first (any number), then one card or a pass. After the card the
/// turn ends by itself unless an order or the leader ability is still usable; then the player
/// ends it with [EndTurn]. The coin flip winner's stratagem starts on their melee row. A turn starts
/// with the cooldown ticks, the row effects of the player's rows and their "at the start of your
/// turn" abilities. A player whose hand is empty before they played a card passes automatically.
///
/// ## Game and round start
/// "At the start of the game" abilities resolve before the decks are shuffled, "at the start of the
/// round" abilities before the round's draws. Neither may ask for a choice.
public final class Engine {

    /// Safety net: more effects than this in one action means a script loops.
    static final int MAX_EFFECTS_PER_ACTION = 100_000;

    private final EffectResolver resolver;
    private final CardCatalog catalog;

    /// An engine without card scripts: every unit is vanilla, no special or artifact is playable.
    public Engine() {
        this(CardScripts.NONE, CardCatalog.of(List.of()));
    }

    /// @param scripts card scripts by card id
    /// @param catalog card definitions, needed for spawned cards
    public Engine(CardScripts scripts, CardCatalog catalog) {
        this.resolver = new EffectResolver(scripts, catalog);
        this.catalog = catalog;
    }

    /// The card definitions this engine knows: a client shows a Create effect's offers from it.
    public CardCatalog catalog() {
        return catalog;
    }

    /// Starts a match: shuffles both decks, flips the coin, deals the opening hands and opens
    /// the round 1 mulligan of the coin flip winner.
    public NewMatch newMatch(MatchSetup setup) {
        var state = GameState.create(setup.rules(), setup.seed(), setup.deck0(), setup.deck1());
        var events = new ArrayList<Event>();
        var gameStart = new ArrayList<Effect>();
        resolver.queueGameStart(state, gameStart);
        gameStart.forEach(state.queue()::add);
        resolveOutsideTurns(state, 0, events);
        state.shuffle(0, Zone.DECK);
        state.shuffle(1, Zone.DECK);
        var placement = new ArrayList<Effect>();
        resolver.queueStartPlacement(state, placement);
        placement.forEach(state.queue()::add);
        resolveOutsideTurns(state, 0, events);
        int first = state.rng().nextInt(GameState.PLAYERS);
        state.setFirstPlayer(first);
        events.add(new CoinFlipped(first));
        for (int p = 0; p < GameState.PLAYERS; p++) {
            resolver.enterBoard(state, state.leaderInstance(p));
        }
        grantStratagem(state, first, events);
        startRound(state, 1, first, events);
        return new NewMatch(state, events);
    }

    /// Legal actions of the active player in a deterministic order; empty once the match is over.
    public List<Action> legalActions(GameState state) {
        var actions = new ArrayList<Action>(32);
        int player = state.activePlayer();
        switch (state.phase()) {
            case MULLIGAN -> {
                if (state.mulligansLeft(player) > 0) {
                    for (int id : state.cards(player, Zone.HAND)) {
                        if (hasMulliganReplacement(state, player, id)) {
                            actions.add(new Mulligan(id));
                        }
                    }
                }
                actions.add(new EndMulligan());
            }
            case PLAYING -> {
                if (state.pendingChoice().isPresent()) {
                    for (int option : state.pendingChoice().get().options()) {
                        actions.add(new Choose(List.of(option)));
                    }
                    break;
                }
                for (int id : state.cards(player, Zone.HAND)) {
                    if (state.cardPlayed()) {
                        break;
                    }
                    switch (state.def(id).type()) {
                        case UNIT, ARTIFACT -> {
                            if (!isPlacedOnARow(state, id)) {
                                break;
                            }
                            int side = targetSide(state, player, id);
                            for (var row : Row.values()) {
                                int size = state.zoneSize(side, row.zone());
                                if (size < state.rules().rowLimit()) {
                                    for (int index = 0; index <= size; index++) {
                                        actions.add(new PlayCard(id, row, index));
                                    }
                                }
                            }
                        }
                        case SPECIAL -> {
                            if (isPlayable(state, id)) {
                                actions.add(new PlaySpecial(id));
                            }
                        }
                        case STRATAGEM, LEADER_ABILITY -> {
                        }
                    }
                }
                for (var row : Row.values()) {
                    var zone = row.zone();
                    for (int index = 0, size = state.zoneSize(player, zone); index < size; index++) {
                        int id = state.cardAt(player, zone, index);
                        if (orderRefusal(state, player, id) == OrderRefusal.NONE) {
                            actions.add(new UseOrder(id));
                        }
                    }
                }
                if (checkLeader(state, player).isEmpty()) {
                    actions.add(new UseLeader());
                }
                if (state.cardPlayed()) {
                    actions.add(new EndTurn());
                } else if (!passBlocked(state, player)) {
                    actions.add(new Pass());
                }
            }
            case SETUP, MATCH_OVER -> {
            }
        }
        return List.copyOf(actions);
    }

    /// Whether `action` is legal in `state`; same answer as `legalActions(state).contains(action)`.
    public boolean isLegal(GameState state, Action action) {
        return check(state, action).isEmpty();
    }

    /// Applies a legal action of the active player to `state` (in place) and returns the events.
    ///
    /// @throws IllegalActionException if the action is not legal; the state is unchanged then
    public List<Event> apply(GameState state, Action action) {
        check(state, action).ifPresent(reason -> {
            throw new IllegalActionException(action, reason);
        });
        var events = new ArrayList<Event>();
        int player = state.activePlayer();
        switch (action) {
            case Mulligan(int id) -> mulligan(state, player, id, events);
            case EndMulligan _ -> endMulligan(state, player, events);
            case PlayCard(int id, Row row, int index) -> play(state, player, id, row, index, events);
            case PlaySpecial(int id) -> playSpecial(state, player, id, events);
            case UseOrder(int id) -> useOrder(state, player, id, events);
            case Choose(List<Integer> selection) -> choose(state, selection.getFirst(), events);
            case EndTurn _ -> endTurn(state, player, events);
            case Pass _ -> pass(state, player, events);
            case UseLeader _ -> useLeader(state, player, events);
        }
        return List.copyOf(events);
    }

    /// `player` gives up the match (ADR 0095): it ends now and the other player wins, whoever is
    /// to act and whatever is pending. Not an [Action]: either player may concede at any time.
    ///
    /// @throws IllegalStateException once the match is over
    public List<Event> concede(GameState state, int player) {
        if (state.phase() == Phase.MATCH_OVER) {
            throw new IllegalStateException("the match is over");
        }
        if (player != 0 && player != 1) {
            throw new IllegalArgumentException("no player " + player);
        }
        var result = player == 0 ? Outcome.PLAYER_1_WINS : Outcome.PLAYER_0_WINS;
        state.setPendingChoice(null);
        state.setResult(result);
        state.setPhase(Phase.MATCH_OVER);
        return List.of(new Conceded(player), new MatchEnded(result, state.roundWins(0), state.roundWins(1)));
    }

    // ---------------------------------------------------------------- validation

    private Optional<String> check(GameState state, Action action) {
        if (state.phase() == Phase.MATCH_OVER) {
            return Optional.of("the match is over");
        }
        if (state.pendingChoice().isPresent() && !(action instanceof Choose)) {
            return Optional.of("a choice is pending; answer it with choose");
        }
        return switch (action) {
            case Mulligan(int id) -> checkMulligan(state, id);
            case EndMulligan _ -> requirePhase(state, Phase.MULLIGAN);
            case PlayCard(int id, Row row, int index) -> checkPlay(state, id, row, index);
            case PlaySpecial(int id) -> checkSpecial(state, id);
            case UseOrder(int id) -> requirePhase(state, Phase.PLAYING).or(() -> checkOrder(state, state.activePlayer(), id));
            case Choose(List<Integer> selection) -> checkChoose(state, selection);
            case EndTurn _ -> requirePhase(state, Phase.PLAYING)
                    .or(() -> state.cardPlayed() ? Optional.empty() : Optional.of("play a card or pass first"));
            case Pass _ -> requirePhase(state, Phase.PLAYING)
                    .or(() -> state.cardPlayed() ? Optional.of("a card was played this turn; end the turn instead")
                            : Optional.empty())
                    .or(() -> passBlocked(state, state.activePlayer())
                            ? Optional.of("an Order or the leader ability was used this turn; play a card")
                            : Optional.empty());
            case UseLeader _ -> requirePhase(state, Phase.PLAYING).or(() -> checkLeader(state, state.activePlayer()));
        };
    }

    private static Optional<String> requirePhase(GameState state, Phase phase) {
        return state.phase() == phase
                ? Optional.empty()
                : Optional.of("only allowed in phase " + phase + ", current phase is " + state.phase());
    }

    private Optional<String> checkMulligan(GameState state, int id) {
        var phase = requirePhase(state, Phase.MULLIGAN);
        if (phase.isPresent()) {
            return phase;
        }
        int player = state.activePlayer();
        var inHand = checkInHand(state, player, id);
        if (inHand.isPresent()) {
            return inHand;
        }
        if (state.mulligansLeft(player) <= 0) {
            return Optional.of("no mulligans left");
        }
        if (!hasMulliganReplacement(state, player, id)) {
            return Optional.of("the deck holds no card that may be drawn as a replacement");
        }
        return Optional.empty();
    }

    private Optional<String> checkPlay(GameState state, int id, Row row, int index) {
        var phase = requirePhase(state, Phase.PLAYING);
        if (phase.isPresent()) {
            return phase;
        }
        int player = state.activePlayer();
        var inHand = checkInHand(state, player, id);
        if (inHand.isPresent()) {
            return inHand;
        }
        if (!isPlacedOnARow(state, id)) {
            return Optional.of("only units and scripted artifacts are played onto a row; this "
                    + state.def(id).type() + " card is not");
        }
        if (state.cardPlayed()) {
            return Optional.of("a card was already played this turn");
        }
        int size = state.zoneSize(targetSide(state, player, id), row.zone());
        if (size >= state.rules().rowLimit()) {
            return Optional.of("row " + row + " is full");
        }
        if (index < 0 || index > size) {
            return Optional.of("position " + index + " is outside 0.." + size + " of row " + row);
        }
        return Optional.empty();
    }

    private Optional<String> checkSpecial(GameState state, int id) {
        var phase = requirePhase(state, Phase.PLAYING);
        if (phase.isPresent()) {
            return phase;
        }
        var inHand = checkInHand(state, state.activePlayer(), id);
        if (inHand.isPresent()) {
            return inHand;
        }
        if (state.def(id).type() != CardType.SPECIAL) {
            return Optional.of("card " + id + " is not a special card");
        }
        if (!isPlayable(state, id)) {
            return Optional.of("special card " + state.def(id).id() + " has no script yet");
        }
        if (state.cardPlayed()) {
            return Optional.of("a card was already played this turn");
        }
        return Optional.empty();
    }

    /// Why `player` cannot use the order of `id` now, or empty when they can.
    private Optional<String> checkOrder(GameState state, int player, int id) {
        var refusal = orderRefusal(state, player, id);
        return refusal == OrderRefusal.NONE ? Optional.empty() : Optional.of(refusal.message(state, player, id));
    }

    /// Why `player` cannot use the order of `id` now, [OrderRefusal#NONE] when they can; no message is
    /// written, for the loops over the board (ADR 0176).
    private OrderRefusal orderRefusal(GameState state, int player, int id) {
        if (id < 0 || id >= state.instanceCount()) {
            return OrderRefusal.NO_INSTANCE;
        }
        if (state.sideOf(id) != player || !state.zoneOf(id).isRow()) {
            return OrderRefusal.NOT_ON_BOARD;
        }
        var order = resolver.script(state, id).flatMap(s -> s.order());
        if (order.isEmpty()) {
            return OrderRefusal.NO_ORDER;
        }
        if (state.hasStatus(id, Status.LOCK)) {
            return OrderRefusal.LOCKED;
        }
        if (state.charges(id) == 0) {
            return OrderRefusal.NO_CHARGES;
        }
        if (state.cooldown(id) > 0) {
            return OrderRefusal.COOLDOWN;
        }
        if (state.enteredTurn(id) == state.turn() && !state.hasStatus(id, Status.ZEAL)) {
            return OrderRefusal.PLACED_THIS_TURN;
        }
        if (!order.get().available().test(state, id)) {
            return OrderRefusal.UNAVAILABLE;
        }
        return OrderRefusal.NONE;
    }

    /// Why `player` cannot use their leader ability now, or empty when they can. Leader orders
    /// need no Zeal and cannot be Locked.
    private Optional<String> checkLeader(GameState state, int player) {
        int leader = state.leaderInstance(player);
        var order = resolver.script(state, leader).flatMap(s -> s.order());
        if (order.isEmpty()) {
            return Optional.of("the leader ability " + state.def(leader).id() + " has no script");
        }
        if (state.charges(leader) == 0) {
            return Optional.of("the leader ability has no charges left");
        }
        if (state.cooldown(leader) > 0) {
            return Optional.of("the leader ability is on cooldown for " + state.cooldown(leader) + " more turn(s)");
        }
        if (!order.get().available().test(state, leader)) {
            return Optional.of("the leader ability is not available now");
        }
        return Optional.empty();
    }

    private static Optional<String> checkChoose(GameState state, List<Integer> selection) {
        var choice = state.pendingChoice();
        if (choice.isEmpty()) {
            return Optional.of("no choice is pending");
        }
        if (selection.size() != 1) {
            return Optional.of("choose exactly one option, got " + selection.size());
        }
        if (!choice.get().options().contains(selection.getFirst())) {
            return Optional.of(selection.getFirst() + " is not one of the options " + choice.get().options());
        }
        return Optional.empty();
    }

    private static Optional<String> checkInHand(GameState state, int player, int id) {
        if (id < 0 || id >= state.instanceCount()) {
            return Optional.of("no card instance " + id);
        }
        if (state.zoneOf(id) != Zone.HAND || state.sideOf(id) != player) {
            return Optional.of("card " + id + " is not in the hand of player " + player);
        }
        return Optional.empty();
    }

    /// Rule variant `NO_PASS_AFTER_ACTION` (ADR 0036): after an Order or the leader ability this turn
    /// the player must play a card, if one can be played.
    private boolean passBlocked(GameState state, int player) {
        return state.rules().has(RuleVariant.NO_PASS_AFTER_ACTION) && state.orderUsed()
                && hasPlayableCard(state, player);
    }

    /// Whether a card of `player`'s hand can be played now: a playable special, or a unit or artifact
    /// with a row of room on the side it goes to.
    private boolean hasPlayableCard(GameState state, int player) {
        for (int id : state.cards(player, Zone.HAND)) {
            if (isPlacedOnARow(state, id)) {
                int side = targetSide(state, player, id);
                for (var row : Row.values()) {
                    if (state.zoneSize(side, row.zone()) < state.rules().rowLimit()) {
                        return true;
                    }
                }
            } else if (state.def(id).type() == CardType.SPECIAL && isPlayable(state, id)) {
                return true;
            }
        }
        return false;
    }

    /// Units always (a unit without a script is a vanilla body); specials with a Deploy, artifacts with
    /// a script.
    private boolean isPlayable(GameState state, int id) {
        return switch (state.def(id).type()) {
            case UNIT -> true;
            case SPECIAL -> resolver.has(state, id, Trigger.DEPLOY);
            case ARTIFACT -> resolver.script(state, id).isPresent();
            case STRATAGEM, LEADER_ABILITY -> false;
        };
    }

    /// Units and scripted artifacts take a row slot when played.
    private boolean isPlacedOnARow(GameState state, int id) {
        var type = state.def(id).type();
        return type == CardType.UNIT || (type == CardType.ARTIFACT && isPlayable(state, id));
    }

    /// Whether mulliganing `id` would find a replacement: a deck card whose card id is neither
    /// blacklisted in this phase nor the mulliganed card's own id.
    private static boolean hasMulliganReplacement(GameState state, int player, int id) {
        return findReplacement(state, player, state.def(id).id()) >= 0;
    }

    /// Topmost deck card that may be drawn in this mulligan phase, or -1.
    private static int findReplacement(GameState state, int player, int excludedCardId) {
        for (int i = state.zoneSize(player, Zone.DECK) - 1; i >= 0; i--) {
            int candidate = state.cardAt(player, Zone.DECK, i);
            int cardId = state.def(candidate).id();
            if (cardId != excludedCardId && !state.isMulliganBlacklisted(player, cardId)) {
                return candidate;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- match and round flow

    /// The coin flip winner's stratagem (plan section 3, Tactical Advantage by default) moves from
    /// the command zone to the left end of their melee row, where its Order can be used from the
    /// first turn. The other player's stratagem stays unused in the command zone.
    private void grantStratagem(GameState state, int player, List<Event> events) {
        int id = state.stratagemInstance(player);
        state.moveCard(id, player, Zone.MELEE, 0);
        resolver.enterBoard(state, id);
        events.add(new CardMoved(id, player, Zone.COMMAND, player, Zone.MELEE, 0));
    }

    private void startRound(GameState state, int round, int starter, List<Event> events) {
        RuleSet rules = state.rules();
        state.setRound(round);
        state.setRoundStarter(starter);
        for (int p = 0; p < GameState.PLAYERS; p++) {
            state.setPassed(p, false);
            state.setMulliganDone(p, false);
            state.clearMulliganBlacklist(p);
        }
        state.clearRoundPlays();
        events.add(new RoundStarted(round, starter));
        var roundStart = new ArrayList<Effect>();
        resolver.queueRoundStart(state, starter, roundStart);
        roundStart.forEach(state.queue()::add);
        resolveOutsideTurns(state, starter, events);
        int draws = round == 1 ? rules.initialDraw() : rules.roundDraw();
        for (int p : new int[]{starter, opponent(starter)}) {
            int skippedByHandLimit = 0;
            for (int i = 0; i < draws; i++) {
                if (EffectResolver.draw(state, p, events).equals(Optional.of(DrawSkipped.Reason.HAND_FULL))) {
                    skippedByHandLimit++;
                }
            }
            state.setMulligansLeft(p, rules.mulligans(round, p == starter, skippedByHandLimit));
        }
        state.setPhase(Phase.MULLIGAN);
        beginMulligan(state, starter, events);
    }

    private void beginMulligan(GameState state, int player, List<Event> events) {
        state.setActivePlayer(player);
        events.add(new MulliganStarted(player, state.mulligansLeft(player)));
        if (!canStillMulligan(state, player)) {
            endMulligan(state, player, events);
        }
    }

    private static boolean canStillMulligan(GameState state, int player) {
        if (state.mulligansLeft(player) <= 0) {
            return false;
        }
        for (int id : state.cards(player, Zone.HAND)) {
            if (hasMulliganReplacement(state, player, id)) {
                return true;
            }
        }
        return false;
    }

    private void mulligan(GameState state, int player, int id, List<Event> events) {
        int cardId = state.def(id).id();
        int handIndex = state.indexOf(id);
        state.blacklistForMulligan(player, cardId);
        int replacement = findReplacement(state, player, cardId);
        state.moveCard(replacement, player, Zone.HAND, handIndex);
        int position = state.rng().nextInt(state.zoneSize(player, Zone.DECK) + 1);
        state.moveCard(id, player, Zone.DECK, position);
        state.setMulligansLeft(player, state.mulligansLeft(player) - 1);
        events.add(new MulliganSwapped(player, id, replacement, handIndex, state.mulligansLeft(player)));
        if (!canStillMulligan(state, player)) {
            endMulligan(state, player, events);
        }
    }

    private void endMulligan(GameState state, int player, List<Event> events) {
        state.setMulliganDone(player, true);
        state.setMulligansLeft(player, 0);
        events.add(new MulliganEnded(player));
        int other = opponent(player);
        if (!state.mulliganDone(other)) {
            beginMulligan(state, other, events);
        } else {
            state.setPhase(Phase.PLAYING);
            beginTurn(state, state.roundStarter(), events);
        }
    }

    /// Starts the turn of `player`, or of the opponent if `player` has passed; once both have passed
    /// the round ends. Starting a turn counts it, clears the card-played and order-used flags and the
    /// turn's damage and boost totals, and ticks the player's order cooldowns (`CooldownTicked`); then the turn-start effects resolve
    /// ([EffectResolver#queueTurnStart]) and a player with an empty hand is passed automatically.
    private void beginTurn(GameState state, int player, List<Event> events) {
        if (state.hasPassed(0) && state.hasPassed(1)) {
            endRound(state, events);
            return;
        }
        // rule variant PASSED_PLAYER_TURNS (ADR 0036): a passed player still gets an automatic turn
        int next = state.hasPassed(player) && !state.rules().has(RuleVariant.PASSED_PLAYER_TURNS)
                ? opponent(player) : player;
        state.setActivePlayer(next);
        state.setTurn(state.turn() + 1);
        state.setCardPlayed(false);
        state.setOrderUsed(false);
        state.clearTurnTotals();
        events.add(new TurnStarted(next));
        var ticked = new ArrayList<Event>();
        var ticking = Board.cards(state, next);
        ticking.add(state.leaderInstance(next));
        for (int id : ticking) {
            int cooldown = state.cooldown(id);
            if (cooldown > 0) {
                state.setCooldown(id, cooldown - 1);
                ticked.add(new CooldownTicked(id, cooldown, cooldown - 1));
            }
        }
        events.addAll(ticked);
        var start = new ArrayList<Effect>();
        var started = new ArrayList<Event>(List.of(new TurnStarted(next)));
        started.addAll(ticked);
        resolver.reactions(state, started, start);
        resolver.queueTurnStart(state, next, start);
        start.forEach(state.queue()::add);
        settle(state, next, events);
    }

    private int targetSide(GameState state, int player, int id) {
        return resolver.targetSide(state, player, id);
    }

    /// Reactions to the play come first, then the Deploy (docs/rules.md, to verify).
    private void play(GameState state, int player, int id, Row row, int index, List<Event> events) {
        state.setCardPlayed(true);
        state.noteHandPlay(player, id);
        var deploy = new ArrayList<Effect>();
        var played = new ArrayList<Event>();
        resolver.placePlayed(state, player, id, targetSide(state, player, id), row, index, deploy, played);
        queueReactions(state, played);
        deploy.forEach(state.queue()::add);
        events.addAll(played);
        settle(state, player, events);
    }

    /// Queues the "Whenever …" reactions to action-level events (a play, an order).
    private void queueReactions(GameState state, List<Event> happened) {
        var reactions = new ArrayList<Effect>();
        resolver.reactions(state, happened, reactions);
        reactions.forEach(state.queue()::add);
    }

    /// The special card goes to the graveyard (banished when its script makes it Doomed) before
    /// its effect resolves, so it is never on the board.
    private void playSpecial(GameState state, int player, int id, List<Event> events) {
        var to = resolver.doomed(state, id) ? Zone.BANISHED : Zone.GRAVEYARD;
        state.noteHandPlay(player, id);
        state.moveCard(id, state.owner(id), to);
        state.setCardPlayed(true);
        state.recordPlay(player, state.def(id).id());
        var played = new SpecialPlayed(player, id, state.def(id).id());
        events.add(played);
        queueReactions(state, List.of(played));
        queueTrigger(state, id, Trigger.DEPLOY, player, to);
        settle(state, player, events);
    }

    private void useOrder(GameState state, int player, int id, List<Event> events) {
        var spec = resolver.script(state, id).flatMap(s -> s.order()).orElseThrow().spec();
        if (state.charges(id) > 0) {
            state.setCharges(id, state.charges(id) - 1);
        }
        state.setCooldown(id, spec.cooldown());
        state.setOrderUsed(true);
        state.recordOrder(id);
        var used = new OrderUsed(player, id, state.charges(id));
        events.add(used);
        queueReactions(state, List.of(used));
        queueTrigger(state, id, Trigger.ORDER, player, state.zoneOf(id));
        queueInfusedOrder(state, id, player, state.zoneOf(id));
        settle(state, player, events);
    }

    private void useLeader(GameState state, int player, List<Event> events) {
        int leader = state.leaderInstance(player);
        var spec = resolver.script(state, leader).flatMap(s -> s.order()).orElseThrow().spec();
        if (state.charges(leader) > 0) {
            state.setCharges(leader, state.charges(leader) - 1);
        }
        state.setCooldown(leader, spec.cooldown());
        state.setOrderUsed(true);
        state.recordLeaderUse(player);
        var used = new OrderUsed(player, leader, state.charges(leader));
        events.add(used);
        queueReactions(state, List.of(used));
        queueTrigger(state, leader, Trigger.ORDER, player, Zone.COMMAND);
        queueInfusedOrder(state, leader, player, Zone.COMMAND);
        settle(state, player, events);
    }

    private void choose(GameState state, int selection, List<Event> events) {
        var choice = state.pendingChoice().orElseThrow();
        state.setPendingChoice(null);
        var produced = new ArrayList<Effect>();
        var answered = new ArrayList<Event>();
        if (choice.kind() == ChoiceKind.TARGET) {
            // a placement answer is told by the CardPlayed that follows, a Create by CardCreated; the
            // target is reacted to before the answer resolves ("targeted by Mahakam Ale", ADR 0034)
            var chosen = new Chosen(choice.player(), choice.source(), selection);
            events.add(chosen);
            resolver.reactions(state, List.of(chosen), produced);
        }
        resolver.answer(state, choice, selection, produced, answered);
        var reactions = new ArrayList<Effect>();
        resolver.reactions(state, answered, reactions);
        events.addAll(answered);
        enqueue(state, true, choice.source(), produced, reactions);
        settle(state, choice.turnPlayer(), events);
    }

    private void queueTrigger(GameState state, int id, Trigger trigger, int side, Zone zone) {
        if (resolver.has(state, id, trigger)) {
            state.queue().add(new Fire(id, trigger, side, zone));
        }
    }

    /// "After using …" abilities of the card's infusions follow its Order (ADR 0020).
    private void queueInfusedOrder(GameState state, int id, int side, Zone zone) {
        var infused = new ArrayList<Effect>();
        resolver.queueInfusedOrder(state, id, side, zone, infused);
        infused.forEach(state.queue()::add);
    }

    /// Resolves the queue; then, unless a choice is pending, hands the action back to the turn
    /// player. A turn whose end was resolving finishes now (`TurnEnded`, next turn). A player who
    /// has not played a card and has no cards left passes automatically. Otherwise the turn ends if
    /// a card was played and no order is usable any more.
    private void settle(GameState state, int turnPlayer, List<Event> events) {
        resolveQueue(state, turnPlayer, events);
        if (state.pendingChoice().isPresent()) {
            return;
        }
        state.setActivePlayer(turnPlayer);
        if (state.endingTurn()) {
            state.setEndingTurn(false);
            events.add(new TurnEnded(turnPlayer));
            beginTurn(state, opponent(turnPlayer), events);
        } else if (state.phase() == Phase.PLAYING && !state.cardPlayed() && !state.hasPassed(turnPlayer)
                && state.zoneSize(turnPlayer, Zone.HAND) == 0) {
            state.setPassed(turnPlayer, true);
            var passed = new Passed(turnPlayer, true);
            events.add(passed);
            queueReactions(state, List.of(passed));
            endTurn(state, turnPlayer, events);
        } else if (state.phase() == Phase.PLAYING && state.cardPlayed() && !hasUsableOrder(state, turnPlayer)) {
            endTurn(state, turnPlayer, events);
        } else if (state.phase() == Phase.PLAYING && state.hasPassed(turnPlayer)
                && state.rules().has(RuleVariant.PASSED_PLAYER_TURNS)) {
            endTurn(state, turnPlayer, events);
        }
    }

    /// Resolves queued effects depth-first ([#enqueue]) until the queue is empty or a choice is pending.
    private void resolveQueue(GameState state, int turnPlayer, List<Event> events) {
        int resolved = 0;
        while (!state.queue().isEmpty() && state.pendingChoice().isEmpty()) {
            if (++resolved > MAX_EFFECTS_PER_ACTION) {
                throw new IllegalStateException("more than " + MAX_EFFECTS_PER_ACTION + " effects in one action");
            }
            if (!(state.queue().poll() instanceof Effect effect)) {
                throw new IllegalStateException("the resolution queue holds an effect the engine does not know");
            }
            var produced = new ArrayList<Effect>();
            var happened = new ArrayList<Event>();
            resolver.resolve(state, effect, turnPlayer, produced, happened);
            var reactions = new ArrayList<Effect>();
            resolver.reactions(state, happened, reactions);
            events.addAll(happened);
            enqueue(state, opensAbility(effect), effect.source(), produced, reactions);
        }
    }

    /// Queues what an effect produced and the reactions to what it did. Normally the reactions follow
    /// the effect's own products. With rule variant `REACTIONS_AFTER_ABILITY` (ADR 0036) an effect
    /// that opens an ability closes it with an [AbilityEnd] marker, and the reactions wait behind the
    /// first marker in the queue: the end of the innermost ability still resolving.
    private static void enqueue(GameState state, boolean opensAbility, int source, List<Effect> produced,
                                List<Effect> reactions) {
        if (!state.rules().has(RuleVariant.REACTIONS_AFTER_ABILITY)) {
            produced.addAll(reactions);
            enqueue(state, produced);
            return;
        }
        if (opensAbility) {
            produced.add(new AbilityEnd(source));
        }
        enqueue(state, produced);
        if (!reactions.isEmpty() && !state.queue().insertAfter(e -> e instanceof AbilityEnd, reactions)) {
            state.queue().pushFront(reactions);
        }
    }

    /// The effects that run a card's ability: a trigger, a reaction, a Grace, a continuation.
    private static boolean opensAbility(Effect effect) {
        return switch (effect) {
            case Fire _, React _, ReactInZone _, GraceReached _, Continue _ -> true;
            default -> false;
        };
    }

    /// Queues what an effect produced: in front of the waiting effects (depth-first), except the cards
    /// an ability creates and plays, which wait behind everything already queued (patch 10.8: Spawned
    /// cards no longer jump to the top of the play stack; ADR 0035). A continuation queued after such a
    /// play waits with it, since `then` runs after everything queued before it.
    private static void enqueue(GameState state, List<Effect> produced) {
        boolean deferred = false;
        for (var effect : produced) {
            deferred |= effect instanceof PlayCreated;
        }
        if (!deferred) {
            state.queue().pushFront(produced);
            return;
        }
        var front = new ArrayList<Effect>(produced.size());
        boolean played = false;
        for (var effect : produced) {
            played |= effect instanceof PlayCreated;
            boolean waits = switch (effect) {
                case PlayCreated _ -> true;
                case Continue _ -> played;
                default -> false;
            };
            if (waits) {
                state.queue().add(effect);
            } else {
                front.add(effect);
            }
        }
        state.queue().pushFront(front);
    }

    /// Resolves game-start, start-placement, round-start and round-end abilities, which run outside any
    /// turn.
    ///
    /// @throws IllegalStateException if one of them asks for a choice (not supported)
    private void resolveOutsideTurns(GameState state, int player, List<Event> events) {
        resolveQueue(state, player, events);
        if (state.pendingChoice().isPresent()) {
            throw new IllegalStateException("an ability at the start of the game or the start or end of a round asked for a choice");
        }
    }

    /// A usable board order or leader ability keeps the turn open after the card.
    private boolean hasUsableOrder(GameState state, int player) {
        for (var row : Row.values()) {
            var zone = row.zone();
            for (int index = 0, size = state.zoneSize(player, zone); index < size; index++) {
                if (orderRefusal(state, player, state.cardAt(player, zone, index)) == OrderRefusal.NONE) {
                    return true;
                }
            }
        }
        return checkLeader(state, player).isEmpty();
    }

    /// Ends `player`'s turn: their Timers, then the `TURN_ENDED` reactions and their units' turn-end
    /// effects (Vitality/Bleeding, Patience, turn-end abilities) resolve, and may ask for choices
    /// ([EffectResolver#queueTurnEnd]); `settle` then starts the next turn.
    private void endTurn(GameState state, int player, List<Event> events) {
        state.setEndingTurn(true);
        var turnEnd = new ArrayList<Effect>();
        resolver.queueTurnEnd(state, player, turnEnd);
        turnEnd.forEach(state.queue()::add);
        settle(state, player, events);
    }

    /// Reactions to the pass ("once both players have passed") resolve before the turn-end effects.
    private void pass(GameState state, int player, List<Event> events) {
        state.setPassed(player, true);
        var passed = new Passed(player, false);
        events.add(passed);
        queueReactions(state, List.of(passed));
        endTurn(state, player, events);
    }

    private void endRound(GameState state, List<Event> events) {
        RuleSet rules = state.rules();
        int round = state.round();
        int score0 = state.score(0);
        int score1 = state.score(1);
        state.setRoundScore(round, 0, score0);
        state.setRoundScore(round, 1, score1);
        var outcome = Outcome.compare(score0, score1);
        if (outcome.isDraw()) {
            if (rules.tieGivesBothRoundWin()) {
                state.setRoundWins(0, state.roundWins(0) + 1);
                state.setRoundWins(1, state.roundWins(1) + 1);
            }
        } else {
            state.setRoundWins(outcome.winner(), state.roundWins(outcome.winner()) + 1);
        }
        events.add(new RoundEnded(round, score0, score1, outcome, state.roundWins(0), state.roundWins(1)));
        var roundEnd = new ArrayList<Effect>();
        resolver.queueRoundEnd(state, state.roundStarter(), roundEnd);
        roundEnd.forEach(state.queue()::add);
        resolveOutsideTurns(state, state.roundStarter(), events);
        clearBoard(state, events);
        EffectResolver.clearRowEffects(state, events);
        // a Lock given in the hand lasts until the end of the round (Prophet, ADR 0034)
        for (int id = 0; id < state.instanceCount(); id++) {
            state.setPendingStatuses(id, state.pendingStatuses(id) & ~Status.LOCK.bit());
        }

        int wins0 = state.roundWins(0);
        int wins1 = state.roundWins(1);
        if (wins0 >= rules.roundsToWin() || wins1 >= rules.roundsToWin() || round >= rules.maxRounds()) {
            var result = Outcome.compare(wins0, wins1);
            state.setResult(result);
            state.setPhase(Phase.MATCH_OVER);
            events.add(new MatchEnded(result, wins0, wins1));
            return;
        }
        // The round winner starts the next round. On a tie the player who did not start the tied
        // round starts (documented in docs/rules.md, to verify against the client).
        int nextStarter = outcome.isDraw() ? opponent(state.roundStarter()) : outcome.winner();
        startRound(state, round + 1, nextStarter, events);
    }

    /// Sends every board card to its owner's graveyard (banished when Doomed), side 0 first,
    /// melee before ranged, left to right; power, armor and board data are reset. Clearing the
    /// board is not a destruction: no Deathwish. A Resilient unit stays where it is instead: it
    /// loses Resilience and its power and armor go back to base, other board data stays.
    private void clearBoard(GameState state, List<Event> events) {
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                for (int id : state.cards(side, row.zone())) {
                    if (state.hasStatus(id, Status.RESILIENCE)) {
                        state.removeStatus(id, Status.RESILIENCE);
                        events.add(new CardKept(id, side, row.zone()));
                        events.add(new StatusChanged(id, Status.RESILIENCE, false));
                        EffectResolver.resetStats(state, id, events);
                        continue;
                    }
                    var to = resolver.doomed(state, id) ? Zone.BANISHED : Zone.GRAVEYARD;
                    resolver.leaveBoard(state, id, to, events);
                }
            }
        }
    }
}
