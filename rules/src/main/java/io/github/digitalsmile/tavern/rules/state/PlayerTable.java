package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.hash.Hash64;

/// What one [GameState] keeps per player, one array slot (or list) per player: the leader and stratagem
/// with their instances and the leader's uses, passing, round wins and the scores of finished rounds, the
/// mulligans, the damage and boost their side took this turn, their Create offers, the cards they played
/// and gave Spying to, and the instance of their last rightmost play from the hand.
///
/// A [#copy()] clones every array and list and shares the immutable [CardDef]s.
final class PlayerTable {

    final CardDef[] leaders;
    final CardDef[] stratagems;
    final int[] leaderInstance;
    final int[] stratagemInstance;
    final int[] leaderUses;
    final int[] leaderUsedTurn;
    final boolean[] passed;
    final int[] roundWins;
    final int[] mulligansLeft;
    final boolean[] mulliganDone;
    final IntList[] mulliganBlacklist;
    /// Index `(round - 1) * PLAYERS + player`.
    final int[] roundScores;
    final int[] damageThisTurn;
    final int[] boostThisTurn;
    final int[] createOffers;
    final IntList[] plays;
    final int[] playsThisRound;
    final int[] rightmostPlay;
    final IntList[] spiedBy;

    /// A table before the match: no leader yet, `maxRounds` rounds to score.
    PlayerTable(int maxRounds) {
        leaders = new CardDef[GameState.PLAYERS];
        stratagems = new CardDef[GameState.PLAYERS];
        leaderInstance = new int[]{-1, -1};
        stratagemInstance = new int[]{-1, -1};
        leaderUses = new int[GameState.PLAYERS];
        leaderUsedTurn = new int[GameState.PLAYERS];
        passed = new boolean[GameState.PLAYERS];
        roundWins = new int[GameState.PLAYERS];
        mulligansLeft = new int[GameState.PLAYERS];
        mulliganDone = new boolean[GameState.PLAYERS];
        mulliganBlacklist = new IntList[]{new IntList(4), new IntList(4)};
        roundScores = new int[maxRounds * GameState.PLAYERS];
        damageThisTurn = new int[GameState.PLAYERS];
        boostThisTurn = new int[GameState.PLAYERS];
        createOffers = new int[]{GameState.DEFAULT_CREATE_OFFERS, GameState.DEFAULT_CREATE_OFFERS};
        plays = new IntList[]{new IntList(32), new IntList(32)};
        playsThisRound = new int[GameState.PLAYERS];
        rightmostPlay = new int[]{-1, -1};
        spiedBy = new IntList[]{new IntList(8), new IntList(8)};
    }

    private PlayerTable(PlayerTable other) {
        leaders = other.leaders.clone();
        stratagems = other.stratagems.clone();
        leaderInstance = other.leaderInstance.clone();
        stratagemInstance = other.stratagemInstance.clone();
        leaderUses = other.leaderUses.clone();
        leaderUsedTurn = other.leaderUsedTurn.clone();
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
    }

    /// Deep copy: see the class documentation.
    PlayerTable copy() {
        return new PlayerTable(this);
    }

    /// How often `player` played a card with `cardId`.
    int timesPlayed(int player, int cardId) {
        var list = plays[player];
        int count = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == cardId) {
                count++;
            }
        }
        return count;
    }

    /// Hashes each player's data in turn, then the round scores: the state's hash's part that is theirs. The
    /// Spying list is hashed sorted ([IntList#putSortedInto]).
    void hash(Hash64 h) {
        for (int p = 0; p < GameState.PLAYERS; p++) {
            h.putBoolean(passed[p]).putInt(roundWins[p]).putInt(mulligansLeft[p]).putBoolean(mulliganDone[p]);
            mulliganBlacklist[p].putInto(h);
            h.putInt(leaders[p].id()).putInt(stratagems[p].id()).putInt(leaderInstance[p]).putInt(stratagemInstance[p])
                    .putInt(leaderUses[p]).putInt(leaderUsedTurn[p]);
            h.putInt(damageThisTurn[p]).putInt(boostThisTurn[p]).putInt(createOffers[p]).putInt(playsThisRound[p])
                    .putInt(rightmostPlay[p]);
            spiedBy[p].putSortedInto(h);
            plays[p].putInto(h);
        }
        for (int score : roundScores) {
            h.putInt(score);
        }
    }
}
