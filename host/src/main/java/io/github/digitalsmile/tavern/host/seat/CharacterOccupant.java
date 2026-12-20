package io.github.digitalsmile.tavern.host.seat;

import io.github.digitalsmile.tavern.ai.agent.Agent;

import java.util.Objects;

/// A Character's Seat: the host asks `agent` on a copy of its state whenever the Seat is to act.
/// The agent sees no View; it samples what its player may not know (plan section 7).
public record CharacterOccupant(Agent agent) implements Occupant {

    public CharacterOccupant {
        Objects.requireNonNull(agent, "agent");
    }
}
