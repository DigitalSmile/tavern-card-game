package io.github.digitalsmile.tavern.tools.atlas.catalog;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.Layer;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.tools.atlas.Pictures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrameCatalogTest {

    @Test
    void keysAreUniqueAndEveryFaceLayerHasSprites() {
        var specs = FrameCatalog.fixed();
        var keys = new HashSet<String>();
        specs.forEach(s -> assertTrue(keys.add(s.key()), "duplicate " + s.key()));
        var layers = EnumSet.noneOf(Layer.class);
        specs.forEach(s -> s.layer().ifPresent(layers::add));
        layers.add(Layer.ART);
        layers.add(Layer.ABILITY_ICON);
        assertEquals(EnumSet.allOf(Layer.class), layers, "only the art and the leader icons (found in the dump) are not fixed");
    }

    @Test
    void factionFilesFollowTavernOnesSpelling() {
        assertEquals(Path.of("ui/img/assets/max/banner/default_northern-realms.png"),
                spec("banner.northern_realms").candidates().getFirst());
        assertEquals(Path.of("ui/img/assets/max/banner/provision_monster.png"),
                spec("provision_plate.monsters").candidates().getFirst());
        assertEquals(Path.of("cardbacks/northern_realms.png"), spec("back.northern_realms").candidates().getFirst());
        assertEquals(Path.of("ui/image/icon/filter2/color_faction_monster.png"),
                spec("icon.faction.monsters").candidates().getFirst());
        for (var faction : Faction.values()) {
            assertTrue(FrameCatalog.fixed().stream().anyMatch(s -> s.key().equals("banner." + FrameKeys.key(faction))));
        }
    }

    @Test
    void leaderBannersFallBackToSmallerSizes() {
        assertEquals(List.of(
                        Path.of("ui/img/assets/max/banner/ability_skellige.png"),
                        Path.of("ui/img/assets/high/banner/ability_skellige.png"),
                        Path.of("ui/img/assets/medium/banner/ability_skellige.png")),
                spec("banner.leader.skellige").candidates());
    }

    @Test
    void trinketsByTypeAndNumbersUpToTwenty() {
        assertEquals("leader", FrameKeys.trinketKey(CardType.LEADER_ABILITY));
        assertEquals(Path.of("ui/img/assets/max/other/ability_crown.png"), spec("trinket.leader").candidates().getFirst());
        assertFalse(FrameCatalog.fixed().stream().anyMatch(s -> s.key().equals("trinket.unit")));
        assertEquals(Path.of("ui/img/assets/max/number/power_07.png"), spec("power.7").candidates().getFirst());
        assertEquals(Path.of("ui/img/assets/max/number/ability_20.png"), spec("ability_provision.20").candidates().getFirst());
        assertEquals(AtlasKind.NUMBERS, spec("armor.0").atlas());
    }

    @Test
    void iconsAndBacksAreOutsideTheFaceStack() {
        var back = spec("back.nilfgaard");
        assertTrue(back.cardSpace());
        assertEquals(Optional.empty(), back.layer());
        var icon = spec("icon.mulligan");
        assertFalse(icon.cardSpace());
        assertEquals(AtlasKind.ICONS, icon.atlas());
    }

    @Test
    void leaderIconsAndSetIconsComeFromTheDump(@TempDir Path dump) throws IOException {
        var picture = Pictures.with(4, 4, Pictures.RED);
        Pictures.write(picture, dump.resolve("ui/img/assets/max/ability/200160.png"));
        Pictures.write(picture, dump.resolve("ui/img/assets/max/ability/122105.png"));
        Pictures.write(picture, dump.resolve("ui/img/icon/search/set/black/thronebreaker.png"));
        var specs = FrameCatalog.of(dump);
        var icons = specs.stream().map(SpriteSpec::key).filter(k -> k.startsWith("ability_icon.")).toList();
        assertEquals(List.of("ability_icon.122105", "ability_icon.200160"), icons);
        var set = specs.stream().filter(byKey("icon.set.thronebreaker")).findFirst().orElseThrow();
        assertEquals(AtlasKind.ICONS, set.atlas());
        assertEquals(FrameCatalog.fixed().size() + 3, specs.size());
        assertEquals(FrameCatalog.fixed().size(), FrameCatalog.of(dump.resolve("absent")).size());
    }

    private static SpriteSpec spec(String key) {
        return FrameCatalog.fixed().stream().filter(byKey(key)).findFirst().orElseThrow(() -> new AssertionError(key));
    }

    private static Predicate<SpriteSpec> byKey(String key) {
        return s -> s.key().equals(key);
    }
}
