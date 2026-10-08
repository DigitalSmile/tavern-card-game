package io.github.digitalsmile.gwent.profile;

import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.deck.SavedDecks;
import io.github.digitalsmile.gwent.profile.record.Record;
import io.github.digitalsmile.gwent.profile.save.SavedGame;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The player's profile (plan section 6, ADR 0075).
///
/// Since the shell of ADR 0096 a profile begins [#empty()]: the game no longer asks for a starter
/// deck before the menu, and decks outside free play arrive with Runs. A profile of ADR 0075 keeps
/// its starter, collection and decks; free play still offers them.
///
/// @param starter    the faction of the starter deck the profile began with, if it began with one
/// @param collection the cards owned
/// @param decks      the decks built from the collection
/// @param freePlay   the free-play decks, built from every implemented card
/// @param record     game-flow's Record: ladders, Ratings, Dossiers and settings (ADR 0100)
/// @param save       the unfinished Random game Save and exit kept, if any (ADR 0102)
public record Profile(Optional<Faction> starter, CardCollection collection, SavedDecks decks, SavedDecks freePlay,
                      Record record, Optional<SavedGame> save) {

    public Profile {
        Objects.requireNonNull(starter, "starter");
        Objects.requireNonNull(collection, "collection");
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(freePlay, "freePlay");
        Objects.requireNonNull(record, "record");
        Objects.requireNonNull(save, "save");
        if (collection.everything()) {
            throw new IllegalArgumentException("a profile owns its cards one by one");
        }
    }

    /// A new profile without cards or decks.
    public static Profile empty() {
        return new Profile(Optional.empty(), CardCollection.counting(List.of()), SavedDecks.EMPTY, SavedDecks.EMPTY,
                Record.EMPTY, Optional.empty());
    }

    /// A new profile with `starter`: its main cards make the collection, and it is the one deck.
    public static Profile starting(StarterDeck starter) {
        var list = starter.list();
        return new Profile(Optional.of(starter.faction()), CardCollection.counting(list.cardIds()),
                SavedDecks.of(new SavedDeck(starter.name(), list)), SavedDecks.EMPTY, Record.EMPTY,
                Optional.empty());
    }

    public Profile withCollection(CardCollection value) {
        return new Profile(starter, value, decks, freePlay, record, save);
    }

    public Profile withDecks(SavedDecks value) {
        return new Profile(starter, collection, value, freePlay, record, save);
    }

    public Profile withFreePlay(SavedDecks value) {
        return new Profile(starter, collection, decks, value, record, save);
    }

    public Profile withRecord(Record value) {
        return new Profile(starter, collection, decks, freePlay, value, save);
    }

    public Profile withSave(Optional<SavedGame> value) {
        return new Profile(starter, collection, decks, freePlay, record, value);
    }
}
