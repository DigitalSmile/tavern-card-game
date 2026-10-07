package io.github.digitalsmile.gwent.profile.browse;

import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.fixture.TestPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.digitalsmile.gwent.profile.fixture.TestPool.FREE_COUNT;
import static io.github.digitalsmile.gwent.profile.fixture.TestPool.NEUTRAL_SPECIAL;
import static io.github.digitalsmile.gwent.profile.fixture.TestPool.NG_UNIT;
import static io.github.digitalsmile.gwent.profile.fixture.TestPool.TOKEN;
import static io.github.digitalsmile.gwent.profile.fixture.TestPool.UNIMPLEMENTED;
import static io.github.digitalsmile.gwent.profile.fixture.TestPool.WITCHER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogueTest {

    private final Catalogue catalogue = new Catalogue(TestPool.pool());
    private final CardCollection collection = CardCollection.of(Map.of(100, 2, WITCHER, 1, NG_UNIT, 1));

    @Test
    void itListsTheCollectibleMainCardsOfEveryFaction() {
        assertEquals(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD, Faction.NEUTRAL), catalogue.factions());
        assertEquals(20 + 10 + 2 + 1 + FREE_COUNT, catalogue.size(), "no leaders, stratagems, tokens or unimplemented");
        assertEquals(3, catalogue.owned(collection));
        var ids = catalogue.list(collection, CardQuery.ALL, TestPool.names()).stream().map(c -> c.card().id()).toList();
        assertFalse(ids.contains(TOKEN));
        assertFalse(ids.contains(UNIMPLEMENTED));
        assertEquals(List.of(134, 139), ids.subList(0, 2), "Northern Realms first, dearest first");
        assertEquals(NG_UNIT, ids.get(30), "then Nilfgaard");
        assertEquals(WITCHER, ids.get(31), "then Neutral");
    }

    @Test
    void ownedCopiesAndTheOwnedOnlyFilter() {
        var owned = catalogue.list(collection, CardQuery.ALL.withOwnedOnly(true), TestPool.names());
        assertEquals(List.of(new CollectionCard(TestPool.pool().require(100), 2),
                new CollectionCard(TestPool.pool().require(NG_UNIT), 1),
                new CollectionCard(TestPool.pool().require(WITCHER), 1)), owned);
        assertTrue(owned.stream().allMatch(CollectionCard::owned));
        var neutral = catalogue.list(collection, CardQuery.ALL.withFactions(Set.of(Faction.NEUTRAL)), TestPool.names());
        assertEquals(NEUTRAL_SPECIAL, neutral.get(1).card().id());
        assertFalse(neutral.get(1).owned());
    }
}
