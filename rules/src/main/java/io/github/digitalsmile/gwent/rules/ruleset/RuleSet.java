package io.github.digitalsmile.gwent.rules.ruleset;

import io.github.digitalsmile.gwent.rules.card.CardColor;

/// All constants of a match (plan section 3), verified against the current client in M0.
///
/// The engine and the deck validator read every number from here; nothing is hard-coded elsewhere.
/// The two rows per side (Melee, Ranged) are structural and modelled by
/// the `Row` enum of the state package, not by a constant.
///
/// @param roundsToWin                   round wins needed to take the match (best of three: 2)
/// @param maxRounds                     rounds after which the match ends regardless of wins
/// @param rowLimit                      cards per row
/// @param handLimit                     cards in hand; draws beyond it are skipped
/// @param initialDraw                   cards drawn by each player before round 1
/// @param roundDraw                     cards drawn by each player before rounds 2 and 3
/// @param firstPlayerMulligansRound1    mulligans of the player who starts round 1 (coin flip winner)
/// @param secondPlayerMulligansRound1   mulligans of the other player in round 1
/// @param laterRoundMulligans           mulligans of each player in rounds 2 and 3
/// @param extraMulligansPerSkippedDraw  extra mulligans per round-start card not drawn due to the hand limit
/// @param tieGivesBothRoundWin          whether a tied round counts as a win for both players
/// @param minDeckSize                   minimum number of cards in a deck (leader and stratagem excluded)
/// @param minUnits                      minimum number of unit cards in a deck
/// @param baseProvisions                provision limit before the leader bonus
/// @param maxBronzeCopies               copies allowed of one bronze card
/// @param maxGoldCopies                 copies allowed of one gold card
/// @param stratagemsPerDeck             stratagems a deck carries
public record RuleSet(
        int roundsToWin,
        int maxRounds,
        int rowLimit,
        int handLimit,
        int initialDraw,
        int roundDraw,
        int firstPlayerMulligansRound1,
        int secondPlayerMulligansRound1,
        int laterRoundMulligans,
        int extraMulligansPerSkippedDraw,
        boolean tieGivesBothRoundWin,
        int minDeckSize,
        int minUnits,
        int baseProvisions,
        int maxBronzeCopies,
        int maxGoldCopies,
        int stratagemsPerDeck) {

    /// The ruleset of the standalone game as of content update 11.10 (plan section 3).
    public static final RuleSet STANDARD = new RuleSet(
            2, 3,
            9, 10,
            10, 3,
            3, 2, 2, 1,
            true,
            25, 13, 150,
            2, 1, 1);

    public RuleSet {
        if (roundsToWin < 1 || maxRounds < roundsToWin) {
            throw new IllegalArgumentException("need 1 <= roundsToWin <= maxRounds");
        }
        if (rowLimit < 1 || handLimit < 1) {
            throw new IllegalArgumentException("row and hand limits must be positive");
        }
        if (initialDraw < 0 || roundDraw < 0 || firstPlayerMulligansRound1 < 0
                || secondPlayerMulligansRound1 < 0 || laterRoundMulligans < 0 || extraMulligansPerSkippedDraw < 0) {
            throw new IllegalArgumentException("draw and mulligan counts must not be negative");
        }
        if (minDeckSize < 0 || minUnits < 0 || baseProvisions < 0
                || maxBronzeCopies < 1 || maxGoldCopies < 1 || stratagemsPerDeck < 0) {
            throw new IllegalArgumentException("invalid deck building constants");
        }
    }

    /// Copies of one card allowed in a deck; leader abilities count like gold cards.
    public int maxCopies(CardColor color) {
        return switch (color) {
            case BRONZE -> maxBronzeCopies;
            case GOLD, LEADER -> maxGoldCopies;
        };
    }

    /// Mulligans a player gets at the start of a round.
    ///
    /// @param round          round number, starting at 1
    /// @param roundStarter   whether the player starts the round (in round 1: won the coin flip)
    /// @param skippedDraws   round-start cards the player did not draw because the hand was full
    public int mulligans(int round, boolean roundStarter, int skippedDraws) {
        if (round == 1) {
            return roundStarter ? firstPlayerMulligansRound1 : secondPlayerMulligansRound1;
        }
        return laterRoundMulligans + extraMulligansPerSkippedDraw * skippedDraws;
    }
}
