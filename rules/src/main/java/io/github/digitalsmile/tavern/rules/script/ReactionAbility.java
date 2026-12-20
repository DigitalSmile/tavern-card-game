package io.github.digitalsmile.tavern.rules.script;

/// The body of a "Whenever …" ability.
@FunctionalInterface
public interface ReactionAbility {

    /// @param ctx     context of the reacting card
    /// @param player  the player the event belongs to (who played, used the order, drew; for
    ///                unit events the side of the subject)
    /// @param subject the card the event is about
    /// @param amount  extra data, see [Reaction]
    void react(EffectContext ctx, int player, int subject, int amount);
}
