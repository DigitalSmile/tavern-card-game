package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.DeckRecord;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.util.Comparator;
import java.util.Objects;
import java.util.function.Function;

/// What a Character decides in a Series (game-flow 7.3, ADR 0166). Character Lineups are open, so it
/// bans the other entrant's strongest deck. Against the player it bans "the player deck with the best record
/// in its Dossier" (ADR 0178): the best share of wins, then the most wins, among the decks the player has won
/// with; the strength decides when the Dossier holds no win with any of them.
/// For each Match it plays its own deck while that is left, then its strongest deck left.
///
/// @param strengths the decks' strengths
public record CharacterChoices(DeckStrengths strengths) {

    public CharacterChoices {
        Objects.requireNonNull(strengths, "strengths");
    }

    /// The deck of `opposing` to ban: its strongest, the first in its order on a tie.
    public PredefinedDeck ban(Lineup opposing) {
        return opposing.decks().stream().sorted(strengths.strongestFirst()).findFirst().orElseThrow();
    }

    /// The deck of the player's `opposing` to ban, `records` saying how the player did with each in the
    /// Character's Dossier: the best record among those won with, else the strongest.
    public PredefinedDeck ban(Lineup opposing, Function<PredefinedDeck, DeckRecord> records) {
        Comparator<PredefinedDeck> best = Comparator.comparingDouble(deck -> -records.apply(deck).rate());
        return opposing.decks().stream().filter(deck -> records.apply(deck).wins() > 0)
                .sorted(best.thenComparing(deck -> -records.apply(deck).wins()).thenComparing(strengths.strongestFirst()))
                .findFirst().orElseGet(() -> ban(opposing));
    }

    /// The deck `character` plays next of the decks it has `left`.
    public PredefinedDeck play(CharacterProfile character, Lineup left) {
        return left.find(character.deck().id())
                .orElseGet(() -> left.decks().stream().sorted(strengths.strongestFirst()).findFirst().orElseThrow());
    }
}
