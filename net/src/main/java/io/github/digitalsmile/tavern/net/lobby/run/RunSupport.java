package io.github.digitalsmile.tavern.net.lobby.run;

import io.github.digitalsmile.tavern.roster.build.CardRatings;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.ModernDecks;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.AllowanceRules;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.DeckCheck;
import io.github.digitalsmile.tavern.tournament.collection.Holding;
import io.github.digitalsmile.tavern.tournament.collection.Repair;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.stake.StakeChoices;

import java.util.List;
import java.util.Objects;

/// What a lobby's `run` works with on its host (ADR 0231), as `RunServices` is what a single-player Run works with:
/// the Starter pool, how the Characters build, value and stake, and the cards that may be in a deck, from which
/// the Characters' Unbound pools come.
///
/// @param decks       how Characters build and value cards, with the cards and the rule set
/// @param starter     the Starter pool: the people's starting cards and Conscripts
/// @param collectible the cards that may be in a deck
public record RunSupport(CharacterDecks decks, StarterPool starter, List<CardDef> collectible) {

    public RunSupport {
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(starter, "starter");
        collectible = List.copyOf(collectible);
        if (collectible.isEmpty()) {
            throw new IllegalArgumentException("a run needs the cards that may be in a deck");
        }
    }

    /// The game's: Characters rated by `calibration`'s cards, the Starter pool of `pool`'s starter decks.
    public static RunSupport of(CardCatalog catalog, RuleSet rules, DeckPool pool, Calibration calibration,
                                List<CardDef> collectible) {
        return new RunSupport(new CharacterDecks(catalog, rules, CardRatings.of(calibration)),
                StarterPool.of(pool, catalog), collectible);
    }

    public CardCatalog catalog() {
        return decks.catalog();
    }

    public RuleSet rules() {
        return decks.rules();
    }

    /// Checks a person's deck against their Collection and the deck rules at their allowance.
    public DeckCheck deckCheck() {
        return new DeckCheck(rules());
    }

    /// How Characters stake and pay into a Pot, and which Stakes are valid.
    public StakeChoices stakeChoices() {
        return new StakeChoices(decks);
    }

    /// The repair of a person's decks that lost cards.
    public Repair repair() {
        return new Repair(catalog(), rules(), starter);
    }

    /// The Deck builder's suggestions of starting decks.
    public ModernDecks modernDecks() {
        return new ModernDecks(decks, collectible);
    }

    /// What a person's starting decks are built from (game-flow 4.3, Collections point 1): the Starter pool, at a
    /// person's starting allowance of `allowances`.
    public Holding starting(AllowanceRules allowances) {
        return new Holding(new CardCollection(CardStock.EMPTY, starter.stock(rules())), allowances.person());
    }

    /// A person's Collection at the start of the `run`: the cards of their starting `lineup`.
    public CardCollection person(Lineup lineup) {
        return CardCollection.person(lineup.decks().stream().map(deck -> deck.deck(catalog())).toList(), starter);
    }

    /// `character`'s Collection when it enters the `run`: its Predefined deck and its Unbound pool.
    public CardCollection collection(CharacterProfile character) {
        return CardCollection.character(character.deck().list(), decks.pool(character, collectible));
    }
}
