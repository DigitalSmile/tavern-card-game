package io.github.digitalsmile.tavern.tournament.series;

/// How a Series is played (game-flow glossary, 7.3): best of one, three or five Matches in Conquest, each
/// entrant registering a Lineup of `lineup` decks and banning `bans` of the other's. Conquest retires a
/// deck that wins a Match, so an entrant takes the Series by winning once with every deck the Bans left
/// it: the decks left must be the wins a best of `length` needs.
///
/// @param length the Matches the Series is the best of: 1, 3 or 5
/// @param lineup the decks each entrant registers, each of another Home faction
/// @param bans   the decks each entrant takes out of the other's Lineup before the first Match
public record SeriesFormat(int length, int lineup, int bans) {

    /// The Tavern Cup's: one Match, one deck.
    public static final SeriesFormat BO1 = new SeriesFormat(1, 1, 0);
    /// High Stakes': best of three, two decks, no Ban.
    public static final SeriesFormat BO3 = new SeriesFormat(3, 2, 0);
    /// The Masters': best of five, four decks, one Ban.
    public static final SeriesFormat BO5 = new SeriesFormat(5, 4, 1);
    /// The most decks a Lineup can hold: one per released faction.
    public static final int MAX_LINEUP = 5;

    public SeriesFormat {
        if (length != 1 && length != 3 && length != 5) {
            throw new IllegalArgumentException("a Series is the best of 1, 3 or 5 Matches, not " + length);
        }
        if (bans < 0 || lineup > MAX_LINEUP || lineup - bans != (length + 1) / 2) {
            throw new IllegalArgumentException("a best of " + length + " needs " + (length + 1) / 2
                    + " decks left after the Bans, not a Lineup of " + lineup + " less " + bans);
        }
    }

    /// The Matches an entrant must win: one with each deck the Bans leave it.
    public int wins() {
        return (length + 1) / 2;
    }

    /// The most Matches the Series plays: a drawn Match retires no deck and is played again, but no more
    /// than twice the Series' length in all (ADR 0166).
    public int maxMatches() {
        return 2 * length;
    }
}
