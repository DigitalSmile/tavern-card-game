package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Who the player's opponents in a Cup are (game-flow 7.3, custom Cups): "hand-picked, filled by Tier range
/// and faction, or random"; or who a multiplayer lobby gathered (ADR 0202).
public sealed interface FieldRule {

    /// The Characters the player chose, in their order.
    record HandPicked(List<CharacterProfile> characters) implements FieldRule {

        public HandPicked {
            characters = List.copyOf(characters);
        }
    }

    /// Drawn from the Characters of the Tiers in `tiers`, of `faction` when one is given.
    record ByTier(TierRange tiers, Optional<Faction> faction) implements FieldRule {

        public ByTier {
            Objects.requireNonNull(tiers, "tiers");
            Objects.requireNonNull(faction, "faction");
        }

        /// Any faction.
        public ByTier(TierRange tiers) {
            this(tiers, Optional.empty());
        }
    }

    /// Drawn from every Character.
    record Anyone() implements FieldRule {
    }

    /// The people and Characters a multiplayer lobby gathered (game-flow 7.5, ADR 0202): nobody is drawn.
    record Gathered() implements FieldRule {
    }
}
