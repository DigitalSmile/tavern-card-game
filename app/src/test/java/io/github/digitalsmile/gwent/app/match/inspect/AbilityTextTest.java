package io.github.digitalsmile.gwent.app.match.inspect;

import io.github.digitalsmile.gwent.app.match.inspect.AbilityText.Keyword;
import io.github.digitalsmile.gwent.app.match.inspect.AbilityText.Pause;
import io.github.digitalsmile.gwent.app.match.inspect.AbilityText.Plain;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbilityTextTest {

    @Test
    void keywordsOpenTheirParagraphs() {
        assertEquals(List.of(new Keyword("Formation", ""), new Keyword("Order", "Reset the power of a unit."),
                        new Keyword("Inspired", "If it was boosted, give it Bleeding equal to the amount of boost it lost.")),
                AbilityText.parse("Formation.\nOrder: Reset the power of a unit.\nInspired: If it was boosted, give it "
                        + "Bleeding equal to the amount of boost it lost.\n"));
    }

    @Test
    void aCounterAndAPlainSentenceAndAPause() {
        assertEquals(List.of(new Keyword("Order", "Spawn a Volunteer."), new Keyword("Charges", "3"), new Pause(),
                        new Plain("This ability adds 16 provisions to your deck's provisions limit.")),
                AbilityText.parse("Order: Spawn a Volunteer.\nCharges: 3\n\n\nThis ability adds 16 provisions to your "
                        + "deck's provisions limit.\n\n"));
    }

    @Test
    void aSentenceIsNotAKeyword() {
        assertEquals(List.of(new Plain("When played or Summoned from the deck, boost self by 3.")),
                AbilityText.parse("When played or Summoned from the deck, boost self by 3."));
        assertEquals(List.of(new Plain("Boost self twice.")), AbilityText.parse("Boost self twice."),
                "three words and a stop, but a sentence's");
        assertEquals(List.of(new Keyword("Shield", "")), AbilityText.parse("Shield."));
    }

    @Test
    void russianKeywordsToo() {
        assertEquals(List.of(new Keyword("Приказ", "Обнулите силу отряда."), new Keyword("Построение", "")),
                AbilityText.parse("Приказ: Обнулите силу отряда.\nПостроение."));
    }

    @Test
    void nothingIsNothing() {
        assertEquals(List.of(), AbilityText.parse(""));
        assertEquals(List.of(), AbilityText.parse("\n\n"));
    }
}
