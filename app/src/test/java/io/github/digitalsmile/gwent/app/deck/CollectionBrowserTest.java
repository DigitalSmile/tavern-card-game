package io.github.digitalsmile.gwent.app.deck;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.browse.Catalogue;
import io.github.digitalsmile.gwent.profile.browse.CollectionCard;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The collection browser's model on the dump (ADR 0078).
class CollectionBrowserTest {

    private final CardData data = CardData.standard();
    private final IntFunction<String> names = data::name;
    private final CollectionBrowser browser = new CollectionBrowser(new Catalogue(data.pool()),
            Profile.starting(StarterDecks.NILFGAARD).collection());

    @Test
    void itCountsWhatIsOwnedOfEverything() {
        assertEquals(StarterDecks.NILFGAARD.list().cardIds().stream().distinct().count(), browser.owned());
        assertTrue(browser.size() > 500, "both factions and Neutral: " + browser.size());
        assertTrue(browser.factions().containsAll(Set.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD, Faction.NEUTRAL)));
        assertEquals(browser.size(), browser.cards(names).size());
    }

    @Test
    void theFiltersAndPagesWork() {
        browser.query(browser.query().withOwnedOnly(true));
        var owned = browser.cards(names);
        assertEquals(browser.owned(), owned.size());
        assertTrue(owned.stream().allMatch(CollectionCard::owned));
        assertEquals(CardGrid.pages(owned.size()), browser.pages(names));
        browser.page(99, names);
        assertEquals(browser.pages(names) - 1, browser.page());
        browser.query(browser.query().withOwnedOnly(false).withFactions(Set.of(Faction.NORTHERN_REALMS)));
        assertEquals(0, browser.page());
        assertTrue(browser.pageCards(names).stream().allMatch(card -> !card.owned()), "a Nilfgaard collection");
        browser.search("cahir");
        assertEquals("cahir", browser.search());
        assertTrue(browser.cards(names).isEmpty(), "Cahir is of Nilfgaard");
    }
}
