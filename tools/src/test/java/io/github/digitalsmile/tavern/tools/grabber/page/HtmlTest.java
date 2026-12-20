package io.github.digitalsmile.tavern.tools.grabber.page;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HtmlTest {

    @Test
    void decodesNamedDecimalAndHexEntities() {
        assertEquals("‣ a & b <c> \"d\" 'e' …", Html.decodeEntities("&#8227; a &amp; b &lt;c&gt; &quot;d&quot; &#039;e&#x27; &hellip;"));
    }

    @Test
    void keepsUnknownAndInvalidReferences() {
        assertEquals("&bogus; &#99999999999; $1", Html.decodeEntities("&bogus; &#99999999999; $1"));
    }

    @Test
    void toTextTurnsBreaksIntoSingleNewlinesAndKeepsBlankLines() {
        var html = "<span class=\"keyword order\">Order</span>: Gain 1.<br />\nCharges: 6<br />\n<br />\n    Last line.<br />\n   ";

        assertEquals("Order: Gain 1.\nCharges: 6\n\nLast line.", Html.toText(html));
    }

    @Test
    void trimFragmentKeepsMarkup() {
        assertEquals("<b>x</b>\ny", Html.trimFragment("  <b>x</b>   \n    y  "));
    }
}
