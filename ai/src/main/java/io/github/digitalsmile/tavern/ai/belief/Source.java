package io.github.digitalsmile.tavern.ai.belief;

/// Where a belief takes the opponent's unknown cards from (game-flow 2.3, by Tier).
public enum Source {
    /// The Home faction's decks, all of them at once: T1, "Home faction only".
    FACTION,
    /// The deck of the faction that best explains the leader and the cards seen: T2 and T3.
    ARCHETYPE,
    /// The list the Dossier remembers, while the opponent plays its faction; the archetype otherwise:
    /// T4, "exact list once the Dossier has it".
    REMEMBERED,
    /// What is really left: T5's mirror, and tier 1's sampling.
    EXACT
}
