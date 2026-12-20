package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

/// Who plays the player's deck when a T4 chooses its tech slots against it (ADR 0187): the [NeutralProfile]
/// on the archetype holding the player's list, at the search's reduced Budget. The player is nobody's Profile,
/// so the test is of the deck, not of a Character's taste for it.
final class StandIn {

    private final CardCatalog catalog;
    private final NeutralProfile profile;

    /// A stand-in believing what the standard decks of `catalog` tell.
    StandIn(CardCatalog catalog) {
        this.catalog = catalog;
        this.profile = new NeutralProfile(catalog);
    }

    /// The stand-in on `deck` (an archetype holding the player's list), thinking with `settings`' iterations.
    Opponent on(PredefinedDeck deck, SearchSettings settings) {
        var persona = profile.persona(deck, new Budget(settings.iterations(), 0, 0.5));
        return new Opponent("player", deck.deck(catalog), persona::agent);
    }
}
