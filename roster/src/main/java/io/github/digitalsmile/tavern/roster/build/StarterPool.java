package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/// The Starter pool (game-flow glossary, 4.3; ADR 0183): "the cards of the starter decks of every released
/// faction. The source of starting decks in a Modern Run." It holds the starter decks' main cards, each as
/// many times as a deck may hold it. Leader abilities and stratagems are no Collection cards: a person picks
/// any, as a Character keeps its own.
///
/// Its Conscripts are its bronzes of 4 provisions: "a free 4-provision bronze from the Starter pool that fills a
/// hole in a person's deck". Any card available as a Conscript is Bound.
///
/// @param cards its cards, by id
public record StarterPool(List<CardDef> cards) {

    /// The provisions of a Conscript.
    public static final int CONSCRIPT_PROVISION = 4;

    public StarterPool {
        cards = cards.stream().sorted(Comparator.comparingInt(CardDef::id)).distinct().toList();
        for (var card : cards) {
            if (card.type() == CardType.LEADER_ABILITY || card.type() == CardType.STRATAGEM) {
                throw new IllegalArgumentException("the Starter pool holds no leader ability or stratagem: " + card.id());
            }
        }
    }

    /// The main cards of `decks`' starter decks, with `catalog`'s definitions.
    public static StarterPool of(DeckPool decks, CardCatalog catalog) {
        var ids = new TreeSet<Integer>();
        decks.all().stream().filter(deck -> deck.starter()).forEach(deck -> ids.addAll(deck.list().cardIds()));
        return new StarterPool(ids.stream().map(catalog::require).toList());
    }

    /// Whether `card` is in it.
    public boolean contains(int card) {
        return cards.stream().anyMatch(found -> found.id() == card);
    }

    /// Its Conscripts.
    public List<CardDef> conscripts() {
        return cards.stream().filter(StarterPool::conscript).toList();
    }

    /// Whether `card` is available as a Conscript, and so Bound.
    public boolean isConscript(int card) {
        return cards.stream().anyMatch(found -> found.id() == card && conscript(found));
    }

    /// What a starting deck is built from: each card as many times as `rules` let a deck hold it.
    public CardStock stock(RuleSet rules) {
        Map<Integer, Integer> copies = new TreeMap<>();
        cards.forEach(card -> copies.put(card.id(), rules.maxCopies(card.color())));
        return new CardStock(copies);
    }

    private static boolean conscript(CardDef card) {
        return card.color() == CardColor.BRONZE && card.provision() == CONSCRIPT_PROVISION;
    }
}
