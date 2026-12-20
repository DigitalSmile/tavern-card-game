package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.ai.tree.Recall;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;

import java.util.Objects;

/// Who sits across the table from the player: an AI tier (ADR 0043), or a Character of the roster
/// (ADR 0099) thinking with the search (ADR 0103).
public sealed interface Opponent {

    /// The opponent's agents, one per match.
    AgentFactory agents();

    /// The same play style for the player's Seat, with an independent Dossier.
    default AgentFactory standInAgents() {
        return switch (this) {
            case OfTier tier -> tier.agents();
            case OfCharacter(var character, var _, double effort) ->
                    new OfCharacter(character, Dossier.EMPTY, effort).agents();
        };
    }

    /// What the log calls it.
    String describe();

    /// The opponent of `tier`.
    static Opponent of(Tier tier) {
        return new OfTier(tier);
    }

    /// This opponent thinking `effort` times as long (ADR 0103): a Character's iterations; a tier is
    /// the same.
    default Opponent thinking(double effort) {
        return this;
    }

    /// The Character `character`, knowing nothing of the player.
    static Opponent of(CharacterProfile character) {
        return new OfCharacter(character, Dossier.EMPTY, 1);
    }

    /// The Character `character`, knowing what its Dossier `known` holds (ADR 0101).
    static Opponent of(CharacterProfile character, Dossier known) {
        return new OfCharacter(character, known, 1);
    }

    /// A plain AI of `tier`: random moves, tier 1's lookahead, or the plain search.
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

    /// A Character, playing by its Profile with what it knows of the player: its search keeps to its
    /// time cap by the system clock, and ponders while the player thinks (ADR 0106).
    ///
    /// @param effort the factor on its iterations
    record OfCharacter(CharacterProfile character, Dossier known, double effort) implements Opponent {

        public OfCharacter {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(known, "known");
            if (!(effort > 0)) {
                throw new IllegalArgumentException("effort must be positive: " + effort);
            }
        }

        @Override
        public AgentFactory agents() {
            return (engine, seed) -> character.agent(engine, seed, known, effort, System::nanoTime, Recall.PONDER);
        }

        @Override
        public Opponent thinking(double factor) {
            return new OfCharacter(character, known, effort * factor);
        }

        @Override
        public String describe() {
            return character.id() + " (" + character.tier() + ")";
        }
    }
}
