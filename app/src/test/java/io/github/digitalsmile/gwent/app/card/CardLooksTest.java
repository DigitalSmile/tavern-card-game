package io.github.digitalsmile.gwent.app.card;

import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardLooksTest {

    @Test
    void factionTintsAreTheColourTokens() {
        var looks = CardLooks.standard();
        assertEquals(ColorTokens.bundled().find("northern-realms").orElseThrow().rgb(), looks.tint(Faction.NORTHERN_REALMS));
        assertEquals(0x403D38, looks.tint(Faction.NILFGAARD));
        assertEquals("scoiatael", CardLooks.token(Faction.SCOIATAEL));
        assertEquals("northern-realms", CardLooks.token(Faction.NORTHERN_REALMS));
    }

    @Test
    void goldCardsAndLeadersHaveAGoldFrame() {
        var looks = CardLooks.standard();
        var bronze = TestCards.unit(1, 3);
        var gold = TestCards.unit(2, 9, Faction.NILFGAARD, CardColor.GOLD, 10);
        assertFalse(looks.look(bronze, 1).gold());
        assertTrue(looks.look(gold, 1).gold());
        assertTrue(looks.look(TestCards.LEADER, 1).gold());
        assertEquals(looks.tint(Faction.NILFGAARD), looks.look(gold, 5).tint());
    }

    @Test
    void everyFactionNeedsATint() {
        assertThrows(IllegalArgumentException.class, () -> new CardLooks(Map.of(Faction.NEUTRAL, 0)));
    }
}
