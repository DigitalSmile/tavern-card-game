package io.github.digitalsmile.gwent.tournament.lineup;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.util.Objects;

/// What a Character decides in a Series (game-flow 7.3, ADR 0166). Character Lineups are open, so it
/// bans the other entrant's strongest deck. Game-flow has it ban the player's deck with the best record
/// in its Dossier first; a Dossier keeps no record per deck yet, so the strength decides until it does.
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

    /// The deck `character` plays next of the decks it has `left`.
    public PredefinedDeck play(CharacterProfile character, Lineup left) {
        return left.find(character.deck().id())
                .orElseGet(() -> left.decks().stream().sorted(strengths.strongestFirst()).findFirst().orElseThrow());
    }
}
