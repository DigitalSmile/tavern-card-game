package io.github.digitalsmile.tavern.net.lobby;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;

import java.util.Objects;

/// A Character the host adds to a multiplayer Cup (game-flow 7.5: "Added by name or by Tier, any number up to
/// the field size"; ADR 0202). The host resolves a Tier to one of its Characters with the game's seed when the
/// game starts.
public sealed interface CharacterPick {

    /// The Character `id` of the roster.
    record Named(String id) implements CharacterPick {

        public Named {
            Objects.requireNonNull(id, "id");
        }
    }

    /// A Character of `tier` not picked otherwise.
    record OfTier(StrengthTier tier) implements CharacterPick {

        public OfTier {
            Objects.requireNonNull(tier, "tier");
        }
    }
}
