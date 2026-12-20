package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckFileTest {

    private static final String ARCHETYPE = """
            {"id": "nr-test", "faction": "northern-realms", "name": {"en": "Test", "ru": "Тест"},
             "plan": "r1-all-in", "habits": ["One"],
             "leader": {"card": 100, "name": "L"}, "stratagem": {"card": 101, "name": "S"},
             "cards": [{"card": 1, "copies": 2, "name": "A"}, {"card": 2, "copies": 1, "name": "B"}]}
            """;

    @Test
    void anArchetypeDeckReadsAsWritten() {
        var deck = DeckFile.read(JsonReader.parse(ARCHETYPE));
        assertEquals("nr-test", deck.id());
        assertEquals(Faction.NORTHERN_REALMS, deck.faction());
        assertEquals("Тест", deck.name("ru"));
        assertEquals(Optional.of(Plan.R1_ALL_IN), deck.plan());
        assertEquals(List.of(new Habit("One", List.of())), deck.habits(), "a Habit in words only");
        assertEquals(new DeckList(100, 101, List.of(1, 1, 2)), deck.list());
    }

    @Test
    void aStarterDeckTakesItsFactionsFrozenList() {
        var deck = DeckFile.read(JsonReader.parse("""
                {"id": "ng-starter", "faction": "nilfgaard", "name": {"en": "Formation"}, "starter": "nilfgaard"}
                """));
        assertTrue(deck.starter());
        assertEquals(StarterDecks.NILFGAARD.list(), deck.list());
        assertEquals(List.of(), deck.habits());
    }

    @Test
    void aBrokenFileIsRefused() {
        for (var broken : List.of(ARCHETYPE.replace("r1-all-in", "win"), ARCHETYPE.replace("\"copies\": 2", "\"copies\": 0"),
                ARCHETYPE.replace("northern-realms", "mordor"), ARCHETYPE.replace("\"en\": \"Test\", ", ""))) {
            assertThrows(JsonException.class, () -> DeckFile.read(JsonReader.parse(broken)), broken);
        }
    }

    @ParameterizedTest
    @EnumSource(Plan.class)
    void aPlanReadsBackFromItsWord(Plan plan) {
        assertEquals(plan, Plan.parse(plan.word()));
    }
}
