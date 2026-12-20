package io.github.digitalsmile.tavern.tournament.stake;

import java.util.List;

/// The cards an entrant puts at risk (game-flow 4.3): one Unbound card of the band, or two of the band below
/// standing in for it (trade up). Paid into a Cup's Pot the same way.
///
/// @param cards the card ids, one or two
public record Stake(List<Integer> cards) {

    public Stake {
        cards = List.copyOf(cards);
        if (cards.isEmpty() || cards.size() > 2) {
            throw new IllegalArgumentException("a Stake is one card or two, not " + cards.size());
        }
    }

    /// One card.
    public static Stake of(int card) {
        return new Stake(List.of(card));
    }

    /// Two cards of the band below.
    public static Stake tradeUp(int one, int two) {
        return new Stake(List.of(one, two));
    }

    /// Whether it is two cards of the band below.
    public boolean tradedUp() {
        return cards.size() == 2;
    }
}
