package io.github.digitalsmile.tavern.tournament.play;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.engine.Engine;

import java.util.Objects;
import java.util.function.LongSupplier;

/// Who plays a Character's Seat in a Match of a Series: the agent made for the Character on its deck of the
/// Match, in its Seat, from the agent's seed ([MatchSeeds#agent]). The game's are [#characters]: each
/// Character plays itself. A test gives the Characters agents of its own.
@FunctionalInterface
public interface SeatAgents {

    /// The agent of `character`, which holds its deck of the Match, in `seat`, seeded `seed`.
    Agent agent(CharacterProfile character, long seed, Seat seat);

    /// Each Character plays itself: its Values, Signature rules and Flaws, with no Dossier, its iterations
    /// times `effort` (1 as in a match against the player).
    ///
    /// @param clock the clock the search keeps its time cap by; null for none (tests)
    /// @throws IllegalArgumentException when `effort` is not positive
    static SeatAgents characters(Engine engine, double effort, LongSupplier clock) {
        Objects.requireNonNull(engine, "engine");
        if (!(effort > 0)) {
            throw new IllegalArgumentException("effort must be positive: " + effort);
        }
        return (character, seed, _) -> character.agent(engine, seed, Dossier.EMPTY, effort, clock);
    }
}
