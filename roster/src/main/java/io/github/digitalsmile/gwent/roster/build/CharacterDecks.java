package io.github.digitalsmile.gwent.roster.build;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/// What a Character builds from and how (game-flow 2.2, 3.3 and 4.3, ADR 0181): its taste, the value it ranks
/// cards by, its Signature card and Unbound pool, and the deck its Deck builder makes of a stock.
///
/// The Unbound pool is derived, not written: the Signature card, the Home faction's gold the Character
/// values most among those its Predefined deck lacks, and then the cards of its Home faction or Neutral it
/// values most among the rest, one copy each, as many as its Tier's pool holds.
///
/// @param catalog the cards' definitions
/// @param rules   the deck rules of the rule set
/// @param ratings the card ratings
public record CharacterDecks(CardCatalog catalog, RuleSet rules, CardRatings ratings) {

    public CharacterDecks {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(ratings, "ratings");
    }

    /// `character`'s taste: its Predefined deck's.
    public Taste taste(CharacterProfile character) {
        return Taste.of(character.deck().deck(catalog));
    }

    /// What `character` ranks a card by: its rating in the Character's archetype and `μ` times its taste.
    public ToDoubleFunction<CardDef> value(CharacterProfile character) {
        var taste = taste(character);
        double mu = DeckBuilding.of(character.tier()).mu() * DeckBuilding.TASTE_SCALE;
        var archetype = character.deck().id();
        return card -> ratings.of(archetype, card.id()) + mu * taste.of(card);
    }

    /// The deck `character` plays from `stock` under `deckRules`: its Predefined deck when its Tier does not
    /// build (game-flow 2.3: T1 "plays the Predefined deck"); none when the stock cannot fill a legal deck.
    public Optional<Deck> deck(CharacterProfile character, CardStock stock, DeckRules deckRules) {
        var predefined = character.deck().deck(catalog);
        if (!DeckBuilding.of(character.tier()).builds()) {
            return Optional.of(predefined);
        }
        return new GreedyBuilder(catalog, rules).build(predefined.leader(), predefined.stratagem(), stock, deckRules,
                value(character));
    }

    /// `character`'s Collection outside a Run (game-flow 3.3): its Predefined deck and its Unbound pool.
    public CardStock collection(CharacterProfile character, Collection<CardDef> collectible) {
        return CardStock.of(character.deck().list()).plus(pool(character, collectible).stream().map(CardDef::id).toList());
    }

    /// `character`'s Unbound pool drawn from `collectible`, its Signature card first; empty for a Tier without
    /// one.
    public List<CardDef> pool(CharacterProfile character, Collection<CardDef> collectible) {
        int size = DeckBuilding.of(character.tier()).pool();
        if (size == 0) {
            return List.of();
        }
        var home = character.deck().faction();
        var inDeck = new HashSet<>(character.deck().list().cardIds());
        var value = value(character);
        var candidates = collectible.stream()
                .filter(card -> card.implemented() && !inDeck.contains(card.id()))
                .filter(card -> card.type() != CardType.LEADER_ABILITY && card.type() != CardType.STRATAGEM)
                .filter(card -> card.faction() == home || card.faction() == Faction.NEUTRAL)
                .sorted(Comparator.comparingDouble((CardDef card) -> -value.applyAsDouble(card))
                        .thenComparingInt(CardDef::id))
                .toList();
        var pool = new ArrayList<CardDef>();
        signature(character, candidates).ifPresent(pool::add);
        candidates.stream().filter(card -> !pool.contains(card)).limit(size - pool.size()).forEach(pool::add);
        return List.copyOf(pool);
    }

    /// `character`'s Signature card: the gold of its Home faction it values most among the cards its deck
    /// lacks (game-flow 4.3: "Its Signature card is therefore the first thing to win in that band").
    public Optional<CardDef> signature(CharacterProfile character, Collection<CardDef> collectible) {
        var home = character.deck().faction();
        var inDeck = new HashSet<>(character.deck().list().cardIds());
        var value = value(character);
        return collectible.stream()
                .filter(card -> card.implemented() && !inDeck.contains(card.id()) && card.faction() == home)
                .filter(card -> card.color() == CardColor.GOLD && card.type() != CardType.LEADER_ABILITY
                        && card.type() != CardType.STRATAGEM)
                .min(Comparator.comparingDouble((CardDef card) -> -value.applyAsDouble(card)).thenComparingInt(CardDef::id));
    }
}
