package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.habit.CardTest;
import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.ai.habit.Lean;
import io.github.digitalsmile.tavern.ai.habit.Move;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HabitFileTest {

    private static final String HABIT = """
            {"text": "Golds last", "leans": [
              {"move": "play", "keyword": ["cooldown", "zeal"], "category": ["Soldier"], "color": "gold",
               "type": "unit", "rounds": [1, 2], "weight": -0.3},
              {"move": "target-enemy", "weight": 0.2}]}
            """;

    @Test
    void aHabitReadsAsWritten() {
        var habit = HabitFile.read(JsonReader.parse(HABIT));
        assertEquals(new Habit("Golds last", List.of(
                new Lean(Move.PLAY, new CardTest(Set.of("cooldown", "zeal"), Set.of("Soldier"),
                        Optional.of(CardColor.GOLD), Optional.of(CardType.UNIT)), Set.of(1, 2), -0.3),
                new Lean(Move.TARGET_ENEMY, CardTest.ANY, 0.2))), habit);
    }

    @Test
    void wordsAloneAreAHabitWithoutLeans() {
        assertEquals(new Habit("Tutor the answer", List.of()), HabitFile.read(JsonReader.parse("\"Tutor the answer\"")));
        assertEquals(new Habit("Tutor", List.of()), HabitFile.read(JsonReader.parse("{\"text\": \"Tutor\"}")));
    }

    @Test
    void aBrokenHabitIsRefused() {
        for (var broken : List.of(HABIT.replace("\"play\"", "\"dance\""), HABIT.replace("\"gold\"", "\"silver\""),
                HABIT.replace("\"unit\"", "\"spell\""), HABIT.replace("-0.3", "-3"), HABIT.replace("[1, 2]", "[4]"),
                HABIT.replace("\"rounds\"", "\"turns\""), HABIT.replace("\"text\": \"Golds last\", ", ""))) {
            assertThrows(JsonException.class, () -> HabitFile.read(JsonReader.parse(broken)), broken);
        }
    }
}
