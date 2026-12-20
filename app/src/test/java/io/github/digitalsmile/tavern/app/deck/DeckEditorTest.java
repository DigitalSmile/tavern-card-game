package io.github.digitalsmile.tavern.app.deck;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.browse.CardQuery;
import io.github.digitalsmile.tavern.profile.collection.CardCollection;
import io.github.digitalsmile.tavern.profile.deck.DeckBuilder;
import io.github.digitalsmile.tavern.profile.deck.Edit;
import io.github.digitalsmile.tavern.profile.deck.Refusal;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The builder screen's model on the real dump (ADR 0077).
@Tag("data")
class DeckEditorTest {

    private final CardData data = CardData.standard();
    private final IntFunction<String> names = data::name;

    private DeckEditor starter() {
        var profile = Profile.starting(StarterDecks.NORTHERN_REALMS);
        var builder = new DeckBuilder(RuleSet.STANDARD, data.pool(), profile.collection());
        return new DeckEditor(builder, builder.open(profile.decks().get(0)).orElseThrow().draft(), OptionalInt.of(0));
    }

    private DeckEditor freePlay() {
        var builder = new DeckBuilder(RuleSet.STANDARD, data.pool(), CardCollection.EVERYTHING);
        return new DeckEditor(builder, builder.start("Free", builder.leaders(Faction.NILFGAARD).getFirst()),
                OptionalInt.empty());
    }

    @Test
    void aLargerWindowLaysMoreCardsOnAPageAndKeepsTheFirstShown() {
        var editor = freePlay();
        editor.page(3, names);
        var first = editor.pageCards(names).getFirst();
        editor.layout(10, 4);
        assertEquals(10, editor.columns());
        assertEquals(40, editor.pageCards(names).size());
        assertEquals(1, editor.page(), "the page that holds the card shown first: 54 is on the second page of 40");
        assertTrue(editor.pageCards(names).contains(first));
        editor.layout(100, 0);
        assertEquals(CardGrid.MAX_COLUMNS, editor.columns(), "kept within the most a page takes");
        assertEquals(CardGrid.MAX_COLUMNS, editor.pageCards(names).size(), "and at least one row");
    }

    @Test
    void theGridIsPagedAndFiltered() {
        var editor = freePlay();
        int all = editor.shelf(names).size();
        assertEquals((all + CardGrid.PAGE - 1) / CardGrid.PAGE, editor.pages(names));
        assertEquals(CardGrid.PAGE, editor.pageCards(names).size());
        editor.page(1, names);
        assertNotEquals(editor.shelf(names).getFirst(), editor.pageCards(names).getFirst());
        editor.page(10_000, names);
        assertEquals(editor.pages(names) - 1, editor.page(), "kept within the grid");
        editor.query(CardQuery.ALL.withTypes(Set.of(CardType.ARTIFACT)));
        assertEquals(0, editor.page(), "a new filter starts at the first page");
        assertTrue(editor.shelf(names).stream().allMatch(card -> card.card().type() == CardType.ARTIFACT));
        editor.search("  Cahir ");
        assertEquals("  Cahir ", editor.search(), "the field gets back what it holds");
        assertEquals("Cahir", editor.query().text());
        assertEquals(CardQuery.ALL.withTypes(Set.of(CardType.ARTIFACT)).withText("Cahir"), editor.query());
    }

    @Test
    void addingRemovingAndRefusals() {
        var editor = starter();
        assertFalse(editor.changed());
        var first = editor.draft().cards().getFirst();
        assertInstanceOf(Edit.Refused.class, editor.add(first));
        var rejection = editor.rejected().orElseThrow();
        assertEquals(first, rejection.card());
        assertEquals(Refusal.NO_COPIES_LEFT, rejection.reason());
        editor.remove(first.id());
        assertEquals(Optional.empty(), editor.rejected(), "an edit clears it");
        assertTrue(editor.changed());
        assertInstanceOf(Edit.Done.class, editor.add(first));
        assertFalse(editor.changed(), "back as it was");
    }

    @Test
    void leaderAndStratagemGoRound() {
        var editor = freePlay();
        var builder = editor.builder();
        var leaders = builder.leaders(Faction.NILFGAARD);
        editor.cycleLeader(-1);
        assertEquals(leaders.getLast(), editor.draft().leader());
        editor.cycleLeader(1);
        assertEquals(leaders.getFirst(), editor.draft().leader());
        var stratagems = builder.stratagems(Faction.NILFGAARD);
        int at = stratagems.indexOf(editor.draft().stratagem());
        editor.cycleStratagem(1);
        assertEquals(stratagems.get((at + 1) % stratagems.size()), editor.draft().stratagem());
    }

    @Test
    void aDeckIsKeptOnlyWithAName() {
        var editor = freePlay();
        editor.rename("   ");
        assertEquals(Optional.empty(), editor.saved());
        editor.rename(" Spies ");
        assertEquals("Spies", editor.saved().orElseThrow().name());
    }
}
