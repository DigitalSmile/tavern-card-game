package io.github.digitalsmile.tavern.profile;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards;
import io.github.digitalsmile.tavern.cards.starter.StarterDeck;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.collection.CardCollection;
import io.github.digitalsmile.tavern.profile.deck.DeckBuilder;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class ProfileTest {

    @Test
    void anEmptyProfileOwnsNothing() {
        var profile = Profile.empty();
        assertEquals(Optional.empty(), profile.starter());
        assertEquals(0, profile.decks().size());
        assertEquals(0, profile.freePlay().size());
        assertEquals(0, profile.collection().copies(122101));
    }

    static List<StarterDeck> starters() {
        return StarterDecks.all();
    }

    @ParameterizedTest
    @MethodSource("starters")
    void aNewProfileOwnsItsStarterDeckAndPlaysIt(StarterDeck starter) {
        var profile = Profile.starting(starter);
        assertEquals(Optional.of(starter.faction()), profile.starter());
        assertEquals(CardCollection.counting(starter.list().cardIds()), profile.collection());
        assertEquals(starter.list(), profile.decks().selectedDeck().orElseThrow().list());
        assertEquals(starter.name(), profile.decks().selectedDeck().orElseThrow().name());
        assertTrue(profile.freePlay().isEmpty());
    }

    /// With the dump: the starter deck opens whole from its own collection and is legal.
    @ParameterizedTest
    @MethodSource("starters")
    void theStarterDeckOpensWholeAndLegalFromItsCollection(StarterDeck starter) {
        var profile = Profile.starting(starter);
        var builder = new DeckBuilder(RuleSet.STANDARD, CardData.standard().pool(), profile.collection());
        var opened = builder.open(profile.decks().get(0)).orElseThrow();
        assertEquals(List.of(), opened.dropped());
        assertEquals(List.of(), builder.summary(opened.draft()).violations());
        assertEquals(NeutralLeaderCards.TACTICAL_ADVANTAGE, builder.defaultStratagem(starter.faction()).id());
    }

    @Test
    void theDumpOffersBothStarterFactions() {
        var builder = new DeckBuilder(RuleSet.STANDARD, CardData.standard().pool(), CardCollection.EVERYTHING);
        assertTrue(builder.factions().containsAll(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD)));
    }

    @Test
    void aProfileOwnsItsCardsOneByOne() {
        var profile = Profile.starting(StarterDecks.NILFGAARD);
        assertThrows(IllegalArgumentException.class, () -> new Profile(profile.starter(), CardCollection.EVERYTHING,
                profile.decks(), profile.freePlay(), profile.record(), profile.save()));
    }
}
