package io.github.digitalsmile.gwent.tournament.lineup;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

/// Where a Character's Lineup for a Cup comes from (ADR 0183): its Predefined decks in Classic
/// ([CharacterLineups]), those decks rebuilt from its Collection in a Modern Run ([ModernLineups]).
@FunctionalInterface
public interface LineupSource {

    /// `character`'s Lineup of `size` decks.
    Lineup of(CharacterProfile character, int size);
}
