package io.github.digitalsmile.tavern.roster.build.search;

/// How hard the Deck builder's search pass and tech slots test their swaps (game-flow 3.3, ADR 0187).
///
/// @param matches    the Matches each deck plays: game-flow's "30–50 headless Matches", at its low end
/// @param margin     how much a swap must raise the win rate to be kept
/// @param iterations the reduced Budget every player of a trial thinks with
/// @param gauntlet   the Characters of the same and adjacent Tiers a deck is tested against
/// @param tech       the swaps tried for each tech slot
public record SearchSettings(int matches, double margin, int iterations, int gauntlet, int tech) {

    /// The game's: 30 Matches, kept at 10 points of win rate (3 Matches in 30), 20 iterations, a gauntlet of
    /// six, twelve swaps a tech slot.
    public static final SearchSettings STANDARD = new SearchSettings(30, 0.10, 20, 6, 12);

    /// No search: every Tier keeps its greedy pass.
    public static final SearchSettings OFF = new SearchSettings(0, 0, 1, 1, 0);

    public SearchSettings {
        if (matches < 0 || iterations < 1 || gauntlet < 1 || tech < 0) {
            throw new IllegalArgumentException("bad search settings: " + matches + " matches, " + iterations
                    + " iterations, a gauntlet of " + gauntlet + ", " + tech + " tech swaps");
        }
        if (!(margin >= 0)) {
            throw new IllegalArgumentException("margin must not be negative: " + margin);
        }
    }

    /// Whether decks are searched at all.
    public boolean on() {
        return matches > 0;
    }
}
