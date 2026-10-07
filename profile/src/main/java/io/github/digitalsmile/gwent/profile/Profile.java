package io.github.digitalsmile.gwent.profile;

import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.deck.SavedDecks;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.Objects;

/// The player's profile (plan section 6, ADR 0075).
///
/// @param starter    the faction of the starter deck the profile began with
/// @param collection the cards owned
/// @param decks      the decks built from the collection; the selected one is played
/// @param freePlay   the free-play decks, built from every implemented card
public record Profile(Faction starter, CardCollection collection, SavedDecks decks, SavedDecks freePlay) {

    public Profile {
        Objects.requireNonNull(starter, "starter");
        Objects.requireNonNull(collection, "collection");
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(freePlay, "freePlay");
        if (collection.everything()) {
            throw new IllegalArgumentException("a profile owns its cards one by one");
        }
    }

    /// A new profile with `starter`: its main cards make the collection, and it is the one deck.
    public static Profile starting(StarterDeck starter) {
        var list = starter.list();
        return new Profile(starter.faction(), CardCollection.counting(list.cardIds()),
                SavedDecks.of(new SavedDeck(starter.name(), list)), SavedDecks.EMPTY);
    }

    public Profile withCollection(CardCollection value) {
        return new Profile(starter, value, decks, freePlay);
    }

    public Profile withDecks(SavedDecks value) {
        return new Profile(starter, collection, value, freePlay);
    }

    public Profile withFreePlay(SavedDecks value) {
        return new Profile(starter, collection, decks, value);
    }
}
