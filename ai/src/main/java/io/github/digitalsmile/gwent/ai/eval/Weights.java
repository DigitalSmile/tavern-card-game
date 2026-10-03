package io.github.digitalsmile.gwent.ai.eval;

/// Weights of the tier 1 position evaluation (plan section 7: point swing, engine value, card
/// advantage). All values are in points of board power.
///
/// @param card     a card in hand: what an average card is expected to be worth when played
/// @param roundWin a round won (only used when a line ends the round)
/// @param armor    one point of armor
/// @param shield   a Shield
/// @param vitality one point of Vitality per counter point; Bleeding counts negative
/// @param charge   one usable Order or leader charge, not Locked; keep it below what a typical
///                 order does, or the search never spends charges (the board is cleared at round end)
public record Weights(double card, double roundWin, double armor, double shield, double vitality, double charge) {

    /// Defaults tuned on the scripted demo decks (docs/adr/0009).
    public static final Weights DEFAULT = new Weights(8, 60, 0.5, 3, 1, 0.5);

    public Weights {
        if (card < 0 || roundWin < 0 || armor < 0 || shield < 0 || vitality < 0 || charge < 0) {
            throw new IllegalArgumentException("weights must not be negative");
        }
    }
}
