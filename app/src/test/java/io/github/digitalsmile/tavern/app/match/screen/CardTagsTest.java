package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.app.match.inspect.AbilityMarkup;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/// The hovered card's ability is set from its markup when the card has one, so its keywords are
/// accented; else from its plain text (ADR 0155).
class CardTagsTest {

    private static final CardLabels LABELS = new CardLabels(BoardScene::board, Map::of,
            LabelInks.of(ColorTokens.bundled()));

    @Test
    void theMarkupIsUsedWhenTheCardHasOne() {
        var tags = new CardTags(LABELS, id -> id == 7 ? "<span class=\"keyword deploy\">Deploy</span>: Boost self by 2." : "");
        var marked = new CardLabels.AbilityTag(0, 0, 0.1f, 0.1f, "Deploy: Boost self by 2.", 7);
        assertEquals(AbilityMarkup.parse("<span class=\"keyword deploy\">Deploy</span>: Boost self by 2."),
                tags.parts(marked));
        var bare = new CardLabels.AbilityTag(0, 0, 0.1f, 0.1f, "Order: Draw a card.", 8);
        assertEquals(AbilityMarkup.plain("Order: Draw a card."), tags.parts(bare), "no markup: the plain text");
        var unknown = new CardLabels.AbilityTag(0, 0, 0.1f, 0.1f, "Order: Draw a card.");
        assertEquals(AbilityMarkup.plain("Order: Draw a card."), new CardTags(LABELS).parts(unknown));
    }

    @Test
    void eachAccentHasItsInk() {
        assertEquals(CardTags.KEYWORDS, CardTags.ink(AbilityBox.Accent.KEYWORD));
        assertEquals(CardTags.NUMBERS, CardTags.ink(AbilityBox.Accent.NUMBER));
        assertEquals(CardTags.WORDS, CardTags.ink(AbilityBox.Accent.PLAIN));
        assertNotEquals(CardTags.WORDS, CardTags.KEYWORDS);
        assertEquals(3, List.of(CardTags.WORDS, CardTags.KEYWORDS, CardTags.NUMBERS).stream().distinct().count());
    }
}
