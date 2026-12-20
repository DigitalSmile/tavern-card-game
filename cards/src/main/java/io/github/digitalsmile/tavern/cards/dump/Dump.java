package io.github.digitalsmile.tavern.cards.dump;

import java.util.List;
import java.util.Optional;

/// The parsed the card database dump.
///
/// @param gameVersion the game version the API answered for, e.g. `14.4.0`
/// @param cards       cards in source order
public record Dump(String gameVersion, List<DumpCard> cards) {

    public Dump {
        cards = List.copyOf(cards);
    }

    public Optional<DumpCard> card(int cardId) {
        return cards.stream().filter(c -> c.cardId() == cardId).findFirst();
    }
}
