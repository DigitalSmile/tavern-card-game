package io.github.digitalsmile.tavern.roster.dossier;

import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.List;

/// How the player has done with one deck against a Character (game-flow 7.3: "the player deck with the best
/// record in its Dossier", ADR 0178): the Matches it has seen the deck in, and the ones the player won. A
/// drawn Match counts, not as a win.
///
/// @param matches the Matches
/// @param wins    the ones the player won
public record DeckRecord(int matches, int wins) {

    /// No Match seen.
    public static final DeckRecord EMPTY = new DeckRecord(0, 0);

    public DeckRecord {
        if (matches < 0 || wins < 0 || wins > matches) {
            throw new IllegalArgumentException(wins + " wins of " + matches + " matches");
        }
    }

    /// This record and one more Match.
    public DeckRecord add(boolean won) {
        return new DeckRecord(matches + 1, wins + (won ? 1 : 0));
    }

    /// The share of the Matches the player won; 0 with none.
    public double rate() {
        return matches == 0 ? 0 : (double) wins / matches;
    }

    /// How a Dossier knows a deck: its cards in id order, so the order a deck was dealt in does not matter.
    public static DeckList key(DeckList deck) {
        return new DeckList(deck.leaderId(), deck.stratagemId(), deck.cardIds().stream().sorted().toList());
    }

    /// The key of the deck of `leader`, `stratagem` and `cards`.
    static DeckList key(int leader, int stratagem, List<Integer> cards) {
        return key(new DeckList(leader, stratagem, cards));
    }
}
