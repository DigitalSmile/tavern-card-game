package io.github.digitalsmile.tavern.cards.pool;

import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.List;
import java.util.Objects;

/// A card of the catalog: the rules definition plus metadata the rules never look at.
///
/// @param set        expansion name
/// @param token      created by other cards; never collected, rewarded or deck-built
/// @param hasAbility whether the card has ability text
/// @param audioId    voice set id of the dump
/// @param related    cards this card creates or refers to
public record PoolEntry(CardDef def, String set, boolean token, boolean hasAbility, int audioId, List<Integer> related) {

    public PoolEntry {
        Objects.requireNonNull(def, "def");
        related = List.copyOf(related);
    }

    /// May appear in decks, rewards and the deck builder (plan section 5, "Coverage gating").
    public boolean collectible() {
        return def.implemented() && !token;
    }
}
