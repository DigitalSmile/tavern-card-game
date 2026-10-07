package io.github.digitalsmile.gwent.host.seat;

/// Who sits at a [Seat] (game-flow section 8: the Seat adapters).
///
/// A [CharacterOccupant] is an AI the host runs on its own state, as the plan keeps it: the agent
/// hides what its player may not know itself (the `Determinizer`). Everyone else is a
/// [PlayerOccupant], who sees only Views and acts with Intents in View aliases: the local player
/// and, from M13, a remote one.
public sealed interface Occupant permits CharacterOccupant, PlayerOccupant {
}
