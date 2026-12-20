package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The decks of a Modern Random game (game-flow 3.3 and 7.4, ADR 0182): everyone at `S` under `off-faction =
/// free`. The player's deck is built by the greedy pass from the whole card pool around a leader ability,
/// "the full card pool, the standard allowance, the greedy pass with the archetype's default taste": the
/// leader ability and stratagem of a Predefined deck, its ratings and its taste at T2's `μ`. A Character
/// builds from its Collection, its Predefined deck and Unbound pool.
///
/// @param decks       how Characters build
/// @param collectible the cards that may be in a deck
public record ModernDecks(CharacterDecks decks, List<CardDef> collectible) {

    /// The weight of the archetype's taste in the player's deck: T2's, so it stays recognisable.
    public static final double PLAYER_MU = DeckBuilding.T2.mu();

    public ModernDecks {
        Objects.requireNonNull(decks, "decks");
        collectible = List.copyOf(collectible);
    }

    /// The rules everyone's deck is built under.
    public DeckRules rules() {
        return DeckRules.modern(decks.rules());
    }

    /// The player's deck around `archetype`'s leader ability and stratagem, from the whole card pool.
    ///
    /// @throws IllegalStateException when the pool cannot make a deck, which it always can
    public Deck player(PredefinedDeck archetype) {
        var copies = new HashMap<Integer, Integer>();
        collectible.stream().filter(card -> card.type() != CardType.LEADER_ABILITY && card.type() != CardType.STRATAGEM)
                .forEach(card -> copies.put(card.id(), decks.rules().maxCopies(card.color())));
        return player(archetype, new CardStock(copies), rules())
                .orElseThrow(() -> new IllegalStateException("the card pool makes no deck for " + archetype.id()));
    }

    /// The player's deck around `archetype`'s leader ability and stratagem, built from `stock` under `deckRules`
    /// with the archetype's ratings and taste at [#PLAYER_MU] (ADR 0183: the starting deck a Modern Run suggests,
    /// from the Starter pool); none when the stock cannot fill a legal deck.
    public Optional<Deck> player(PredefinedDeck archetype, CardStock stock, DeckRules deckRules) {
        var catalog = decks.catalog();
        var own = archetype.deck(catalog);
        var taste = Taste.of(own);
        double mu = PLAYER_MU * DeckBuilding.TASTE_SCALE;
        var ratings = decks.ratings();
        return new GreedyBuilder(catalog, decks.rules()).build(own.leader(), own.stratagem(), stock, deckRules,
                card -> ratings.of(archetype.id(), card.id()) + mu * taste.of(card));
    }

    /// `character`'s deck, built from its Collection; its Predefined deck when its Collection makes none.
    public Deck character(CharacterProfile character) {
        return decks.deck(character, decks.collection(character, collectible), rules())
                .orElseGet(() -> character.deck().deck(decks.catalog()));
    }
}
