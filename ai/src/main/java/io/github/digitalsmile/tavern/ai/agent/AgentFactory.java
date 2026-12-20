package io.github.digitalsmile.tavern.ai.agent;

import io.github.digitalsmile.tavern.rules.engine.Engine;

/// Makes the agent of one match: an AI [Tier], or a Character's Persona (ADR 0099).
@FunctionalInterface
public interface AgentFactory {

    /// A new agent for a match run by `engine`; `seed` reproduces its play.
    Agent create(Engine engine, long seed);
}
