package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.AgentFactory;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;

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

    /// The Character `character`, knowing nothing of the player.
    static Opponent of(CharacterProfile character) {
        return new OfCharacter(character, Dossier.EMPTY);
    }

    /// The Character `character`, knowing what its Dossier `known` holds (ADR 0101).
    static Opponent of(CharacterProfile character, Dossier known) {
        return new OfCharacter(character, known);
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

    /// A Character, playing by its Profile on tier 1 with what it knows of the player.
    record OfCharacter(CharacterProfile character, Dossier known) implements Opponent {

        public OfCharacter {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(known, "known");
        }

        @Override
        public AgentFactory agents() {
            return (engine, seed) -> character.agent(engine, seed, known);
        }

        @Override
        public String describe() {
            return character.id() + " (" + character.tier() + ")";
        }
    }
}
