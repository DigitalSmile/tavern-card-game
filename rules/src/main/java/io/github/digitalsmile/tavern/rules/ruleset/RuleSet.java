package io.github.digitalsmile.tavern.rules.ruleset;

import io.github.digitalsmile.tavern.rules.card.CardColor;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/// All constants of a match (plan section 3), verified against the current client.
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
/// @param variants                      rule details switched to what the client research suggests
///                                      ([RuleVariant], ADR 0036); none in [#STANDARD]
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
        int stratagemsPerDeck,
        Set<RuleVariant> variants) {

    /// The ruleset of the standalone game as of content update 11.10 (plan section 3).
    public static final RuleSet STANDARD = new RuleSet(
            2, 3,
            9, 10,
            10, 3,
            3, 2, 2, 1,
            true,
            25, 13, 150,
            2, 1, 1);

    /// A ruleset without variants.
    public RuleSet(int roundsToWin, int maxRounds, int rowLimit, int handLimit, int initialDraw, int roundDraw,
                   int firstPlayerMulligansRound1, int secondPlayerMulligansRound1, int laterRoundMulligans,
                   int extraMulligansPerSkippedDraw, boolean tieGivesBothRoundWin, int minDeckSize, int minUnits,
                   int baseProvisions, int maxBronzeCopies, int maxGoldCopies, int stratagemsPerDeck) {
        this(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw, firstPlayerMulligansRound1,
                secondPlayerMulligansRound1, laterRoundMulligans, extraMulligansPerSkippedDraw, tieGivesBothRoundWin,
                minDeckSize, minUnits, baseProvisions, maxBronzeCopies, maxGoldCopies, stratagemsPerDeck,
                Set.of());
    }

    public RuleSet {
        variants = variants.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(Objects.requireNonNull(variants)));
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

    /// Whether `variant` is switched on.
    public boolean has(RuleVariant variant) {
        return variants.contains(variant);
    }

    /// This ruleset with `added` switched on as well.
    public RuleSet with(RuleVariant... added) {
        var all = EnumSet.noneOf(RuleVariant.class);
        all.addAll(variants);
        all.addAll(Arrays.asList(added));
        return withVariants(all);
    }

    /// This ruleset with `roundsToWin` in place of its own (likewise every `withX` below: the other
    /// components are kept, and the result is checked like any ruleset).
    public RuleSet withRoundsToWin(int roundsToWin) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withMaxRounds(int maxRounds) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withRowLimit(int rowLimit) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withHandLimit(int handLimit) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withInitialDraw(int initialDraw) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withRoundDraw(int roundDraw) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withFirstPlayerMulligansRound1(int firstPlayerMulligansRound1) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withSecondPlayerMulligansRound1(int secondPlayerMulligansRound1) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withLaterRoundMulligans(int laterRoundMulligans) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withExtraMulligansPerSkippedDraw(int extraMulligansPerSkippedDraw) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withTieGivesBothRoundWin(boolean tieGivesBothRoundWin) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withMinDeckSize(int minDeckSize) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withMinUnits(int minUnits) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withBaseProvisions(int baseProvisions) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withMaxBronzeCopies(int maxBronzeCopies) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withMaxGoldCopies(int maxGoldCopies) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    public RuleSet withStratagemsPerDeck(int stratagemsPerDeck) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
    }

    /// This ruleset with exactly `variants` switched on (see [#with] to add some).
    public RuleSet withVariants(Set<RuleVariant> variants) {
        return new RuleSet(roundsToWin, maxRounds, rowLimit, handLimit, initialDraw, roundDraw,
                firstPlayerMulligansRound1, secondPlayerMulligansRound1, laterRoundMulligans,
                extraMulligansPerSkippedDraw, tieGivesBothRoundWin, minDeckSize, minUnits, baseProvisions,
                maxBronzeCopies, maxGoldCopies, stratagemsPerDeck, variants);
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
