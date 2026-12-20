package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

/// Where a Character's Lineup for a Cup comes from (ADR 0183): its Predefined decks in Classic
/// ([CharacterLineups]), those decks rebuilt from its Collection in a Modern Run ([ModernLineups]).
@FunctionalInterface
public interface LineupSource {

    /// `character`'s Lineup of `size` decks.
    Lineup of(CharacterProfile character, int size);

    /// `character`'s Lineup of `size` decks against the player its Dossier `known` describes (ADR 0187: a T4's
    /// tech slots); the Lineup of [#of] where the decks do not change for the player.
    default Lineup against(CharacterProfile character, int size, Dossier known) {
        return of(character, size);
    }
}
