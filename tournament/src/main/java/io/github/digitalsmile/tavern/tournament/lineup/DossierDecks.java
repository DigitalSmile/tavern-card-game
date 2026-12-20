package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.DeckRecord;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Dossier's decks read as the deck pool's (ADR 0178): how the player did with a Predefined deck, and which
/// one the Character last saw, for its Bans and the Run hub (game-flow 7.3: "the next opponent with Tier,
/// Dossier and last known deck").
///
/// @param catalog the cards, which make a Predefined deck's list
/// @param decks   the deck pool
public record DossierDecks(CardCatalog catalog, DeckPool decks) {

    public DossierDecks {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(decks, "decks");
    }

    /// What a Character's Dossier says of the player before a Series.
    ///
    /// @param matches the Matches it recorded
    /// @param last    the deck it saw last, if it remembers decks
    /// @param known   the deck pool's deck that is, if it is one; empty for a deck of the player's own
    /// @param lineup  the player's Lineup decks it has seen, with how the player did, in the Lineup's order
    public record Notes(int matches, Optional<DeckList> last, Optional<PredefinedDeck> known, List<Seen> lineup) {

        public Notes {
            Objects.requireNonNull(last, "last");
            Objects.requireNonNull(known, "known");
            lineup = List.copyOf(lineup);
        }
    }

    /// A deck of the player's Lineup and how the player did with it.
    public record Seen(PredefinedDeck deck, DeckRecord record) {
    }

    /// The deck's list.
    public DeckList list(PredefinedDeck deck) {
        return DeckList.of(deck.deck(catalog));
    }

    /// How the player has done with `deck` in `dossier`.
    public DeckRecord record(Dossier dossier, PredefinedDeck deck) {
        return dossier.record(list(deck));
    }

    /// The deck pool's deck `dossier` saw last; empty when it saw none or a deck of the player's own.
    public Optional<PredefinedDeck> lastKnown(Dossier dossier) {
        return dossier.decklist().map(DeckRecord::key).flatMap(last -> decks.all().stream()
                .filter(deck -> DeckRecord.key(list(deck)).equals(last)).findFirst());
    }

    /// What `dossier` says before a Series in which the player registers `lineup`.
    public Notes notes(Dossier dossier, Lineup lineup) {
        var seen = lineup.decks().stream().map(deck -> new Seen(deck, record(dossier, deck)))
                .filter(found -> found.record().matches() > 0).toList();
        return new Notes(dossier.matches(), dossier.decklist(), lastKnown(dossier), seen);
    }
}
