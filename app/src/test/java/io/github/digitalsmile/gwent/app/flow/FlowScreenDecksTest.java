package io.github.digitalsmile.gwent.app.flow;

import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.DeckLibraryView;
import io.github.digitalsmile.gwent.app.fixture.UiSession;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The deck library: a faction's decks, and a deck edited, kept or deleted.
@Tag("data")
class FlowScreenDecksTest extends FlowScreenTestBase {

    @Test
    void editingAFreePlayDeckTakesCardsOutAndCancelKeepsIt() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay().add(new SavedDeck("Formation", StarterDecks.NILFGAARD.list()))));
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.freeDeckId(0, "edit"));
        assertEquals("Ready to play", text(DeckBuilderView.VALIDATION));
        var first = StarterDecks.NILFGAARD.list().cardIds().getFirst();
        UiSession.reveal(session, DeckBuilderView.entryId(first), DeckBuilderView.ENTRIES);
        click(DeckBuilderView.entryId(first));
        UiSession.reveal(session, DeckBuilderView.entryId(first), DeckBuilderView.ENTRIES);
        click(DeckBuilderView.entryId(first));
        assertEquals("23 of at least 25 cards", text(DeckBuilderView.VALIDATION));
        click(DeckBuilderView.DISCARD);
        assertEquals("Ready to play", text(FlowScreen.freeDeckId(0, "status")), "cancel keeps the deck");

        click(FlowScreen.freeDeckId(0, "edit"));
        UiSession.reveal(session, DeckBuilderView.entryId(first), DeckBuilderView.ENTRIES);
        click(DeckBuilderView.entryId(first));
        click(DeckBuilderView.SAVE);
        assertEquals("24 of at least 25 cards", text(FlowScreen.freeDeckId(0, "status")));
        var flow = new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        assertEquals(DeckPool.standard().all().size(), flow.freePlayChoices("en").size(), "an illegal deck is not offered");
        click(FlowScreen.freeDeckId(0, "delete"));
        assertTrue(session.byId(FlowScreen.freeDeckId(0, "row")).isEmpty());
    }

    @Test
    void theDeckLibraryShowsAFactionsDecksAndFreePlayLeadsToIt() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay()
                .add(new SavedDeck("Siege", StarterDecks.NORTHERN_REALMS.list()))
                .add(new SavedDeck("Formation", StarterDecks.NILFGAARD.list()))));
        open(profiles);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        click(FlowScreen.FREE_DECKS);
        assertTrue(chosen(DeckLibraryView.filterId(Optional.empty())), "every faction's decks");
        assertTrue(present(FlowScreen.freeDeckId(0, "row")) && present(FlowScreen.freeDeckId(1, "row")));
        assertEquals("Ready to play", text(FlowScreen.freeDeckId(1, "status")));
        click(DeckLibraryView.filterId(Optional.of(Faction.NILFGAARD)));
        assertFalse(present(FlowScreen.freeDeckId(0, "row")), "Northern Realms' deck is not shown");
        assertTrue(present(FlowScreen.freeDeckId(1, "row")));
        assertTrue(present(FlowScreen.FREE_NEW_DECK), "a new deck is always offered");
        assertEquals(List.of(), session.overruns());
    }
}
