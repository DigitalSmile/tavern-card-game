package io.github.digitalsmile.gwent.profile.browse;

import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.pool.PoolEntry;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Stream;

/// Every card a player can collect (plan section 6, ADR 0078): the pool's collectible units,
/// specials and artifacts, of any faction, owned or not. Leader abilities and stratagems are not
/// collected (ADR 0075) and are not listed.
public final class Catalogue {

    private static final Set<CardType> MAIN = Set.of(CardType.UNIT, CardType.SPECIAL, CardType.ARTIFACT);

    private final CardPool pool;

    public Catalogue(CardPool pool) {
        this.pool = Objects.requireNonNull(pool, "pool");
    }

    /// The factions with cards to collect, in order, Neutral included.
    public List<Faction> factions() {
        return cards().map(CardDef::faction).distinct().sorted().toList();
    }

    /// How many different cards there are to collect.
    public int size() {
        return (int) cards().count();
    }

    /// How many different cards of the catalogue `collection` owns.
    public int owned(CardCollection collection) {
        return (int) cards().filter(card -> collection.owns(card.id())).count();
    }

    /// The cards that pass `query`, with `collection`'s copies: by faction, then dearest first, named
    /// by `names`.
    public List<CollectionCard> list(CardCollection collection, CardQuery query, IntFunction<String> names) {
        return cards()
                .filter(card -> !query.ownedOnly() || collection.owns(card.id()))
                .filter(card -> query.matches(card, names.apply(card.id())))
                .sorted(Comparator.comparing(CardDef::faction).thenComparing(CardOrder.byCost(names)))
                .map(card -> new CollectionCard(card, collection.everything() ? 0 : collection.copies(card.id())))
                .toList();
    }

    private Stream<CardDef> cards() {
        return pool.collectible().map(PoolEntry::def).filter(card -> MAIN.contains(card.type()));
    }
}
