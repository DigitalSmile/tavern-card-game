package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.hash.Hash64;

/// Where one [GameState]'s match stands: the phase, round and turn, what the active player did this turn
/// (a card played, an Order or the leader used, the turn ending), who acts, won the coin flip and started
/// the round, the result once it is over, and the turn's log: the cards whose Order was used and each
/// side's Patience growth.
///
/// A [#copy()] copies the turn's log; the rest are values.
final class TurnState {

    Phase phase;
    int round;
    int turn;
    boolean cardPlayed;
    boolean orderUsed;
    boolean endingTurn;
    int activePlayer;
    int firstPlayer;
    int roundStarter;
    Outcome result;
    final IntList ordersThisTurn;
    final int[] patienceGrowth;

    /// The match in [Phase#SETUP]: nobody to act yet.
    TurnState() {
        phase = Phase.SETUP;
        activePlayer = -1;
        firstPlayer = -1;
        roundStarter = -1;
        ordersThisTurn = new IntList(8);
        patienceGrowth = new int[GameState.PLAYERS];
    }

    private TurnState(TurnState other) {
        phase = other.phase;
        round = other.round;
        turn = other.turn;
        cardPlayed = other.cardPlayed;
        orderUsed = other.orderUsed;
        endingTurn = other.endingTurn;
        activePlayer = other.activePlayer;
        firstPlayer = other.firstPlayer;
        roundStarter = other.roundStarter;
        result = other.result;
        ordersThisTurn = new IntList(other.ordersThisTurn);
        patienceGrowth = other.patienceGrowth.clone();
    }

    /// Deep copy: see the class documentation.
    TurnState copy() {
        return new TurnState(this);
    }

    /// Hashes the phase, round, turn, the turn's flags, who acts, won the coin flip and started the round: the
    /// first part of the state's hash that is theirs.
    void hashFlow(Hash64 h) {
        h.putInt(phase.ordinal()).putInt(round).putInt(turn).putBoolean(cardPlayed).putBoolean(orderUsed)
                .putBoolean(endingTurn).putInt(activePlayer).putInt(firstPlayer).putInt(roundStarter);
    }

    /// Hashes the result's ordinal, -1 while the match runs: the second part.
    void hashResult(Hash64 h) {
        h.putInt(result == null ? -1 : result.ordinal());
    }

    /// Hashes the turn's log: the Orders used, sorted ([IntList#putSortedInto]), then each side's Patience
    /// growth that is not 0, after its side: the third part.
    void hashTurnLog(Hash64 h) {
        ordersThisTurn.putSortedInto(h);
        for (int p = 0; p < GameState.PLAYERS; p++) {
            if (patienceGrowth[p] != 0) {
                h.putInt(p).putInt(patienceGrowth[p]);
            }
        }
    }
}
