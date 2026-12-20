package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Optional;

/// A read-only view of one match's [GameState]: what card scripts (`EffectContext.state()`), their
/// conditions and the board queries read. Nothing here changes the state: arrays and lists are
/// copies, and the live PRNG, the resolution queue and every mutator stay on [GameState]. A script
/// changes the match only by queuing effects on its context.
///
/// Players are the ints 0 and 1; card instances are the ids `0 ..< instanceCount()` (see
/// [GameState] for the layout).
public interface GameView {

    // ---------------------------------------------------------------- match-level data

    RuleSet rules();

    Phase phase();

    /// Current round, starting at 1; 0 before the match starts.
    int round();

    /// Turns started so far in the match (both players counted); 0 before the first turn.
    int turn();

    /// Whether the active player used an Order or their leader ability this turn (Initiative).
    boolean orderUsed();

    /// Whether the active player has played a card in the current turn (then only orders and
    /// `EndTurn` remain, no second card and no pass).
    boolean cardPlayed();

    /// Whether the active player's turn is ending: its turn-end effects are resolving (possibly
    /// waiting for a choice), after which the next turn starts.
    boolean endingTurn();

    /// Player whose action is expected, -1 before the match starts.
    int activePlayer();

    /// Winner of the coin flip, -1 before the match starts.
    int firstPlayer();

    /// Player who started the current round, -1 before the match starts.
    int roundStarter();

    boolean hasPassed(int player);

    int roundWins(int player);

    int mulligansLeft(int player);

    boolean mulliganDone(int player);

    /// Whether a card id was mulliganed by `player` in the current mulligan phase.
    boolean isMulliganBlacklisted(int player, int cardId);

    /// Final score of `player` in a finished round (`1 ..= rules().maxRounds()`), 0 if not played.
    int roundScore(int round, int player);

    /// Damage the units on `side`'s rows took during the current turn (armor included).
    int damageThisTurn(int side);

    /// Boosts the units on `side`'s rows received during the current turn.
    int boostThisTurn(int side);

    /// Cards `player`'s Create effects offer ([GameState#DEFAULT_CREATE_OFFERS] unless a card changed it).
    int createOffers(int player);

    /// How often `player` played a card with `cardId` this match (from any zone, created cards too).
    int timesPlayed(int player, int cardId);

    /// The card ids `player` played this match, in play order (a copy).
    int[] plays(int player);

    /// How many cards `player` played this round.
    int playsThisRound(int player);

    /// The instance `player` last played from the right end of their hand, or -1 when their last play
    /// from the hand took another card (or none yet): "whenever you play the rightmost card from your
    /// hand".
    int rightmostPlay(int player);

    /// The units `player` gave Spying to this match (instance ids, each once, in order; a copy).
    int[] spiedBy(int player);

    /// The cards whose Order was used during the current turn (instance ids, in order; a copy).
    int[] ordersThisTurn();

    /// Whether the Order of `id` was used during the current turn.
    boolean orderUsedThisTurn(int id);

    /// How much the Patience of `side`'s units grows at the end of the current turn instead of 1
    /// (Leticia Charbonneau); 0 = the usual 1.
    int patienceGrowth(int side);

    /// Match result, present once the phase is [Phase#MATCH_OVER].
    Optional<Outcome> result();

    boolean isOver();

    CardDef leader(int player);

    CardDef stratagem(int player);

    /// Instance of `player`'s leader ability (always in their command zone).
    int leaderInstance(int player);

    /// How often `player` used their leader ability this match ("for each time you used your leader
    /// ability this game").
    int leaderUses(int player);

    /// Whether `player` used their leader ability during the current turn.
    boolean leaderUsedThisTurn(int player);

    /// Instance of `player`'s stratagem: in the command zone until it is placed on the board.
    int stratagemInstance(int player);

    Optional<PendingChoice> pendingChoice();

    // ---------------------------------------------------------------- instances and zones

    /// Number of card instances; ids are `0 ..< instanceCount()`.
    int instanceCount();

    CardDef def(int id);

    int owner(int id);

    int power(int id);

    /// The instance's base power: its definition's, raised or lowered by "increase own base power"
    /// abilities (Morvudd, Old Speartip: Asleep, Fiend). Healing, resets and "damaged" read it; a
    /// Transform sets it to the new definition's.
    int basePower(int id);

    int armor(int id);

    /// Side (player 0 or 1) whose zones currently hold the instance.
    int sideOf(int id);

    /// Zone currently holding the instance.
    Zone zoneOf(int id);

    /// Position of the instance within its zone.
    int indexOf(int id);

    /// Status bit mask of a board unit (see [Status]); 0 off the board.
    int statuses(int id);

    boolean hasStatus(int id, Status status);

    /// Order uses left: -1 = unlimited (cooldown orders), 0 = none (no order, or spent).
    int charges(int id);

    /// Own turns until the order can be used again; 0 = ready.
    int cooldown(int id);

    /// [#turn()] at which the card entered the board; 0 off the board.
    int enteredTurn(int id);

    /// Own turns until the unit's Timer ability triggers; 0 = no timer running.
    int timer(int id);

    /// Vitality (positive) or Bleeding (negative) turns of a board unit; they cancel each other.
    int vitality(int id);

    /// The zone a board unit was played from (its hand, its deck or a graveyard: "if played from the
    /// graveyard"); empty for a unit that was not played (summoned, spawned) or is off the board.
    Optional<Zone> playedFrom(int id);

    /// Marks of one-shot abilities that already triggered during the card's stay on the board
    /// (bit `i` = the script's `i`-th Grace).
    int marks(int id);

    /// Whether a board card lies face down (`Ambush`, ADR 0111): only its controller knows which card
    /// it is. False off the board.
    boolean faceDown(int id);

    /// Whether the card was given Doomed while off the board (Echo): it is banished instead of going
    /// to the graveyard, and gains the Doomed status whenever it enters the board. Never cleared.
    boolean doomedOffBoard(int id);

    /// The card's counter: how far its Patience has grown, how many of its Counters were removed or
    /// which Scenario chapter it reached. 0 for a fresh card; never cleared by leaving the board.
    int counter(int id);

    /// Infused abilities of the card, a bit per infusion id (`CardScripts.infusions()`).
    int infusions(int id);

    /// Whether the card is Infused: it carries infused abilities or added categories.
    boolean infused(int id);

    /// Whether the card has `category`, printed on it or added by an infusion ("a Cultist").
    boolean hasCategory(int id, String category);

    /// Categories added to the card by infusions, in the order they were first added in the match.
    List<String> addedCategories(int id);

    /// Order charges the card was given off the board; it gains them when it enters the board.
    int bankedCharges(int id);

    /// Statuses the card was given off the board (a Lock in the hand, Spying in the deck); it gains
    /// them when it enters the board.
    int pendingStatuses(int id);

    /// The cards this card remembers (instance ids, in order; a copy), kept wherever it goes.
    List<Integer> remembered(int id);

    /// Whether the card carries any board data (it must not off the board).
    boolean hasBoardData(int id);

    /// The row effect on `row` of `side`, if any.
    Optional<RowEffect> rowEffect(int side, Row row);

    /// Turns left of the row effect on `row` of `side`; 0 without one.
    int rowEffectTurns(int side, Row row);

    /// Whether the instance was a main card of its owner's starting deck (not spawned, not a
    /// leader ability or stratagem). Devotion and Assimilate read it.
    boolean fromStartingDeck(int id);

    /// Snapshot of one instance.
    CardInstance card(int id);

    int zoneSize(int side, Zone zone);

    /// Instance id at `index` of a zone (for a deck, `zoneSize - 1` is the top card).
    int cardAt(int side, Zone zone, int index);

    /// Copy of the instance ids in a zone, in zone order.
    int[] cards(int side, Zone zone);

    /// Total power of the units in one row.
    int rowScore(int side, Row row);

    /// Total power of the units on one side of the board.
    int score(int side);
}
