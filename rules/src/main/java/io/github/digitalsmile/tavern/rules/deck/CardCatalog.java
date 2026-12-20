package io.github.digitalsmile.tavern.rules.deck;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/// Lookup of card definitions by id; turns the card id lists of replays and saved decks back
/// into [CardDef]s. The card pool of `:cards` provides one; tests and the demo use
/// [#of(Collection)].
///
/// A catalog also says which cards a `Create` effect may offer ([#creatable()]).
@FunctionalInterface
public interface CardCatalog {

    /// The definition with the given id, if known.
    Optional<CardDef> find(int id);

    /// The definitions a `Create` effect may offer, in a deterministic order: implemented units
    /// and specials that are not tokens. None by default.
    default List<CardDef> creatable() {
        return List.of();
    }

    /// The definition with the given id.
    ///
    /// @throws IllegalArgumentException if the id is unknown
    default CardDef require(int id) {
        return find(id).orElseThrow(() -> new IllegalArgumentException("unknown card id " + id));
    }

    /// Whether a definition can be offered by `Create`: an implemented unit or special.
    static boolean canBeCreated(CardDef def) {
        return def.implemented() && (def.type() == CardType.UNIT || def.type() == CardType.SPECIAL);
    }

    /// Catalog over a fixed set of definitions; every implemented unit and special in it is
    /// creatable.
    ///
    /// @throws IllegalArgumentException if two different definitions share an id
    static CardCatalog of(Collection<CardDef> defs) {
        return of(defs, defs.stream().filter(CardCatalog::canBeCreated).toList());
    }

    /// Catalog over a fixed set of definitions with an explicit list of creatable ones.
    ///
    /// @throws IllegalArgumentException if two different definitions share an id
    static CardCatalog of(Collection<CardDef> defs, Collection<CardDef> creatable) {
        var byId = new LinkedHashMap<Integer, CardDef>();
        for (var def : defs) {
            var previous = byId.putIfAbsent(def.id(), def);
            if (previous != null && !previous.equals(def)) {
                throw new IllegalArgumentException("two definitions with id " + def.id());
            }
        }
        var offers = List.copyOf(creatable);
        return new CardCatalog() {
            @Override
            public Optional<CardDef> find(int id) {
                return Optional.ofNullable(byId.get(id));
            }

            @Override
            public List<CardDef> creatable() {
                return offers;
            }
        };
    }
}
