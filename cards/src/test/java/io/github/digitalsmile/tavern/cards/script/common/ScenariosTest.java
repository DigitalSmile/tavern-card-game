package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.cards.data.CardData;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class ScenariosTest {

    @Test
    void everyScenarioOfThePoolHasTwoChapters() {
        var data = CardData.standard();
        var scenarios = data.pool().entries()
                .filter(e -> e.def().categories().contains(Scenarios.SCENARIO)).toList();
        assertFalse(scenarios.isEmpty());
        for (var entry : scenarios) {
            var text = data.strings("en").find(entry.def().id()).orElseThrow().ability();
            assertTrue(text.contains("Chapter " + Scenarios.CHAPTERS + ":"), entry.def().id() + ": " + text);
            assertFalse(text.contains("Chapter " + (Scenarios.CHAPTERS + 1) + ":"), entry.def().id() + ": " + text);
        }
    }

    @Test
    void aScenarioNeedsAllItsChapters() {
        assertThrows(IllegalArgumentException.class, () -> Scenarios.scenario((_, _) -> true, _ -> {
        }, _ -> {
        }));
    }
}
