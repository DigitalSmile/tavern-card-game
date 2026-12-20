package io.github.digitalsmile.tavern.tournament.series;

import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/// The decks an entrant registers for a Series (game-flow glossary): each of another Home faction.
///
/// @param decks the decks, in the entrant's order
public record Lineup(List<PredefinedDeck> decks) {

    public Lineup {
        decks = List.copyOf(decks);
        if (decks.isEmpty()) {
            throw new IllegalArgumentException("a Lineup holds at least one deck");
        }
        var factions = new HashSet<>();
        for (var deck : decks) {
            if (!factions.add(deck.faction())) {
                throw new IllegalArgumentException("two decks of " + deck.faction() + " in one Lineup");
            }
        }
    }

    /// A Lineup of one deck.
    public static Lineup of(PredefinedDeck deck) {
        return new Lineup(List.of(deck));
    }

    /// The deck `id`, if the Lineup holds it.
    public Optional<PredefinedDeck> find(String id) {
        return decks.stream().filter(deck -> deck.id().equals(id)).findFirst();
    }

    /// The Lineup without the deck `id`.
    ///
    /// @throws IllegalArgumentException when it does not hold that deck, or it is the last one
    public Lineup without(String id) {
        if (find(id).isEmpty()) {
            throw new IllegalArgumentException("no deck " + id + " in the Lineup");
        }
        return new Lineup(decks.stream().filter(deck -> !deck.id().equals(id)).toList());
    }

    public int size() {
        return decks.size();
    }
}
