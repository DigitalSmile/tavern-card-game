package io.github.digitalsmile.tavern.ai.eval;

/// Weights of the tier 1 position evaluation (plan section 7: point swing, engine value, card
/// advantage). All values are in points of board power.
///
/// The last four are the Values of a Character (ADR 0099, ADR 0105): at their defaults (1, 1, 0, 0)
/// the evaluation is tier 1's of ADR 0009.
///
/// @param card     a card in hand: what an average card is expected to be worth when played
/// @param roundWin a round won (only used when a line ends the round)
/// @param armor    one point of armor
/// @param shield   a Shield
/// @param vitality one point of Vitality per counter point; Bleeding counts negative
/// @param charge   one usable Order or leader charge, not Locked; keep it below what a typical
///                 order does, or the search never spends charges (the board is cleared at round end)
/// @param tempo    one point of score difference on the board now
/// @param hazard   one point of damage the row effects on a side's rows are still expected to deal
/// @param hold     one provision point of a card kept in the own hand while the match has a later
///                 round to keep it for: value held for the last round
/// @param answer   one removal card kept in the own hand, on top of [#card] (ADR 0105: a Character's
///                 `answers`); negative spends removal early, never below `-card`
public record Weights(double card, double roundWin, double armor, double shield, double vitality, double charge,
                      double tempo, double hazard, double hold, double answer) {

    /// Defaults tuned on the scripted demo decks (docs/adr/0009).
    public static final Weights DEFAULT = new Weights(8, 60, 0.5, 3, 1, 0.5);

    public Weights {
        if (card < 0 || roundWin < 0 || armor < 0 || shield < 0 || vitality < 0 || charge < 0 || tempo < 0
                || hazard < 0 || hold < 0) {
            throw new IllegalArgumentException("weights must not be negative");
        }
        if (!(answer >= -card)) {
            throw new IllegalArgumentException("a removal card is worth no less than nothing: " + answer);
        }
    }

    /// Weights without a removal term.
    public Weights(double card, double roundWin, double armor, double shield, double vitality, double charge,
                   double tempo, double hazard, double hold) {
        this(card, roundWin, armor, shield, vitality, charge, tempo, hazard, hold, 0);
    }

    /// Tier 1's weights: the board now counts once, row effects in full, and nothing is held back.
    public Weights(double card, double roundWin, double armor, double shield, double vitality, double charge) {
        this(card, roundWin, armor, shield, vitality, charge, 1, 1, 0, 0);
    }
}
