package io.github.digitalsmile.tavern.app.match.inspect;

import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup.Paragraph;
import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup.Pause;
import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup.Span;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbilityMarkupTest {

    @Test
    void keywordsAreSpansWhereverTheyStand() {
        assertEquals(List.of(
                        new Paragraph(List.of(Span.keyword("Deploy", "deploy"), Span.plain(": "),
                                Span.keyword("Consume", "consume"), Span.plain(" an allied unit."))),
                        new Paragraph(List.of(Span.keyword("Bonded", "bonded"), Span.plain(": Also "),
                                Span.keyword("Spawn", "spawn"), Span.plain(" a Harpy Egg on this row.")))),
                AbilityMarkup.parse("<span class=\"keyword deploy\">Deploy</span>: <span class=\"keyword consume\">"
                        + "Consume</span> an allied unit.\n<span class=\"keyword bonded\">Bonded</span>: Also "
                        + "<span class=\"keyword spawn\">Spawn</span> a Harpy Egg on this row.\n"));
    }

    @Test
    void aLoneKeywordAndAPause() {
        assertEquals(List.of(
                        new Paragraph(List.of(Span.keyword("Thrive", "thrive"), Span.plain("."))),
                        new Paragraph(List.of(Span.keyword("Charges", "charges"), Span.plain(": 3"))),
                        new Pause(),
                        new Paragraph(List.of(Span.plain("This ability adds 16 provisions to your deck's limit.")))),
                AbilityMarkup.parse("<span class=\"keyword thrive\">Thrive</span>. \n<span class=\"keyword charges\">"
                        + "Charges</span>: 3\n\n\nThis ability adds 16 provisions to your deck's limit.\n\n"));
    }

    @Test
    void theKeyIsLowerCasedAndAKeywordWithoutAKeyIsPlain() {
        assertEquals(List.of(new Paragraph(List.of(Span.keyword("Deploy", "deploy"), Span.plain(": boost.")))),
                AbilityMarkup.parse("<span class=\"keyword Deploy\">Deploy</span>: boost."));
        assertEquals(List.of(new Paragraph(List.of(Span.plain("Deploy: boost.")))),
                AbilityMarkup.parse("<span class=\"keyword\">Deploy:</span> boost."), "joined into one plain span");
    }

    @Test
    void otherTagsAreDroppedAndRussianKeywordsWork() {
        assertEquals(List.of(new Paragraph(List.of(Span.keyword("Размещение", "deploy"),
                        Span.plain(": нанесите 2 ед. урона.")))),
                AbilityMarkup.parse("<b><span class=\"keyword deploy\">Размещение</span>: нанесите 2 ед. урона.</b>"));
    }

    @Test
    void plainTextIsAParagraphALine() {
        assertEquals(List.of(new Paragraph(List.of(Span.plain("Order: Reset the power of a unit."))), new Pause(),
                        new Paragraph(List.of(Span.plain("Charges: 3")))),
                AbilityMarkup.plain("Order: Reset the power of a unit.\n\nCharges: 3\n"));
    }

    @Test
    void nothingIsNothing() {
        assertEquals(List.of(), AbilityMarkup.parse(""));
        assertEquals(List.of(), AbilityMarkup.parse("\n\n"));
        assertEquals(List.of(), AbilityMarkup.plain(" \n"));
    }
}
