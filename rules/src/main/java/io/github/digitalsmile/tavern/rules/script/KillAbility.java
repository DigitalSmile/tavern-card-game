package io.github.digitalsmile.tavern.rules.script;

/// The body of a `Deathblow` ability: runs once for every unit the card destroys.
@FunctionalInterface
public interface KillAbility {

    /// @param ctx  context of the card that destroyed the unit
    /// @param kill what was destroyed and where it stood
    void run(EffectContext ctx, Kill kill);
}
