package io.github.digitalsmile.gwent.rules.state;

import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.hash.Fnv1a64;
import io.github.digitalsmile.gwent.rules.hash.Hash64;
import io.github.digitalsmile.gwent.rules.hash.WordHash64;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.resolution.QueuedEffect;
import io.github.digitalsmile.gwent.rules.resolution.ResolutionQueue;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Complete, mutable state of one match (plan section 4.1).
///
/// ## Layout
/// Card instances are stored column-wise: instance id `i` has its [CardDef], owner, power, armor,
/// location (side + zone) and board data (status mask, order charges and cooldown, the turn it
/// entered the board, timer, Vitality/Bleeding, marks of triggered one-shot abilities) at index `i`
/// of parallel arrays. Board data is cleared whenever a card leaves the board. The first
/// instances are the starting decks' main cards ([#fromStartingDeck]). Zones are int lists of
/// instance ids per side; index 0 is the leftmost card of a row, the first card of the hand, and the
/// bottom card of the deck (the top card is the last element). Players are the ints 0 and 1.
/// A card can also be Doomed off the board ([#doomedOffBoard]); unlike board data that mark stays.
/// So does its [#counter]: the value of Patience, a Counter or a Scenario's chapter, kept for the
/// whole match wherever the card goes (reset only by a Transform). An `Infused` card carries
/// infused abilities ([#infusions], a bit per infusion id) and added categories ([#hasCategory]);
/// both go with the card into the hand, deck and board and are lost when it leaves the board,
/// is Purified or transforms. Added category names are interned per match.
/// Each row of each side may carry one [RowEffect] with its remaining turns.
/// Per player, the state keeps how much damage and boost the units on their side took during the
/// current turn ([#damageThisTurn], [#boostThisTurn]) and how many cards their Create effects offer
/// ([#createOffers], ADR 0031), and the card ids they played this match, in order, with the number
/// of cards they played this round ([#timesPlayed], [#playsThisRound], ADR 0032), and whether their
/// last play from the hand took its rightmost card ([#rightmostPlay], ADR 0033).
/// A card also carries, wherever it is: Order charges banked off the board ([#bankedCharges]),
/// statuses waiting off the board ([#pendingStatuses]) and the cards it remembers ([#remembered]);
/// per player the state keeps the units they gave Spying to ([#spiedBy]), and for the match the
/// cards whose Order was used this turn ([#ordersThisTurn]) (ADR 0034). Each side has a Patience
/// growth for the current turn ([#patienceGrowth], ADR 0035). A board card may be face down
/// ([#faceDown], `Ambush`, ADR 0111): board data, so it is lost when the card leaves the board.
///
/// ## Copy and hash
/// [#copy()] is a deep copy of all mutable data (arrays and lists are cloned, [CardDef]s and
/// queued effects are immutable and shared), cheap enough for AI search. [#hash()] is a
/// 64-bit FNV-1a over every field in a fixed order and is stable across runs and JVMs; the
/// [RuleSet] is part of the match setup and not hashed.
///
/// ## Mutators
/// The `set…`/[#moveCard] methods are low-level: they keep the data structures consistent but
/// apply no game rules. They are meant for the engine and for given/when/then tests;
/// everything else changes a state through `Engine.apply`.
public final class GameState {

    /// Number of players.
    public static final int PLAYERS = 2;

    /// Cards a `Create` effect offers unless a card changed it for the player.
    public static final int DEFAULT_CREATE_OFFERS = 3;

    private static final int ZONES = Zone.values().length;
    /// The zones and row effects by ordinal: `values()` copies its array on every call, and the zone of a
    /// card is asked for after almost every effect (ADR 0176).
    private static final Zone[] ZONE_VALUES = Zone.values();
    private static final RowEffect[] ROW_EFFECT_VALUES = RowEffect.values();

    private final RuleSet rules;
    private Pcg32 rng;

    private int instanceCount;
    private CardDef[] defs;
    private int[] owner;
    private int[] power;
    private int[] basePower;
    private int[] armor;
    private byte[] side;
    private byte[] zone;
    private int[] statuses;
    private int[] charges;
    private int[] cooldown;
    private int[] enteredTurn;
    private int[] timer;
    private int[] vitality;
    private int[] marks;
    private byte[] playedFrom;
    private boolean[] faceDown;
    private boolean[] doomedOffBoard;
    private int[] counter;
    private int[] infusions;
    private int[] addedCategories;
    private int[] bankedCharges;
    private int[] pendingStatuses;
    private IntList[] remembered;
    private final List<String> categoryNames;
    private int startingCards;
    private final IntList[][] zones;
    private final int[] rowEffects;
    private final int[] rowEffectTurns;

    private final CardDef[] leaders;
    private final CardDef[] stratagems;
    private final int[] leaderInstance;
    private final int[] stratagemInstance;
    private final int[] leaderUses;
    private final int[] leaderUsedTurn;

    private Phase phase;
    private int round;
    private int turn;
    private boolean cardPlayed;
    private boolean orderUsed;
    private boolean endingTurn;
    private int activePlayer;
    private int firstPlayer;
    private int roundStarter;
    private final boolean[] passed;
    private final int[] roundWins;
    private final int[] mulligansLeft;
    private final boolean[] mulliganDone;
    private final IntList[] mulliganBlacklist;
    private final int[] roundScores;
    private final int[] damageThisTurn;
    private final int[] boostThisTurn;
    private final int[] createOffers;
    private final IntList[] plays;
    private final int[] playsThisRound;
    private final int[] rightmostPlay;
    private final IntList[] spiedBy;
    private final IntList ordersThisTurn;
    private final int[] patienceGrowth;
    private Outcome result;

    private final ResolutionQueue queue;
    private PendingChoice pendingChoice;
    /// What the engine works out from the instances' definitions alone (ADR 0176), until an instance
    /// is added or a definition replaced; copies share it, so it must not change once kept.
    private Object definitionsMemo;

    private GameState(RuleSet rules, Pcg32 rng, int capacity) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.rng = rng;
        defs = new CardDef[capacity];
        owner = new int[capacity];
        power = new int[capacity];
        basePower = new int[capacity];
        armor = new int[capacity];
        side = new byte[capacity];
        zone = new byte[capacity];
        statuses = new int[capacity];
        charges = new int[capacity];
        cooldown = new int[capacity];
        enteredTurn = new int[capacity];
        timer = new int[capacity];
        vitality = new int[capacity];
        marks = new int[capacity];
        playedFrom = new byte[capacity];
        faceDown = new boolean[capacity];
        doomedOffBoard = new boolean[capacity];
        counter = new int[capacity];
        infusions = new int[capacity];
        addedCategories = new int[capacity];
        bankedCharges = new int[capacity];
        pendingStatuses = new int[capacity];
        remembered = new IntList[capacity];
        categoryNames = new ArrayList<>();
        zones = new IntList[PLAYERS][ZONES];
        rowEffects = new int[PLAYERS * Row.values().length];
        rowEffectTurns = new int[PLAYERS * Row.values().length];
        for (var sideZones : zones) {
            for (int z = 0; z < ZONES; z++) {
                sideZones[z] = new IntList(capacity / 2);
            }
        }
        leaders = new CardDef[PLAYERS];
        stratagems = new CardDef[PLAYERS];
        leaderInstance = new int[]{-1, -1};
        stratagemInstance = new int[]{-1, -1};
        leaderUses = new int[PLAYERS];
        leaderUsedTurn = new int[PLAYERS];
        phase = Phase.SETUP;
        activePlayer = -1;
        firstPlayer = -1;
        roundStarter = -1;
        passed = new boolean[PLAYERS];
        roundWins = new int[PLAYERS];
        mulligansLeft = new int[PLAYERS];
        mulliganDone = new boolean[PLAYERS];
        mulliganBlacklist = new IntList[]{new IntList(4), new IntList(4)};
        roundScores = new int[rules.maxRounds() * PLAYERS];
        damageThisTurn = new int[PLAYERS];
        boostThisTurn = new int[PLAYERS];
        createOffers = new int[]{DEFAULT_CREATE_OFFERS, DEFAULT_CREATE_OFFERS};
        plays = new IntList[]{new IntList(32), new IntList(32)};
        playsThisRound = new int[PLAYERS];
        rightmostPlay = new int[]{-1, -1};
        spiedBy = new IntList[]{new IntList(8), new IntList(8)};
        ordersThisTurn = new IntList(8);
        patienceGrowth = new int[PLAYERS];
        queue = new ResolutionQueue();
    }

    private GameState(GameState other) {
        rules = other.rules;
        rng = other.rng.copy();
        instanceCount = other.instanceCount;
        defs = other.defs.clone();
        definitionsMemo = other.definitionsMemo;
        owner = other.owner.clone();
        power = other.power.clone();
        basePower = other.basePower.clone();
        armor = other.armor.clone();
        side = other.side.clone();
        zone = other.zone.clone();
        statuses = other.statuses.clone();
        charges = other.charges.clone();
        cooldown = other.cooldown.clone();
        enteredTurn = other.enteredTurn.clone();
        timer = other.timer.clone();
        vitality = other.vitality.clone();
        marks = other.marks.clone();
        playedFrom = other.playedFrom.clone();
        faceDown = other.faceDown.clone();
        doomedOffBoard = other.doomedOffBoard.clone();
        counter = other.counter.clone();
        infusions = other.infusions.clone();
        addedCategories = other.addedCategories.clone();
        bankedCharges = other.bankedCharges.clone();
        pendingStatuses = other.pendingStatuses.clone();
        remembered = other.remembered.clone();
        for (int i = 0; i < remembered.length; i++) {
            if (remembered[i] != null) {
                remembered[i] = new IntList(remembered[i]);
            }
        }
        categoryNames = new ArrayList<>(other.categoryNames);
        startingCards = other.startingCards;
        zones = new IntList[PLAYERS][ZONES];
        for (int s = 0; s < PLAYERS; s++) {
            for (int z = 0; z < ZONES; z++) {
                zones[s][z] = new IntList(other.zones[s][z]);
            }
        }
        rowEffects = other.rowEffects.clone();
        rowEffectTurns = other.rowEffectTurns.clone();
        leaders = other.leaders.clone();
        stratagems = other.stratagems.clone();
        leaderInstance = other.leaderInstance.clone();
        stratagemInstance = other.stratagemInstance.clone();
        leaderUses = other.leaderUses.clone();
        leaderUsedTurn = other.leaderUsedTurn.clone();
        phase = other.phase;
        round = other.round;
        turn = other.turn;
        cardPlayed = other.cardPlayed;
        orderUsed = other.orderUsed;
        endingTurn = other.endingTurn;
        activePlayer = other.activePlayer;
        firstPlayer = other.firstPlayer;
        roundStarter = other.roundStarter;
        passed = other.passed.clone();
        roundWins = other.roundWins.clone();
        mulligansLeft = other.mulligansLeft.clone();
        mulliganDone = other.mulliganDone.clone();
        mulliganBlacklist = new IntList[]{
                new IntList(other.mulliganBlacklist[0]), new IntList(other.mulliganBlacklist[1])};
        roundScores = other.roundScores.clone();
        damageThisTurn = other.damageThisTurn.clone();
        boostThisTurn = other.boostThisTurn.clone();
        createOffers = other.createOffers.clone();
        plays = new IntList[]{new IntList(other.plays[0]), new IntList(other.plays[1])};
        playsThisRound = other.playsThisRound.clone();
        rightmostPlay = other.rightmostPlay.clone();
        spiedBy = new IntList[]{new IntList(other.spiedBy[0]), new IntList(other.spiedBy[1])};
        ordersThisTurn = new IntList(other.ordersThisTurn);
        patienceGrowth = other.patienceGrowth.clone();
        result = other.result;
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
            state.leaders[p] = decks[p].leader();
            state.stratagems[p] = decks[p].stratagem();
            for (var def : decks[p].cards()) {
                state.addInstance(def, p, Zone.DECK);
            }
        }
        state.startingCards = state.instanceCount;
        for (int p = 0; p < PLAYERS; p++) {
            state.leaderInstance[p] = state.addInstance(decks[p].leader(), p, Zone.COMMAND);
            state.stratagemInstance[p] = state.addInstance(decks[p].stratagem(), p, Zone.COMMAND);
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

    public RuleSet rules() {
        return rules;
    }

    /// The live match PRNG. Drawing from it changes the state (and its hash).
    public Pcg32 rng() {
        return rng;
    }

    public Phase phase() {
        return phase;
    }

    /// Current round, starting at 1; 0 before the match starts.
    public int round() {
        return round;
    }

    /// Turns started so far in the match (both players counted); 0 before the first turn.
    public int turn() {
        return turn;
    }

    /// Whether the active player has played a card in the current turn (then only orders and
    /// `EndTurn` remain, no second card and no pass).
    /// Whether the active player used an Order or their leader ability this turn (Initiative).
    public boolean orderUsed() {
        return orderUsed;
    }

    public boolean cardPlayed() {
        return cardPlayed;
    }

    /// Whether the active player's turn is ending: its turn-end effects are resolving (possibly
    /// waiting for a choice), after which the next turn starts.
    public boolean endingTurn() {
        return endingTurn;
    }

    /// Player whose action is expected, -1 before the match starts.
    public int activePlayer() {
        return activePlayer;
    }

    /// Winner of the coin flip, -1 before the match starts.
    public int firstPlayer() {
        return firstPlayer;
    }

    /// Player who started the current round, -1 before the match starts.
    public int roundStarter() {
        return roundStarter;
    }

    public boolean hasPassed(int player) {
        return passed[player];
    }

    public int roundWins(int player) {
        return roundWins[player];
    }

    public int mulligansLeft(int player) {
        return mulligansLeft[player];
    }

    public boolean mulliganDone(int player) {
        return mulliganDone[player];
    }

    /// Whether a card id was mulliganed by `player` in the current mulligan phase.
    public boolean isMulliganBlacklisted(int player, int cardId) {
        return mulliganBlacklist[player].contains(cardId);
    }

    /// Final score of `player` in a finished round (`1 ..= rules().maxRounds()`), 0 if not played.
    public int roundScore(int round, int player) {
        return roundScores[(round - 1) * PLAYERS + player];
    }

    /// Damage the units on `side`'s rows took during the current turn (armor included).
    public int damageThisTurn(int side) {
        return damageThisTurn[side];
    }

    /// Boosts the units on `side`'s rows received during the current turn.
    public int boostThisTurn(int side) {
        return boostThisTurn[side];
    }

    /// Cards `player`'s Create effects offer ([#DEFAULT_CREATE_OFFERS] unless a card changed it).
    public int createOffers(int player) {
        return createOffers[player];
    }

    /// How often `player` played a card with `cardId` this match (from any zone, created cards too).
    public int timesPlayed(int player, int cardId) {
        var list = plays[player];
        int count = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == cardId) {
                count++;
            }
        }
        return count;
    }

    /// The card ids `player` played this match, in play order.
    public int[] plays(int player) {
        return plays[player].toArray();
    }

    /// How many cards `player` played this round.
    public int playsThisRound(int player) {
        return playsThisRound[player];
    }

    /// The instance `player` last played from the right end of their hand, or -1 when their last play
    /// from the hand took another card (or none yet): "whenever you play the rightmost card from your
    /// hand".
    public int rightmostPlay(int player) {
        return rightmostPlay[player];
    }

    /// The units `player` gave Spying to this match (instance ids, each once, in order).
    public int[] spiedBy(int player) {
        return spiedBy[player].toArray();
    }

    /// The cards whose Order was used during the current turn (instance ids, in order).
    public int[] ordersThisTurn() {
        return ordersThisTurn.toArray();
    }

    /// Whether the Order of `id` was used during the current turn.
    public boolean orderUsedThisTurn(int id) {
        return ordersThisTurn.contains(id);
    }

    /// How much the Patience of `side`'s units grows at the end of the current turn instead of 1
    /// (Leticia Charbonneau); 0 = the usual 1.
    public int patienceGrowth(int side) {
        return patienceGrowth[side];
    }

    /// Match result, present once the phase is [Phase#MATCH_OVER].
    public Optional<Outcome> result() {
        return Optional.ofNullable(result);
    }

    public boolean isOver() {
        return phase == Phase.MATCH_OVER;
    }

    public CardDef leader(int player) {
        return leaders[player];
    }

    public CardDef stratagem(int player) {
        return stratagems[player];
    }

    /// Instance of `player`'s leader ability (always in their command zone).
    public int leaderInstance(int player) {
        return leaderInstance[player];
    }

    /// How often `player` used their leader ability this match ("for each time you used your leader
    /// ability this game").
    public int leaderUses(int player) {
        return leaderUses[player];
    }

    /// Whether `player` used their leader ability during the current turn.
    public boolean leaderUsedThisTurn(int player) {
        return leaderUses[player] > 0 && leaderUsedTurn[player] == turn;
    }

    /// Instance of `player`'s stratagem: in the command zone until it is placed on the board.
    public int stratagemInstance(int player) {
        return stratagemInstance[player];
    }

    public ResolutionQueue queue() {
        return queue;
    }

    public Optional<PendingChoice> pendingChoice() {
        return Optional.ofNullable(pendingChoice);
    }

    // ---------------------------------------------------------------- instances and zones

    /// Number of card instances; ids are `0 ..< instanceCount()`.
    public int instanceCount() {
        return instanceCount;
    }

    public CardDef def(int id) {
        checkId(id);
        return defs[id];
    }

    public int owner(int id) {
        checkId(id);
        return owner[id];
    }

    public int power(int id) {
        checkId(id);
        return power[id];
    }

    /// The instance's base power: its definition's, raised or lowered by "increase own base power"
    /// abilities (Morvudd, Old Speartip: Asleep, Fiend). Healing, resets and "damaged" read it; a
    /// Transform sets it to the new definition's.
    public int basePower(int id) {
        checkId(id);
        return basePower[id];
    }

    public int armor(int id) {
        checkId(id);
        return armor[id];
    }

    /// Side (player 0 or 1) whose zones currently hold the instance.
    public int sideOf(int id) {
        checkId(id);
        return side[id];
    }

    /// Zone currently holding the instance.
    public Zone zoneOf(int id) {
        checkId(id);
        return ZONE_VALUES[zone[id]];
    }

    /// Position of the instance within its zone.
    public int indexOf(int id) {
        return zones[sideOf(id)][zone[id]].indexOf(id);
    }

    /// Status bit mask of a board unit (see [Status]); 0 off the board.
    public int statuses(int id) {
        checkId(id);
        return statuses[id];
    }

    public boolean hasStatus(int id, Status status) {
        return status.in(statuses(id));
    }

    /// Order uses left: -1 = unlimited (cooldown orders), 0 = none (no order, or spent).
    public int charges(int id) {
        checkId(id);
        return charges[id];
    }

    /// Own turns until the order can be used again; 0 = ready.
    public int cooldown(int id) {
        checkId(id);
        return cooldown[id];
    }

    /// [#turn()] at which the card entered the board; 0 off the board.
    public int enteredTurn(int id) {
        checkId(id);
        return enteredTurn[id];
    }

    /// Own turns until the unit's Timer ability triggers; 0 = no timer running.
    public int timer(int id) {
        checkId(id);
        return timer[id];
    }

    /// Vitality (positive) or Bleeding (negative) turns of a board unit; they cancel each other.
    public int vitality(int id) {
        checkId(id);
        return vitality[id];
    }

    /// Marks of one-shot abilities that already triggered during the card's stay on the board
    /// (bit `i` = the script's `i`-th Grace).
    /// The zone a board unit was played from (its hand, its deck or a graveyard: "if played from the
    /// graveyard"); empty for a unit that was not played (summoned, spawned) or is off the board.
    public Optional<Zone> playedFrom(int id) {
        checkId(id);
        return playedFrom[id] == 0 ? Optional.empty() : Optional.of(ZONE_VALUES[playedFrom[id] - 1]);
    }

    public int marks(int id) {
        checkId(id);
        return marks[id];
    }

    /// Whether a board card lies face down (`Ambush`, ADR 0111): only its controller knows which card
    /// it is. False off the board.
    public boolean faceDown(int id) {
        checkId(id);
        return faceDown[id];
    }

    /// Whether the card was given Doomed while off the board (Echo): it is banished instead of going
    /// to the graveyard, and gains the Doomed status whenever it enters the board. Never cleared.
    public boolean doomedOffBoard(int id) {
        checkId(id);
        return doomedOffBoard[id];
    }

    /// The card's counter: how far its Patience has grown, how many of its Counters were removed or
    /// which Scenario chapter it reached. 0 for a fresh card; never cleared by leaving the board.
    public int counter(int id) {
        checkId(id);
        return counter[id];
    }

    /// Infused abilities of the card, a bit per infusion id (`CardScripts.infusions()`).
    public int infusions(int id) {
        checkId(id);
        return infusions[id];
    }

    /// Whether the card is Infused: it carries infused abilities or added categories.
    public boolean infused(int id) {
        checkId(id);
        return infusions[id] != 0 || addedCategories[id] != 0;
    }

    /// Whether the card has `category`, printed on it or added by an infusion ("a Cultist").
    public boolean hasCategory(int id, String category) {
        checkId(id);
        if (defs[id].categories().contains(category)) {
            return true;
        }
        int index = categoryNames.indexOf(category);
        return index >= 0 && (addedCategories[id] & (1 << index)) != 0;
    }

    /// Categories added to the card by infusions, in the order they were first added in the match.
    public List<String> addedCategories(int id) {
        checkId(id);
        var names = new ArrayList<String>();
        for (int i = 0; i < categoryNames.size(); i++) {
            if ((addedCategories[id] & (1 << i)) != 0) {
                names.add(categoryNames.get(i));
            }
        }
        return names;
    }

    /// Order charges the card was given off the board; it gains them when it enters the board.
    public int bankedCharges(int id) {
        checkId(id);
        return bankedCharges[id];
    }

    /// Statuses the card was given off the board (a Lock in the hand, Spying in the deck); it gains
    /// them when it enters the board.
    public int pendingStatuses(int id) {
        checkId(id);
        return pendingStatuses[id];
    }

    /// The cards this card remembers (instance ids, in order), kept wherever it goes.
    public List<Integer> remembered(int id) {
        checkId(id);
        var list = remembered[id];
        var ids = new ArrayList<Integer>(list == null ? 0 : list.size());
        for (int i = 0; list != null && i < list.size(); i++) {
            ids.add(list.get(i));
        }
        return ids;
    }

    /// The row effect on `row` of `side`, if any.
    public Optional<RowEffect> rowEffect(int side, Row row) {
        int value = rowEffects[rowIndex(side, row)];
        return value == 0 ? Optional.empty() : Optional.of(ROW_EFFECT_VALUES[value - 1]);
    }

    /// Turns left of the row effect on `row` of `side`; 0 without one.
    public int rowEffectTurns(int side, Row row) {
        return rowEffectTurns[rowIndex(side, row)];
    }

    /// Whether the instance was a main card of its owner's starting deck (not spawned, not a
    /// leader ability or stratagem). Devotion and Assimilate read it.
    public boolean fromStartingDeck(int id) {
        checkId(id);
        return id < startingCards;
    }

    /// Snapshot of one instance.
    public CardInstance card(int id) {
        checkId(id);
        return new CardInstance(id, defs[id], owner[id], power[id], armor[id]);
    }

    public int zoneSize(int side, Zone zone) {
        return zones[side][zone.ordinal()].size();
    }

    /// Instance id at `index` of a zone (for a deck, `zoneSize - 1` is the top card).
    public int cardAt(int side, Zone zone, int index) {
        return zones[side][zone.ordinal()].get(index);
    }

    /// Copy of the instance ids in a zone, in zone order.
    public int[] cards(int side, Zone zone) {
        return zones[side][zone.ordinal()].toArray();
    }

    /// Total power of the units in one row.
    public int rowScore(int side, Row row) {
        var list = zones[side][row.zone().ordinal()];
        int sum = 0;
        for (int i = 0; i < list.size(); i++) {
            int id = list.get(i);
            if (defs[id].type() == CardType.UNIT) {
                sum += power[id];
            }
        }
        return sum;
    }

    /// Total power of the units on one side of the board.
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
        if (instanceCount == defs.length) {
            int capacity = Math.max(8, defs.length * 2);
            defs = Arrays.copyOf(defs, capacity);
            this.owner = Arrays.copyOf(this.owner, capacity);
            power = Arrays.copyOf(power, capacity);
            basePower = Arrays.copyOf(basePower, capacity);
            armor = Arrays.copyOf(armor, capacity);
            side = Arrays.copyOf(side, capacity);
            this.zone = Arrays.copyOf(this.zone, capacity);
            statuses = Arrays.copyOf(statuses, capacity);
            charges = Arrays.copyOf(charges, capacity);
            cooldown = Arrays.copyOf(cooldown, capacity);
            enteredTurn = Arrays.copyOf(enteredTurn, capacity);
            timer = Arrays.copyOf(timer, capacity);
            vitality = Arrays.copyOf(vitality, capacity);
            marks = Arrays.copyOf(marks, capacity);
            playedFrom = Arrays.copyOf(playedFrom, capacity);
            faceDown = Arrays.copyOf(faceDown, capacity);
            doomedOffBoard = Arrays.copyOf(doomedOffBoard, capacity);
            counter = Arrays.copyOf(counter, capacity);
            infusions = Arrays.copyOf(infusions, capacity);
            addedCategories = Arrays.copyOf(addedCategories, capacity);
            bankedCharges = Arrays.copyOf(bankedCharges, capacity);
            pendingStatuses = Arrays.copyOf(pendingStatuses, capacity);
            remembered = Arrays.copyOf(remembered, capacity);
        }
        int id = instanceCount++;
        defs[id] = def;
        definitionsMemo = null;
        this.owner[id] = owner;
        power[id] = def.power();
        basePower[id] = def.power();
        armor[id] = def.armor();
        side[id] = (byte) owner;
        this.zone[id] = (byte) zone.ordinal();
        zones[owner][zone.ordinal()].add(id);
        return id;
    }

    /// Moves an instance to `index` of a zone on `toSide`. The instance is detached first, so for
    /// a move within one zone `index` refers to the zone without it; `index` may equal that size
    /// (append). No rule checks (row limits etc.) are applied.
    public void moveCard(int id, int toSide, Zone to, int index) {
        checkId(id);
        checkPlayer(toSide);
        var target = zones[toSide][to.ordinal()];
        var from = zones[side[id]][zone[id]];
        int fromIndex = from.indexOf(id);
        int limit = target.size() - (target == from ? 1 : 0);
        if (index < 0 || index > limit) {
            throw new IndexOutOfBoundsException("index " + index + " out of [0, " + limit + "] of " + to);
        }
        from.removeAt(fromIndex);
        target.insert(index, id);
        side[id] = (byte) toSide;
        zone[id] = (byte) to.ordinal();
    }

    /// Moves an instance to the end of a zone (for a deck: on top).
    public void moveCard(int id, int toSide, Zone to) {
        checkId(id);
        checkPlayer(toSide);
        boolean sameZone = side[id] == toSide && zone[id] == to.ordinal();
        moveCard(id, toSide, to, zoneSize(toSide, to) - (sameZone ? 1 : 0));
    }

    /// Exchanges the places (side, zone and index) of two instances.
    public void swapCards(int a, int b) {
        checkId(a);
        checkId(b);
        var listA = zones[side[a]][zone[a]];
        var listB = zones[side[b]][zone[b]];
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
        var list = zones[side][zone.ordinal()];
        rng.shuffle(list.raw(), 0, list.size());
    }

    public void setPower(int id, int value) {
        checkId(id);
        power[id] = value;
    }

    public void setBasePower(int id, int value) {
        checkId(id);
        basePower[id] = value;
    }

    /// Hands the card to `player`: it now goes to their hand, deck and graveyard (a card moved into
    /// the other player's deck).
    public void setOwner(int id, int player) {
        checkId(id);
        checkPlayer(player);
        owner[id] = player;
    }

    public void setArmor(int id, int value) {
        checkId(id);
        armor[id] = value;
    }

    public void setStatuses(int id, int mask) {
        checkId(id);
        statuses[id] = mask;
    }

    public void addStatus(int id, Status status) {
        setStatuses(id, statuses(id) | status.bit());
    }

    public void removeStatus(int id, Status status) {
        setStatuses(id, statuses(id) & ~status.bit());
    }

    public void setCharges(int id, int value) {
        checkId(id);
        charges[id] = value;
    }

    public void setCooldown(int id, int value) {
        checkId(id);
        cooldown[id] = value;
    }

    public void setEnteredTurn(int id, int value) {
        checkId(id);
        enteredTurn[id] = value;
    }

    public void setTimer(int id, int value) {
        checkId(id);
        timer[id] = value;
    }

    public void setVitality(int id, int value) {
        checkId(id);
        vitality[id] = value;
    }

    public void setMarks(int id, int mask) {
        checkId(id);
        marks[id] = mask;
    }

    /// Notes that board unit `id` was played from `from` ([#playedFrom]).
    public void setPlayedFrom(int id, Zone from) {
        checkId(id);
        playedFrom[id] = (byte) (from.ordinal() + 1);
    }

    public void setFaceDown(int id, boolean value) {
        checkId(id);
        faceDown[id] = value;
    }

    public void setDoomedOffBoard(int id, boolean value) {
        checkId(id);
        doomedOffBoard[id] = value;
    }

    public void setInfusions(int id, int mask) {
        checkId(id);
        infusions[id] = mask;
    }

    /// Adds `category` to the card (Infused).
    ///
    /// @throws IllegalStateException if a match adds more than 32 different category names
    public void addCategory(int id, String category) {
        checkId(id);
        Objects.requireNonNull(category, "category");
        int index = categoryNames.indexOf(category);
        if (index < 0) {
            if (categoryNames.size() == Integer.SIZE) {
                throw new IllegalStateException("more than " + Integer.SIZE + " added category names");
            }
            categoryNames.add(category);
            index = categoryNames.size() - 1;
        }
        addedCategories[id] |= 1 << index;
    }

    /// Removes the Infused status: infused abilities and added categories.
    public void clearInfusion(int id) {
        checkId(id);
        infusions[id] = 0;
        addedCategories[id] = 0;
    }

    public void setCounter(int id, int value) {
        checkId(id);
        if (value < 0) {
            throw new IllegalArgumentException("negative counter " + value);
        }
        counter[id] = value;
    }

    /// Puts `effect` on `row` of `side` for `turns` turns, replacing any other; an empty `effect`
    /// (or `turns` ≤ 0) clears the row.
    public void setRowEffect(int side, Row row, Optional<RowEffect> effect, int turns) {
        checkPlayer(side);
        int index = rowIndex(side, row);
        boolean present = effect.isPresent() && turns > 0;
        rowEffects[index] = present ? effect.get().ordinal() + 1 : 0;
        rowEffectTurns[index] = present ? turns : 0;
    }

    /// Clears statuses, order charges, cooldown, entered turn, timer, Vitality/Bleeding, marks, the
    /// zone it was played from and its face-down side: what a card loses when it leaves the board.
    public void clearBoardData(int id) {
        checkId(id);
        statuses[id] = 0;
        charges[id] = 0;
        cooldown[id] = 0;
        enteredTurn[id] = 0;
        timer[id] = 0;
        vitality[id] = 0;
        marks[id] = 0;
        playedFrom[id] = 0;
        faceDown[id] = false;
    }

    /// Whether the card carries any board data (it must not off the board).
    public boolean hasBoardData(int id) {
        checkId(id);
        return statuses[id] != 0 || charges[id] != 0 || cooldown[id] != 0 || enteredTurn[id] != 0
                || timer[id] != 0 || vitality[id] != 0 || marks[id] != 0 || playedFrom[id] != 0 || faceDown[id];
    }

    /// Replaces the match PRNG with an independent copy of `rng`. For AI sampling only: a search
    /// copy must not foresee the real match's random outcomes (plan section 7).
    public void setRng(Pcg32 rng) {
        this.rng = Objects.requireNonNull(rng, "rng").copy();
    }

    public void setTurn(int turn) {
        this.turn = turn;
    }

    public void setOrderUsed(boolean value) {
        orderUsed = value;
    }

    /// Counts a use of `player`'s leader ability in the current turn.
    public void recordLeaderUse(int player) {
        checkPlayer(player);
        leaderUses[player]++;
        leaderUsedTurn[player] = turn;
    }

    /// Replaces the definition of an instance (Transform) and its base power with the new definition's;
    /// power, armor and board data are left to the caller.
    public void setDef(int id, CardDef def) {
        checkId(id);
        defs[id] = Objects.requireNonNull(def, "def");
        basePower[id] = def.power();
        definitionsMemo = null;
    }

    /// What the engine kept with [#setDefinitionsMemo], or `null` when an instance was added or a
    /// definition replaced since (ADR 0176).
    public Object definitionsMemo() {
        return definitionsMemo;
    }

    /// Keeps `memo`, worked out from the instances' definitions alone, until one of them changes. A copy
    /// of this state shares it, so it must never change.
    public void setDefinitionsMemo(Object memo) {
        definitionsMemo = memo;
    }

    public void setCardPlayed(boolean value) {
        cardPlayed = value;
    }

    public void setEndingTurn(boolean value) {
        endingTurn = value;
    }

    public void setPhase(Phase phase) {
        this.phase = Objects.requireNonNull(phase, "phase");
    }

    public void setRound(int round) {
        this.round = round;
    }

    public void setActivePlayer(int player) {
        checkPlayer(player);
        activePlayer = player;
    }

    public void setFirstPlayer(int player) {
        checkPlayer(player);
        firstPlayer = player;
    }

    public void setRoundStarter(int player) {
        checkPlayer(player);
        roundStarter = player;
    }

    public void setPassed(int player, boolean value) {
        passed[player] = value;
    }

    public void setRoundWins(int player, int wins) {
        roundWins[player] = wins;
    }

    public void setMulligansLeft(int player, int count) {
        mulligansLeft[player] = count;
    }

    public void setMulliganDone(int player, boolean value) {
        mulliganDone[player] = value;
    }

    /// Records that `cardId` was mulliganed by `player` in the current mulligan phase.
    public void blacklistForMulligan(int player, int cardId) {
        if (!mulliganBlacklist[player].contains(cardId)) {
            mulliganBlacklist[player].add(cardId);
        }
    }

    public void clearMulliganBlacklist(int player) {
        mulliganBlacklist[player].clear();
    }

    /// Counts `amount` damage taken by a unit on `side` this turn.
    public void addDamageThisTurn(int side, int amount) {
        damageThisTurn[side] += amount;
    }

    /// Counts `amount` boost received by a unit on `side` this turn.
    public void addBoostThisTurn(int side, int amount) {
        boostThisTurn[side] += amount;
    }

    /// A new turn: no damage or boost yet, no Order used.
    public void clearTurnTotals() {
        Arrays.fill(damageThisTurn, 0);
        Arrays.fill(boostThisTurn, 0);
        ordersThisTurn.clear();
        Arrays.fill(patienceGrowth, 0);
    }

    /// Sets the Patience growth of `side` for the rest of the current turn ([#patienceGrowth(int)]).
    public void setPatienceGrowth(int side, int growth) {
        checkPlayer(side);
        patienceGrowth[side] = growth;
    }

    public void setBankedCharges(int id, int value) {
        checkId(id);
        bankedCharges[id] = value;
    }

    public void setPendingStatuses(int id, int mask) {
        checkId(id);
        pendingStatuses[id] = mask;
    }

    /// `holder` remembers `card` (once).
    public void remember(int holder, int card) {
        checkId(holder);
        checkId(card);
        if (remembered[holder] == null) {
            remembered[holder] = new IntList(4);
        }
        if (!remembered[holder].contains(card)) {
            remembered[holder].add(card);
        }
    }

    /// `holder` forgets `card`.
    public void forget(int holder, int card) {
        checkId(holder);
        var list = remembered[holder];
        int index = list == null ? -1 : list.indexOf(card);
        if (index >= 0) {
            list.removeAt(index);
        }
    }

    /// Records that `player` gave Spying to `unit`.
    public void recordSpying(int player, int unit) {
        checkPlayer(player);
        checkId(unit);
        if (!spiedBy[player].contains(unit)) {
            spiedBy[player].add(unit);
        }
    }

    /// Records that the Order of `id` was used this turn.
    public void recordOrder(int id) {
        checkId(id);
        ordersThisTurn.add(id);
    }

    /// Records that `player` played a card with `cardId`.
    public void recordPlay(int player, int cardId) {
        checkPlayer(player);
        plays[player].add(cardId);
        playsThisRound[player]++;
    }

    /// Notes that `player` is playing hand card `id`, before it leaves the hand: [#rightmostPlay].
    public void noteHandPlay(int player, int id) {
        checkPlayer(player);
        rightmostPlay[player] = indexOf(id) == zoneSize(sideOf(id), Zone.HAND) - 1 ? id : -1;
    }

    /// A new round: nobody played a card in it yet.
    public void clearRoundPlays() {
        Arrays.fill(playsThisRound, 0);
    }

    public void setCreateOffers(int player, int offers) {
        checkPlayer(player);
        if (offers < 1) {
            throw new IllegalArgumentException("a Create offers at least one card, got " + offers);
        }
        createOffers[player] = offers;
    }

    public void setRoundScore(int round, int player, int score) {
        roundScores[(round - 1) * PLAYERS + player] = score;
    }

    public void setResult(Outcome result) {
        this.result = result;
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

    private <H extends Hash64> H hashInto(H h) {
        h.putLong(rng.state()).putLong(rng.increment());
        h.putInt(phase.ordinal()).putInt(round).putInt(turn).putBoolean(cardPlayed).putBoolean(orderUsed).putBoolean(endingTurn)
                .putInt(activePlayer).putInt(firstPlayer).putInt(roundStarter);
        for (int p = 0; p < PLAYERS; p++) {
            h.putBoolean(passed[p]).putInt(roundWins[p]).putInt(mulligansLeft[p]).putBoolean(mulliganDone[p]);
            putList(h, mulliganBlacklist[p]);
            h.putInt(leaders[p].id()).putInt(stratagems[p].id()).putInt(leaderInstance[p]).putInt(stratagemInstance[p])
                    .putInt(leaderUses[p]).putInt(leaderUsedTurn[p]);
            h.putInt(damageThisTurn[p]).putInt(boostThisTurn[p]).putInt(createOffers[p]).putInt(playsThisRound[p])
                    .putInt(rightmostPlay[p]);
            putSorted(h, spiedBy[p]);
            putList(h, plays[p]);
        }
        for (int score : roundScores) {
            h.putInt(score);
        }
        for (int i = 0; i < rowEffects.length; i++) {
            h.putInt(rowEffects[i]).putInt(rowEffectTurns[i]);
        }
        h.putInt(result == null ? -1 : result.ordinal());
        h.putInt(instanceCount).putInt(startingCards);
        for (int id = 0; id < instanceCount; id++) {
            h.putInt(defs[id].id());
        }
        // instance data array by array: a sink loops over each with its state in locals
        int n = instanceCount;
        h.putInts(owner, n).putInts(power, n).putInts(armor, n).putBytes(side, n).putBytes(zone, n)
                .putInts(statuses, n).putInts(charges, n).putInts(cooldown, n).putInts(enteredTurn, n)
                .putInts(timer, n).putInts(vitality, n).putInts(marks, n).putBytes(playedFrom, n)
                .putBooleans(doomedOffBoard, n).putBooleans(faceDown, n)
                .putInts(counter, n).putInts(infusions, n).putInts(addedCategories, n)
                .putInts(bankedCharges, n).putInts(pendingStatuses, n).putInts(basePower, n);
        for (int id = 0; id < n; id++) {
            if (remembered[id] != null && remembered[id].size() > 0) {
                h.putInt(id);
                putList(h, remembered[id]);
            }
        }
        putSorted(h, ordersThisTurn);
        for (int p = 0; p < PLAYERS; p++) {
            if (patienceGrowth[p] != 0) {
                h.putInt(p).putInt(patienceGrowth[p]);
            }
        }
        h.putInt(categoryNames.size());
        for (var name : categoryNames) {
            h.putInt(name.length());
            for (int i = 0; i < name.length(); i++) {
                h.putInt(name.charAt(i));
            }
        }
        for (var sideZones : zones) {
            for (var list : sideZones) {
                putList(h, list);
            }
        }
        h.putInt(queue.size());
        for (QueuedEffect effect : queue) {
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

    /// A list the rules read as a set (the Spying and Order histories): hashed sorted, so the same
    /// position reached in another order meets the same search key.
    private static void putSorted(Hash64 h, IntList list) {
        var values = list.toArray();
        Arrays.sort(values);
        h.putInt(values.length).putInts(values, values.length);
    }

    private static void putList(Hash64 h, IntList list) {
        h.putInt(list.size()).putInts(list.raw(), list.size());
    }

    private static int rowIndex(int side, Row row) {
        return side * Row.values().length + row.ordinal();
    }

    private void checkId(int id) {
        if (id < 0 || id >= instanceCount) {
            throw new IllegalArgumentException("no card instance " + id);
        }
    }

    private static void checkPlayer(int player) {
        if (player != 0 && player != 1) {
            throw new IllegalArgumentException("no player " + player);
        }
    }
}
