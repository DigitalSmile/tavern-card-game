package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.Objects;
import java.util.Optional;

/// A card of the deck builder's grid (ADR 0075).
///
/// @param card    the card
/// @param owned   copies the player may put in a deck: the owned ones, capped by the rule's copy limit
/// @param inDeck  copies the draft holds
/// @param refusal why it cannot be added now; empty when it can
public record ShelfCard(CardDef card, int owned, int inDeck, Optional<Refusal> refusal) {

    public ShelfCard {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(refusal, "refusal");
    }

    public boolean addable() {
        return refusal.isEmpty();
    }
}
