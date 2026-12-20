package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/// Repairs a person's deck that holds cards their Collection no longer does (game-flow 4.3, points 3 and 6, and
/// scenario 3: "With no spare card of that cost, the Reward service fills the hole with a Conscript, a Bound
/// card"; ADR 0185).
///
/// Each copy the Collection lacks leaves the deck, and in its place comes:
///
/// 1. a spare card of the same provisions: one the Collection holds more copies of than the deck uses;
/// 2. else a Conscript the deck may still take, which the person takes into their Collection as a Bound card;
/// 3. else nothing: the hole stays, and the deck is flagged until the person repairs it in the Run hub.
///
/// A card of the lost card's type goes first, then the lower id. Every candidate keeps to the deck's copy
/// limits and `off-faction` value.
///
/// @param catalog the cards
/// @param rules   the copy limits
/// @param starter the Starter pool, whose Conscripts fill holes
public record Repair(CardCatalog catalog, RuleSet rules, StarterPool starter) {

    public Repair {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(starter, "starter");
    }

    /// A deck repaired, and the Collection with the Conscripts it took.
    public record Repaired(PredefinedDeck deck, CardCollection collection) {

        public Repaired {
            Objects.requireNonNull(deck, "deck");
            Objects.requireNonNull(collection, "collection");
        }
    }

    /// `deck` repaired out of `collection` under `deckRules`; as it was when the Collection holds it all.
    public Repaired repair(PredefinedDeck deck, CardCollection collection, DeckRules deckRules) {
        var list = deck.list();
        var missing = collection.missing(list);
        if (missing.isEmpty()) {
            return new Repaired(deck, collection);
        }
        var cards = new ArrayList<>(list.cardIds());
        var lost = new ArrayList<Integer>();
        missing.forEach((card, count) -> {
            for (int i = 0; i < count; i++) {
                cards.remove(cards.lastIndexOf(card));
                lost.add(card);
            }
        });
        var home = catalog.require(list.leaderId()).faction();
        var bound = collection.bound();
        for (int id : lost) {
            var card = catalog.require(id);
            var held = new CardCollection(bound, collection.unbound()).all();
            var spare = candidates(held.copies().keySet().stream(), card, cards, home, deckRules)
                    .filter(found -> found.provision() == card.provision() && count(cards, found.id()) < held.of(found.id()))
                    .findFirst();
            if (spare.isPresent()) {
                cards.add(spare.get().id());
                continue;
            }
            var conscript = candidates(starter.conscripts().stream().map(CardDef::id), card, cards, home, deckRules)
                    .findFirst();
            if (conscript.isPresent()) {
                int taken = conscript.get().id();
                if (count(cards, taken) >= held.of(taken)) {
                    bound = bound.plus(List.of(taken));
                }
                cards.add(taken);
            }
        }
        return new Repaired(deck.withList(new DeckList(list.leaderId(), list.stratagemId(), cards)),
                new CardCollection(bound, collection.unbound()));
    }

    /// The cards of `ids` a deck of `home` holding `cards` may take one more of, the lost card's type first.
    private Stream<CardDef> candidates(Stream<Integer> ids, CardDef lost, List<Integer> cards, Faction home,
                                       DeckRules deckRules) {
        int offCount = (int) cards.stream().map(catalog::require).filter(card -> off(card, home)).count();
        return ids.map(catalog::find).flatMap(Optional::stream)
                .filter(card -> card.implemented() && card.type() != CardType.LEADER_ABILITY
                        && card.type() != CardType.STRATAGEM)
                .filter(card -> count(cards, card.id()) < rules.maxCopies(card.color()))
                .filter(card -> !off(card, home) || switch (deckRules.offFaction()) {
                    case FREE -> true;
                    case LIMITED -> offCount < OffFaction.LIMIT;
                    case NONE -> false;
                })
                .sorted(Comparator.comparing((CardDef card) -> card.type() != lost.type()).thenComparingInt(CardDef::id));
    }

    private static boolean off(CardDef card, Faction home) {
        return card.faction() != home && card.faction() != Faction.NEUTRAL;
    }

    private static int count(List<Integer> cards, int card) {
        return (int) cards.stream().filter(found -> found == card).count();
    }
}
