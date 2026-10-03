package io.github.digitalsmile.gwent.rules.resolution;

/// One effect waiting in the [ResolutionQueue].
///
/// M1 has no effects; the effect engine of M2 implements this with immutable records
/// (damage, boost, spawn, …). Implementations must be immutable so that copying the queue is a
/// shallow copy, and must provide a stable hash (no identity or `Object.hashCode` dependence).
public interface QueuedEffect {

    /// Deterministic hash of the effect's data, mixed into the game state hash.
    long stableHash();
}
