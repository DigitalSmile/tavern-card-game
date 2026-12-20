package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.util.List;
import java.util.Objects;

/// One `Create` question of a script: which cards may be offered, and what happens with the card
/// the player picks (usually `ctx.createAndPlay(cardId)`).
///
/// @param candidates lists the cards that may be offered when the effect resolves
/// @param chosen     queues the effects for the picked card id
public record Creation(Candidates candidates, Choice.Chosen chosen) {

    public Creation {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(chosen, "chosen");
    }

    /// The cards a Create effect draws its offers from.
    @FunctionalInterface
    public interface Candidates {

        /// Candidates in a deterministic order; duplicates are offered once.
        ///
        /// @param catalog the match's card catalog; [CardCatalog#creatable()] is the usual source
        List<CardDef> list(EffectContext ctx, CardCatalog catalog);
    }
}
