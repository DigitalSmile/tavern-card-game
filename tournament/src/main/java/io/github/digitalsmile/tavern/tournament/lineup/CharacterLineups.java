package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;

/// A Character's Lineup in Classic (game-flow 7.3: "the Character's own deck, then other Predefined decks",
/// ADR 0166): its own deck first, then from each other faction the deck nearest its own in strength, the
/// nearest first, so a Lineup of several decks plays about as strong as the Character's own. Ties go by the
/// pool's order. The same Character gets the same Lineup in every Cup.
///
/// @param decks     the deck pool
/// @param strengths the decks' strengths
public record CharacterLineups(DeckPool decks, DeckStrengths strengths) implements LineupSource {

    public CharacterLineups {
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(strengths, "strengths");
    }

    /// The game's.
    public static CharacterLineups standard() {
        return new CharacterLineups(DeckPool.standard(), DeckStrengths.standard());
    }

    /// `character`'s Lineup of `size` decks.
    ///
    /// @throws IllegalArgumentException when the pool has fewer factions than that
    @Override
    public Lineup of(CharacterProfile character, int size) {
        var own = character.deck();
        int strength = strengths.of(own);
        var pool = decks.all();
        var others = new ArrayList<>(pool.stream().filter(deck -> deck.faction() != own.faction()).toList());
        others.sort(Comparator.<PredefinedDeck>comparingInt(deck -> Math.abs(strengths.of(deck) - strength))
                .thenComparingInt(pool::indexOf));
        var lineup = new ArrayList<PredefinedDeck>();
        lineup.add(own);
        var factions = new HashSet<>();
        factions.add(own.faction());
        for (var deck : others) {
            if (lineup.size() == size) {
                break;
            }
            if (factions.add(deck.faction())) {
                lineup.add(deck);
            }
        }
        if (lineup.size() < size) {
            throw new IllegalArgumentException("the pool has " + lineup.size() + " factions, not " + size);
        }
        return new Lineup(lineup);
    }
}
