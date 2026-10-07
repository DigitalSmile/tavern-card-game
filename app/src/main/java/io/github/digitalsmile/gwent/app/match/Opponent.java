package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.AgentFactory;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;

import java.util.Objects;

/// Who sits across the table from the player: an AI tier (ADR 0043), or a Character of the roster
/// on tier 1 (ADR 0099).
public sealed interface Opponent {

    /// The opponent's agents, one per match.
    AgentFactory agents();

    /// What the log calls it.
    String describe();

    /// The opponent of `tier`.
    static Opponent of(Tier tier) {
        return new OfTier(tier);
    }

    /// The Character `character`.
    static Opponent of(CharacterProfile character) {
        return new OfCharacter(character);
    }

    /// A plain AI of `tier`: random moves, or tier 1's lookahead.
    record OfTier(Tier tier) implements Opponent {

        public OfTier {
            Objects.requireNonNull(tier, "tier");
        }

        @Override
        public AgentFactory agents() {
            return tier;
        }

        @Override
        public String describe() {
            return "tier " + tier.number();
        }
    }

    /// A Character, playing by its Profile on tier 1.
    record OfCharacter(CharacterProfile character) implements Opponent {

        public OfCharacter {
            Objects.requireNonNull(character, "character");
        }

        @Override
        public AgentFactory agents() {
            return character::agent;
        }

        @Override
        public String describe() {
            return character.id() + " (" + character.tier() + ")";
        }
    }
}
