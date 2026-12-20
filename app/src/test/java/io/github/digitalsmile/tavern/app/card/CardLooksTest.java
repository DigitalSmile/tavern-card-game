package io.github.digitalsmile.tavern.app.card;

import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.card.face.FaceKey;
import io.github.digitalsmile.tavern.app.premium.VideoKey;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.card.CardPremium;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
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
    void withoutFacesTheLooksNameNoComposedFace() {
        var looks = CardLooks.standard();
        assertEquals(CardLook.NO_FACE, looks.look(TestCards.unit(1, 3), 1).face());
        assertEquals(new CardLook(0x000000, false, 0), looks.back(Faction.NILFGAARD));
        assertTrue(looks.style().isEmpty());
    }

    @Test
    void artworkNamesTheFrontAndTheBackAndTheSimpleStyleNeither() {
        var art = CardLooks.standard().faces(CardStyle.ARTWORK);
        var look = art.look(TestCards.unit(7, 3), 1);
        assertEquals(FaceKey.front(7, CardStyle.ARTWORK), FaceKey.of(look.face()));
        assertEquals(CardLook.NO_FACE, look.back(), "a front's back is the deck's");
        assertEquals(FaceKey.back(Faction.SKELLIGE, CardStyle.ARTWORK), FaceKey.of(art.back(Faction.SKELLIGE).back()));
        var simple = CardLooks.standard().faces(CardStyle.SIMPLE);
        assertEquals(CardLook.NO_FACE, simple.look(TestCards.unit(7, 3), 1).face(), "a simple face is the shader's");
        assertEquals(CardLook.NO_FACE, simple.back(Faction.SKELLIGE).back(), "a simple back is procedural");
    }

    @Test
    void modernLooksDrawEveryBackNeutral() {
        var art = CardLooks.standard().faces(CardStyle.ARTWORK).neutralBacks().premium(_ -> true);
        for (var faction : Faction.values()) {
            assertEquals(FaceKey.back(Faction.NEUTRAL, CardStyle.ARTWORK), FaceKey.of(art.back(faction).back()), "ADR 0182");
        }
    }

    @Test
    void aCardWithAVideoNamesItsOverlayAndVideoInTheArtworkStyleOnly() {
        var art = CardLooks.standard().faces(CardStyle.ARTWORK).premium(id -> id == 7);
        var premium = art.look(TestCards.unit(7, 3), 1).premium();
        assertEquals(FaceKey.overlay(7), FaceKey.of(premium.overlay()));
        assertEquals(VideoKey.board(7), premium.video());
        assertEquals(CardPremium.NONE, art.look(TestCards.unit(8, 3), 1).premium(), "no video baked");
        assertEquals(CardPremium.NONE, art.back(Faction.SKELLIGE).premium(), "a back never moves");
        assertEquals(premium, art.faces(CardStyle.ARTWORK).look(TestCards.unit(7, 3), 1).premium(), "kept by a restyle");
        var simple = art.faces(CardStyle.SIMPLE);
        assertEquals(CardPremium.NONE, simple.look(TestCards.unit(7, 3), 1).premium(), "the simple style stays simple");
    }

    @Test
    void everyFactionNeedsATint() {
        assertThrows(IllegalArgumentException.class, () -> new CardLooks(Map.of(Faction.NEUTRAL, 0)));
    }
}
