package io.github.digitalsmile.tavern.app.art;

import io.github.digitalsmile.tavern.app.card.face.FaceAssets;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The crests and the art of the pages before a game (ADR 0189).
@Tag("data")
class MenuArtTest {

    private static final CardData DATA = CardData.standard();

    @Test
    void withoutTheDumpThereAreNoPictures() {
        var art = MenuArt.of(Optional.empty(), id -> DATA.pool().find(id));
        assertSame(MenuArt.NONE, art);
        assertEquals(Optional.empty(), art.crest(Faction.MONSTERS));
        assertEquals(Optional.empty(), art.art(1, ArtCrop.BANNER));
        assertEquals(7, art.cover(7, List.of(1, 2)), "the leader stands for the deck");
    }

    @Test
    void aDeckIsCoveredByItsDearestGoldUnit(@TempDir Path dir) {
        var art = MenuArt.of(Optional.of(new FaceAssets(dir)), id -> DATA.pool().find(id));
        var deck = DeckPool.standard().find("nr-commandos").orElseThrow();
        var list = deck.list();
        int cover = art.cover(list.leaderId(), list.cardIds());
        var def = DATA.pool().find(cover).orElseThrow();
        assertEquals(CardColor.GOLD, def.color());
        assertEquals(CardType.UNIT, def.type());
        int dearest = list.cardIds().stream().map(id -> DATA.pool().find(id).orElseThrow())
                .filter(card -> card.color() == CardColor.GOLD && card.type() == CardType.UNIT)
                .mapToInt(CardDef::provision).max().orElseThrow();
        assertEquals(dearest, def.provision());
        assertEquals(list.leaderId(), art.cover(list.leaderId(), List.of()), "no gold unit: the leader");
        assertEquals(Optional.empty(), art.crest(Faction.NILFGAARD), "a dump without its atlas has no crests");
        assertEquals(Optional.empty(), art.art(cover, ArtCrop.BANNER), "nor art");
    }

    @Test
    void theDumpsIconAtlasHasEveryFactionsCrestAndTheArtIsCutAndScaled() {
        var assets = FaceAssets.locate();
        assumeTrue(assets.isPresent() && assets.get().atlas().isPresent(), "no dump");
        var art = MenuArt.of(assets, id -> DATA.pool().find(id));
        for (var faction : Faction.values()) {
            assertTrue(art.crest(faction).isPresent(), faction.name());
        }
        var leader = DeckPool.standard().find("nr-commandos").orElseThrow().list().leaderId();
        var file = assets.get().art(DATA.pool().find(leader).orElseThrow().artId());
        assumeTrue(file.isPresent(), "no art for the leader");
        var cut = MenuArt.Dumped.cut(file.get(), ArtCrop.STRIP);
        assertEquals(ArtCrop.STRIP.scaledWidth(), cut.width());
        assertEquals(ArtCrop.STRIP.scaledHeight(), cut.height());
        assertTrue(art.art(leader, ArtCrop.STRIP).isPresent());
    }
}
