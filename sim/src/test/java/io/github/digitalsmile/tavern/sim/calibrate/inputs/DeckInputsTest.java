package io.github.digitalsmile.tavern.sim.calibrate.inputs;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.sim.calibrate.BudgetSpec;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("data")
class DeckInputsTest {

    private final DeckInputs inputs = new DeckInputs("c1", "d1", "x1", "i800,d2");

    @Test
    void theInputsAreKeptInADecksRunAndReadBack() {
        var decks = JsonObject.builder().put("matches", 40).put(DeckInputs.MEMBER, inputs.toJson()).build();
        assertEquals(Optional.of(inputs), DeckInputs.of(decks));
        assertEquals(Optional.empty(), DeckInputs.of(JsonReader.parse("{\"matches\": 20}")));
    }

    @Test
    void whatDiffersIsNamed() {
        assertEquals(List.of(), inputs.differences(inputs));
        assertEquals(List.of("cards", "code"), inputs.differences(new DeckInputs("c2", "d1", "x2", "i800,d2")));
        assertEquals(List.of("decks", "budget"), inputs.differences(new DeckInputs("c1", "d2", "x1", "i400")));
    }

    @Test
    void aDecksRunStandsOnlyForTheInputsItWasPlayedOn() {
        var decks = JsonObject.builder().put(DeckInputs.MEMBER, inputs.toJson()).build();
        assertEquals(Optional.empty(), DeckInputs.stale(decks, inputs));
        assertEquals(Optional.of("it was played on other code"),
                DeckInputs.stale(decks, new DeckInputs("c1", "d1", "x2", "i800,d2")));
        assertEquals(Optional.of("it does not say what it was played on"),
                DeckInputs.stale(JsonReader.parse("{\"matches\": 20}"), inputs));
    }

    @Test
    void thisProcesssInputsAreTheSameEachTime() {
        var current = DeckInputs.current();
        assertEquals(current, DeckInputs.current());
        assertEquals(BudgetSpec.format(NeutralProfile.BUDGET), current.budget());
        assertEquals(64, current.cards().length());
        assertEquals(current.decks(), DeckInputs.deckFiles());
    }
}
