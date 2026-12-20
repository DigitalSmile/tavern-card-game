package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import io.github.digitalsmile.tavern.rules.hash.Hash64;
import io.github.digitalsmile.tavern.rules.hash.WordHash64;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.resolution.ResolutionQueue;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.script.MatchScripts;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Complete, mutable state of one match (plan section 4.1), and the [GameView] scripts read.
///
/// ## Layout
/// A facade over four package-private stores, each with its own copy and its parts of the hash:
/// - [InstanceColumns]: the card instances column-wise. Instance id `i` has its [CardDef], owner, power,
///   armor, location (side + zone) and board data (status mask, order charges and cooldown, the turn it
///   entered the board, timer, Vitality/Bleeding, marks of triggered one-shot abilities, the zone it was
///   played from, its face-down side, ADR 0111) at index `i` of parallel arrays. Board data is cleared
///   whenever a card leaves the board. The first instances are the starting decks' main cards
///   ([#fromStartingDeck]). A card also carries, wherever it goes: Doomed given off the board
///   ([#doomedOffBoard]), its [#counter] (Patience, Counters, a Scenario's chapter; reset only by a
///   Transform), infused abilities ([#infusions], a bit per infusion id) and added categories
///   ([#hasCategory], names interned per match), Order charges banked off the board ([#bankedCharges]),
///   statuses waiting off the board ([#pendingStatuses]) and the cards it remembers ([#remembered]).
///   Infusions and added categories are lost when the card leaves the board, is Purified or transforms.
/// - [Zones]: int lists of instance ids per side and zone; index 0 is the leftmost card of a row, the
///   first card of the hand, and the bottom card of the deck (the top card is the last element). Each
///   row of each side may carry one [RowEffect] with its remaining turns.
/// - [PlayerTable]: per player the leader and stratagem, passing, round wins and scores, mulligans, the
///   damage and boost the units on their side took this turn ([#damageThisTurn], [#boostThisTurn]), how
///   many cards their Create effects offer ([#createOffers], ADR 0031), the card ids they played this
///   match with the number they played this round ([#timesPlayed], [#playsThisRound], ADR 0032), whether
///   their last play from the hand took its rightmost card ([#rightmostPlay], ADR 0033) and the units they
///   gave Spying to ([#spiedBy], ADR 0034).
/// - [TurnState]: phase, round, turn, the turn's flags, who acts, the result, the cards whose Order was
///   used this turn ([#ordersThisTurn], ADR 0034) and each side's Patience growth ([#patienceGrowth],
///   ADR 0035).
///
/// The facade itself keeps the [RuleSet], the match PRNG, the resolution queue and the pending choice.
/// Players are the ints 0 and 1.
///
/// ## Copy and hash
/// [#copy()] is a deep copy of all mutable data (each store copies its arrays and lists; [CardDef]s,
/// queued effects and the pending choice are immutable and shared), cheap enough for AI search.
/// [#hash()] is a 64-bit FNV-1a over every field in a fixed order, stable across runs and JVMs and part
/// of the replay format: the PRNG, the turn's flow, the player table, the row effects, the result, the
/// instance columns, the turn's log, the category names, the zones' lists, the queue and the pending
/// choice. The [RuleSet] is part of the match setup and not hashed.
///
/// ## Mutators
/// The `set…`/[#moveCard] methods are low-level: they keep the data structures consistent but
/// apply no game rules. They are meant for the engine and for given/when/then tests;
/// everything else changes a state through `Engine.apply`.
public final class GameState implements GameView {

    /// Number of players.
    public static final int PLAYERS = 2;

    /// Cards a `Create` effect offers unless a card changed it for the player.
    public static final int DEFAULT_CREATE_OFFERS = 3;

    private final RuleSet rules;
    private Pcg32 rng;
    private final InstanceColumns instances;
    private final Zones zones;
    private final PlayerTable players;
    private final TurnState flow;
    private final ResolutionQueue queue;
    private PendingChoice pendingChoice;

    private GameState(RuleSet rules, Pcg32 rng, int capacity) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.rng = rng;
        instances = new InstanceColumns(capacity);
        zones = new Zones(capacity);
        players = new PlayerTable(rules.maxRounds());
        flow = new TurnState();
        queue = new ResolutionQueue();
    }

    private GameState(GameState other) {
        rules = other.rules;
        rng = other.rng.copy();
        instances = other.instances.copy();
        zones = other.zones.copy();
        players = other.players.copy();
        flow = other.flow.copy();
        queue = other.queue.copy();
        pendingChoice = other.pendingChoice;
    }

    /// Creates a match in [Phase#SETUP]: every main card of both decks becomes an instance in its
    /// owner's deck zone, in list order (unshuffled; the first card is the bottom of the deck).
    /// Player 0's cards get ids `0 ..< n0`, player 1's cards follow. Then each player's leader
    /// ability and stratagem become instances in their [Zone#COMMAND] zone (player 0's first), so
    /// that abilities have a source.
    ///
    /// @param rules  ruleset of the match
    /// @param seed   seed of the match PRNG
    /// @param deck0  deck of player 0
    /// @param deck1  deck of player 1
    public static GameState create(RuleSet rules, long seed, Deck deck0, Deck deck1) {
        int capacity = deck0.cards().size() + deck1.cards().size();
        var state = new GameState(rules, Pcg32.seeded(seed), capacity);
        var decks = new Deck[]{deck0, deck1};
        for (int p = 0; p < PLAYERS; p++) {
            state.players.leaders[p] = decks[p].leader();
            state.players.stratagems[p] = decks[p].stratagem();
            for (var def : decks[p].cards()) {
                state.addInstance(def, p, Zone.DECK);
            }
        }
        state.instances.startingCards = state.instances.count;
        for (int p = 0; p < PLAYERS; p++) {
            state.players.leaderInstance[p] = state.addInstance(decks[p].leader(), p, Zone.COMMAND);
            state.players.stratagemInstance[p] = state.addInstance(decks[p].stratagem(), p, Zone.COMMAND);
        }
        return state;
    }

    /// The other player.
    public static int opponent(int player) {
        return 1 - player;
    }

    /// Deep copy; see the class documentation.
    public GameState copy() {
        return new GameState(this);
    }

    // ---------------------------------------------------------------- match-level data

    @Override
    public RuleSet rules() {
        return rules;
    }

    /// The live match PRNG. Drawing from it changes the state (and its hash).
    public Pcg32 rng() {
        return rng;
    }

    @Override
    public Phase phase() {
        return flow.phase;
    }

    @Override
    public int round() {
        return flow.round;
    }

    @Override
    public int turn() {
        return flow.turn;
    }

    @Override
    public boolean orderUsed() {
        return flow.orderUsed;
    }

    @Override
    public boolean cardPlayed() {
        return flow.cardPlayed;
    }

    @Override
    public boolean endingTurn() {
        return flow.endingTurn;
    }

    @Override
    public int activePlayer() {
        return flow.activePlayer;
    }

    @Override
    public int firstPlayer() {
        return flow.firstPlayer;
    }

    @Override
    public int roundStarter() {
        return flow.roundStarter;
    }

    @Override
    public boolean hasPassed(int player) {
        return players.passed[player];
    }

    @Override
    public int roundWins(int player) {
        return players.roundWins[player];
    }

    @Override
    public int mulligansLeft(int player) {
        return players.mulligansLeft[player];
    }

    @Override
    public boolean mulliganDone(int player) {
        return players.mulliganDone[player];
    }

    @Override
    public boolean isMulliganBlacklisted(int player, int cardId) {
        return players.mulliganBlacklist[player].contains(cardId);
    }

    @Override
    public int roundScore(int round, int player) {
        return players.roundScores[(round - 1) * PLAYERS + player];
    }

    @Override
    public int damageThisTurn(int side) {
        return players.damageThisTurn[side];
    }

    @Override
    public int boostThisTurn(int side) {
        return players.boostThisTurn[side];
    }

    @Override
    public int createOffers(int player) {
        return players.createOffers[player];
    }

    @Override
    public int timesPlayed(int player, int cardId) {
        return players.timesPlayed(player, cardId);
    }

    @Override
    public int[] plays(int player) {
        return players.plays[player].toArray();
    }

    @Override
    public int playsThisRound(int player) {
        return players.playsThisRound[player];
    }

    @Override
    public int rightmostPlay(int player) {
        return players.rightmostPlay[player];
    }

    @Override
    public int[] spiedBy(int player) {
        return players.spiedBy[player].toArray();
    }

    @Override
    public int[] ordersThisTurn() {
        return flow.ordersThisTurn.toArray();
    }

    @Override
    public boolean orderUsedThisTurn(int id) {
        return flow.ordersThisTurn.contains(id);
    }

    @Override
    public int patienceGrowth(int side) {
        return flow.patienceGrowth[side];
    }

    @Override
    public Optional<Outcome> result() {
        return Optional.ofNullable(flow.result);
    }

    @Override
    public boolean isOver() {
        return flow.phase == Phase.MATCH_OVER;
    }

    @Override
    public CardDef leader(int player) {
        return players.leaders[player];
    }

    @Override
    public CardDef stratagem(int player) {
        return players.stratagems[player];
    }

    @Override
    public int leaderInstance(int player) {
        return players.leaderInstance[player];
    }

    @Override
    public int leaderUses(int player) {
        return players.leaderUses[player];
    }

    @Override
    public boolean leaderUsedThisTurn(int player) {
        return players.leaderUses[player] > 0 && players.leaderUsedTurn[player] == flow.turn;
    }

    @Override
    public int stratagemInstance(int player) {
        return players.stratagemInstance[player];
    }

    /// The effects waiting to resolve, for the engine.
    public ResolutionQueue queue() {
        return queue;
    }

    @Override
    public Optional<PendingChoice> pendingChoice() {
        return Optional.ofNullable(pendingChoice);
    }

    // ---------------------------------------------------------------- instances and zones

    @Override
    public int instanceCount() {
        return instances.count;
    }

    @Override
    public CardDef def(int id) {
        return at(id).defs[id];
    }

    @Override
    public int owner(int id) {
        return at(id).owner[id];
    }

    @Override
    public int power(int id) {
        return at(id).power[id];
    }

    @Override
    public int basePower(int id) {
        return at(id).basePower[id];
    }

    @Override
    public int armor(int id) {
        return at(id).armor[id];
    }

    @Override
    public int sideOf(int id) {
        return at(id).side[id];
    }

    @Override
    public Zone zoneOf(int id) {
        return instances.zoneOf(id);
    }

    @Override
    public int indexOf(int id) {
        return zones.list(sideOf(id), instances.zone[id]).indexOf(id);
    }

    @Override
    public int statuses(int id) {
        return at(id).statuses[id];
    }

    @Override
    public boolean hasStatus(int id, Status status) {
        return status.in(statuses(id));
    }

    @Override
    public int charges(int id) {
        return at(id).charges[id];
    }

    @Override
    public int cooldown(int id) {
        return at(id).cooldown[id];
    }

    @Override
    public int enteredTurn(int id) {
        return at(id).enteredTurn[id];
    }

    @Override
    public int timer(int id) {
        return at(id).timer[id];
    }

    @Override
    public int vitality(int id) {
        return at(id).vitality[id];
    }

    @Override
    public Optional<Zone> playedFrom(int id) {
        return instances.playedFrom(id);
    }

    @Override
    public int marks(int id) {
        return at(id).marks[id];
    }

    @Override
    public boolean faceDown(int id) {
        return at(id).faceDown[id];
    }

    @Override
    public boolean doomedOffBoard(int id) {
        return at(id).doomedOffBoard[id];
    }

    @Override
    public int counter(int id) {
        return at(id).counter[id];
    }

    @Override
    public int infusions(int id) {
        return at(id).infusions[id];
    }

    @Override
    public boolean infused(int id) {
        var columns = at(id);
        return columns.infusions[id] != 0 || columns.addedCategories[id] != 0;
    }

    @Override
    public boolean hasCategory(int id, String category) {
        return instances.hasCategory(id, category);
    }

    @Override
    public List<String> addedCategories(int id) {
        return instances.addedCategories(id);
    }

    @Override
    public int bankedCharges(int id) {
        return at(id).bankedCharges[id];
    }

    @Override
    public int pendingStatuses(int id) {
        return at(id).pendingStatuses[id];
    }

    @Override
    public List<Integer> remembered(int id) {
        return instances.remembered(id);
    }

    @Override
    public boolean hasBoardData(int id) {
        return instances.hasBoardData(id);
    }

    @Override
    public Optional<RowEffect> rowEffect(int side, Row row) {
        return zones.rowEffect(side, row);
    }

    @Override
    public int rowEffectTurns(int side, Row row) {
        return zones.rowEffectTurns(side, row);
    }

    @Override
    public boolean fromStartingDeck(int id) {
        return id < at(id).startingCards;
    }

    @Override
    public CardInstance card(int id) {
        var columns = at(id);
        return new CardInstance(id, columns.defs[id], columns.owner[id], columns.power[id], columns.armor[id]);
    }

    @Override
    public int zoneSize(int side, Zone zone) {
        return zones.list(side, zone).size();
    }

    @Override
    public int cardAt(int side, Zone zone, int index) {
        return zones.list(side, zone).get(index);
    }

    @Override
    public int[] cards(int side, Zone zone) {
        return zones.list(side, zone).toArray();
    }

    @Override
    public int rowScore(int side, Row row) {
        var list = zones.list(side, row.zone());
        int sum = 0;
        for (int i = 0; i < list.size(); i++) {
            int id = list.get(i);
            if (instances.defs[id].type() == CardType.UNIT) {
                sum += instances.power[id];
            }
        }
        return sum;
    }

    @Override
    public int score(int side) {
        int sum = 0;
        for (var row : Row.values()) {
            sum += rowScore(side, row);
        }
        return sum;
    }

    // ---------------------------------------------------------------- low-level mutators

    /// Adds a new instance at the end of a zone and returns its id (base power and armor from
    /// the definition). Used for deck creation and for spawned cards.
    public int addInstance(CardDef def, int owner, Zone zone) {
        Objects.requireNonNull(def, "def");
        checkPlayer(owner);
        int id = instances.add(def, owner, zone);
        zones.list(owner, zone).add(id);
        return id;
    }

    /// Moves an instance to `index` of a zone on `toSide`. The instance is detached first, so for
    /// a move within one zone `index` refers to the zone without it; `index` may equal that size
    /// (append). No rule checks (row limits etc.) are applied.
    public void moveCard(int id, int toSide, Zone to, int index) {
        instances.checkId(id);
        checkPlayer(toSide);
        var target = zones.list(toSide, to);
        var from = zones.list(instances.side[id], instances.zone[id]);
        int fromIndex = from.indexOf(id);
        int limit = target.size() - (target == from ? 1 : 0);
        if (index < 0 || index > limit) {
            throw new IndexOutOfBoundsException("index " + index + " out of [0, " + limit + "] of " + to);
        }
        from.removeAt(fromIndex);
        target.insert(index, id);
        instances.side[id] = (byte) toSide;
        instances.zone[id] = (byte) to.ordinal();
    }

    /// Moves an instance to the end of a zone (for a deck: on top).
    public void moveCard(int id, int toSide, Zone to) {
        instances.checkId(id);
        checkPlayer(toSide);
        boolean sameZone = instances.side[id] == toSide && instances.zone[id] == to.ordinal();
        moveCard(id, toSide, to, zoneSize(toSide, to) - (sameZone ? 1 : 0));
    }

    /// Exchanges the places (side, zone and index) of two instances.
    public void swapCards(int a, int b) {
        instances.checkId(a);
        instances.checkId(b);
        byte[] side = instances.side;
        byte[] zone = instances.zone;
        var listA = zones.list(side[a], zone[a]);
        var listB = zones.list(side[b], zone[b]);
        int indexA = listA.indexOf(a);
        int indexB = listB.indexOf(b);
        listA.set(indexA, b);
        listB.set(indexB, a);
        byte sideA = side[a];
        byte zoneA = zone[a];
        side[a] = side[b];
        zone[a] = zone[b];
        side[b] = sideA;
        zone[b] = zoneA;
    }

    /// Shuffles one zone with the match PRNG.
    public void shuffle(int side, Zone zone) {
        var list = zones.list(side, zone);
        rng.shuffle(list.raw(), 0, list.size());
    }

    public void setPower(int id, int value) {
        at(id).power[id] = value;
    }

    public void setBasePower(int id, int value) {
        at(id).basePower[id] = value;
    }

    /// Hands the card to `player`: it now goes to their hand, deck and graveyard (a card moved into
    /// the other player's deck).
    public void setOwner(int id, int player) {
        instances.checkId(id);
        checkPlayer(player);
        instances.owner[id] = player;
    }

    public void setArmor(int id, int value) {
        at(id).armor[id] = value;
    }

    public void setStatuses(int id, int mask) {
        at(id).statuses[id] = mask;
    }

    public void addStatus(int id, Status status) {
        setStatuses(id, statuses(id) | status.bit());
    }

    public void removeStatus(int id, Status status) {
        setStatuses(id, statuses(id) & ~status.bit());
    }

    public void setCharges(int id, int value) {
        at(id).charges[id] = value;
    }

    public void setCooldown(int id, int value) {
        at(id).cooldown[id] = value;
    }

    public void setEnteredTurn(int id, int value) {
        at(id).enteredTurn[id] = value;
    }

    public void setTimer(int id, int value) {
        at(id).timer[id] = value;
    }

    public void setVitality(int id, int value) {
        at(id).vitality[id] = value;
    }

    public void setMarks(int id, int mask) {
        at(id).marks[id] = mask;
    }

    /// Notes that board unit `id` was played from `from` ([#playedFrom]).
    public void setPlayedFrom(int id, Zone from) {
        at(id).playedFrom[id] = (byte) (from.ordinal() + 1);
    }

    public void setFaceDown(int id, boolean value) {
        at(id).faceDown[id] = value;
    }

    public void setDoomedOffBoard(int id, boolean value) {
        at(id).doomedOffBoard[id] = value;
    }

    public void setInfusions(int id, int mask) {
        at(id).infusions[id] = mask;
    }

    /// Adds `category` to the card (Infused).
    ///
    /// @throws IllegalStateException if a match adds more than 32 different category names
    public void addCategory(int id, String category) {
        instances.addCategory(id, category);
    }

    /// Removes the Infused status: infused abilities and added categories.
    public void clearInfusion(int id) {
        var columns = at(id);
        columns.infusions[id] = 0;
        columns.addedCategories[id] = 0;
    }

    public void setCounter(int id, int value) {
        var columns = at(id);
        if (value < 0) {
            throw new IllegalArgumentException("negative counter " + value);
        }
        columns.counter[id] = value;
    }

    /// Puts `effect` on `row` of `side` for `turns` turns, replacing any other; an empty `effect`
    /// (or `turns` ≤ 0) clears the row.
    public void setRowEffect(int side, Row row, Optional<RowEffect> effect, int turns) {
        checkPlayer(side);
        zones.setRowEffect(side, row, effect, turns);
    }

    /// Clears statuses, order charges, cooldown, entered turn, timer, Vitality/Bleeding, marks, the
    /// zone it was played from and its face-down side: what a card loses when it leaves the board.
    public void clearBoardData(int id) {
        instances.clearBoardData(id);
    }

    /// Replaces the match PRNG with an independent copy of `rng`. For AI sampling only: a search
    /// copy must not foresee the real match's random outcomes (plan section 7).
    public void setRng(Pcg32 rng) {
        this.rng = Objects.requireNonNull(rng, "rng").copy();
    }

    public void setTurn(int turn) {
        flow.turn = turn;
    }

    public void setOrderUsed(boolean value) {
        flow.orderUsed = value;
    }

    /// Counts a use of `player`'s leader ability in the current turn.
    public void recordLeaderUse(int player) {
        checkPlayer(player);
        players.leaderUses[player]++;
        players.leaderUsedTurn[player] = flow.turn;
    }

    /// Replaces the definition of an instance (Transform) and its base power with the new definition's;
    /// power, armor and board data are left to the caller.
    public void setDef(int id, CardDef def) {
        instances.setDef(id, def);
    }

    /// What the engine kept with [#setDefinitionsMemo], or `null` when an instance was added or a
    /// definition replaced since (ADR 0176).
    public MatchScripts definitionsMemo() {
        return instances.definitionsMemo;
    }

    /// Keeps `memo`, worked out from the instances' definitions alone, until one of them changes. A copy
    /// of this state shares it, and it never changes.
    public void setDefinitionsMemo(MatchScripts memo) {
        instances.definitionsMemo = memo;
    }

    public void setCardPlayed(boolean value) {
        flow.cardPlayed = value;
    }

    public void setEndingTurn(boolean value) {
        flow.endingTurn = value;
    }

    public void setPhase(Phase phase) {
        flow.phase = Objects.requireNonNull(phase, "phase");
    }

    public void setRound(int round) {
        flow.round = round;
    }

    public void setActivePlayer(int player) {
        checkPlayer(player);
        flow.activePlayer = player;
    }

    public void setFirstPlayer(int player) {
        checkPlayer(player);
        flow.firstPlayer = player;
    }

    public void setRoundStarter(int player) {
        checkPlayer(player);
        flow.roundStarter = player;
    }

    public void setPassed(int player, boolean value) {
        players.passed[player] = value;
    }

    public void setRoundWins(int player, int wins) {
        players.roundWins[player] = wins;
    }

    public void setMulligansLeft(int player, int count) {
        players.mulligansLeft[player] = count;
    }

    public void setMulliganDone(int player, boolean value) {
        players.mulliganDone[player] = value;
    }

    /// Records that `cardId` was mulliganed by `player` in the current mulligan phase.
    public void blacklistForMulligan(int player, int cardId) {
        var blacklist = players.mulliganBlacklist[player];
        if (!blacklist.contains(cardId)) {
            blacklist.add(cardId);
        }
    }

    public void clearMulliganBlacklist(int player) {
        players.mulliganBlacklist[player].clear();
    }

    /// Counts `amount` damage taken by a unit on `side` this turn.
    public void addDamageThisTurn(int side, int amount) {
        players.damageThisTurn[side] += amount;
    }

    /// Counts `amount` boost received by a unit on `side` this turn.
    public void addBoostThisTurn(int side, int amount) {
        players.boostThisTurn[side] += amount;
    }

    /// A new turn: no damage or boost yet, no Order used, no Patience growth.
    public void clearTurnTotals() {
        Arrays.fill(players.damageThisTurn, 0);
        Arrays.fill(players.boostThisTurn, 0);
        flow.ordersThisTurn.clear();
        Arrays.fill(flow.patienceGrowth, 0);
    }

    /// Sets the Patience growth of `side` for the rest of the current turn ([#patienceGrowth(int)]).
    public void setPatienceGrowth(int side, int growth) {
        checkPlayer(side);
        flow.patienceGrowth[side] = growth;
    }

    public void setBankedCharges(int id, int value) {
        at(id).bankedCharges[id] = value;
    }

    public void setPendingStatuses(int id, int mask) {
        at(id).pendingStatuses[id] = mask;
    }

    /// `holder` remembers `card` (once).
    public void remember(int holder, int card) {
        instances.remember(holder, card);
    }

    /// `holder` forgets `card`.
    public void forget(int holder, int card) {
        instances.forget(holder, card);
    }

    /// Records that `player` gave Spying to `unit`.
    public void recordSpying(int player, int unit) {
        checkPlayer(player);
        instances.checkId(unit);
        var spied = players.spiedBy[player];
        if (!spied.contains(unit)) {
            spied.add(unit);
        }
    }

    /// Records that the Order of `id` was used this turn.
    public void recordOrder(int id) {
        instances.checkId(id);
        flow.ordersThisTurn.add(id);
    }

    /// Records that `player` played a card with `cardId`.
    public void recordPlay(int player, int cardId) {
        checkPlayer(player);
        players.plays[player].add(cardId);
        players.playsThisRound[player]++;
    }

    /// Notes that `player` is playing hand card `id`, before it leaves the hand: [#rightmostPlay].
    public void noteHandPlay(int player, int id) {
        checkPlayer(player);
        players.rightmostPlay[player] = indexOf(id) == zoneSize(sideOf(id), Zone.HAND) - 1 ? id : -1;
    }

    /// A new round: nobody played a card in it yet.
    public void clearRoundPlays() {
        Arrays.fill(players.playsThisRound, 0);
    }

    public void setCreateOffers(int player, int offers) {
        checkPlayer(player);
        if (offers < 1) {
            throw new IllegalArgumentException("a Create offers at least one card, got " + offers);
        }
        players.createOffers[player] = offers;
    }

    public void setRoundScore(int round, int player, int score) {
        players.roundScores[(round - 1) * PLAYERS + player] = score;
    }

    public void setResult(Outcome result) {
        flow.result = result;
    }

    public void setPendingChoice(PendingChoice choice) {
        pendingChoice = choice;
    }

    // ---------------------------------------------------------------- hash

    /// Stable 64-bit hash over the complete state; see the class documentation.
    public long hash() {
        return hashInto(new Fnv1a64()).value();
    }

    /// Key over the same data as [#hash()], computed with [WordHash64] (about 2.5 times faster).
    /// Equal states have equal keys within one run; the value is not stable across versions, so
    /// it serves in-memory lookups (the AI's transposition table) and is never stored.
    public long searchKey() {
        return hashInto(new WordHash64()).value();
    }

    /// The replay format's fixed order: each store hashes its parts where the format puts them.
    private <H extends Hash64> H hashInto(H h) {
        h.putLong(rng.state()).putLong(rng.increment());
        flow.hashFlow(h);
        players.hash(h);
        zones.hashRowEffects(h);
        flow.hashResult(h);
        instances.hashColumns(h);
        flow.hashTurnLog(h);
        instances.hashCategoryNames(h);
        zones.hashLists(h);
        h.putInt(queue.size());
        for (var effect : queue) {
            h.putLong(effect.stableHash());
        }
        if (pendingChoice == null) {
            h.putInt(-1);
        } else {
            h.putInt(pendingChoice.player()).putInt(pendingChoice.source()).putInt(pendingChoice.step())
                    .putInt(pendingChoice.zone().ordinal()).putInt(pendingChoice.turnPlayer())
                    .putInt(pendingChoice.remaining()).putInt(pendingChoice.kind().ordinal())
                    .putInt(pendingChoice.memo()).putInt(pendingChoice.picked().size());
            for (int picked : pendingChoice.picked()) {
                h.putInt(picked);
            }
            h.putInt(pendingChoice.options().size());
            for (int option : pendingChoice.options()) {
                h.putInt(option);
            }
        }
        return h;
    }

    /// The instance columns, once `id` is checked to be an instance.
    private InstanceColumns at(int id) {
        instances.checkId(id);
        return instances;
    }

    private static void checkPlayer(int player) {
        if (player != 0 && player != 1) {
            throw new IllegalArgumentException("no player " + player);
        }
    }
}
