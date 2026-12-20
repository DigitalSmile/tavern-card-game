package io.github.digitalsmile.tavern.tools.atlas.catalog;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.Layer;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/// Which files of the grabbed frame set (`ui/` below the dump root) become which sprites
/// (ADR 0040). The face layers come from the card database's "maximum" set: whole-card pictures of
/// 992 × 1424 that are transparent outside their part, so trimming them yields both the sprite and
/// its place on the card. The leader banners exist only at smaller sizes and come from there.
///
/// Keys are built from the rules' enums, lower case: `banner.northern_realms`, `rarity.epic`,
/// `trinket.stratagem`. Syndicate is out of scope (plan section 1) and left out.
public final class FrameCatalog {

    /// Largest number the card database draws as a picture.
    public static final int MAX_NUMBER = 20;

    private static final Path UI = Path.of("ui");
    private static final Path MAX = UI.resolve("img/assets/max");
    private static final Path HIGH = UI.resolve("img/assets/high");
    private static final Path MEDIUM = UI.resolve("img/assets/medium");
    private static final Path ABILITY_ICONS = MAX.resolve("ability");
    private static final Path SET_ICONS = UI.resolve("img/icon/search/set/black");
    private static final Path FACTION_ICONS = UI.resolve("image/icon/filter2");
    private static final Path UBER = UI.resolve("image/card/uber/assets");
    private static final Path CARD_BACKS = Path.of("cardbacks");

    private FrameCatalog() {
    }

    /// Every sprite expected below `dump`; the leader ability icons and set icons are whatever the
    /// grab found.
    public static List<SpriteSpec> of(Path dump) throws IOException {
        var specs = new ArrayList<SpriteSpec>(fixed());
        for (var id : stems(dump.resolve(ABILITY_ICONS))) {
            specs.add(SpriteSpec.layer("ability_icon." + id, AtlasKind.FRAME, Layer.ABILITY_ICON,
                    ABILITY_ICONS.resolve(id + ".png")));
        }
        for (var set : stems(dump.resolve(SET_ICONS))) {
            specs.add(SpriteSpec.icon("icon.set." + set, SET_ICONS.resolve(set + ".png")));
        }
        return List.copyOf(specs);
    }

    /// The sprites whose files are known up front.
    public static List<SpriteSpec> fixed() {
        var specs = new ArrayList<SpriteSpec>();
        for (var color : CardColor.values()) {
            specs.add(SpriteSpec.layer("border." + FrameKeys.key(color), AtlasKind.FRAME, Layer.BORDER,
                    MAX.resolve("other/border_" + FrameKeys.key(color) + ".png")));
        }
        for (var faction : Faction.values()) {
            var site = siteName(faction);
            specs.add(SpriteSpec.layer("banner." + FrameKeys.key(faction), AtlasKind.FRAME, Layer.BANNER,
                    MAX.resolve("banner/default_" + site + ".png")));
            specs.add(SpriteSpec.layer("banner.leader." + FrameKeys.key(faction), AtlasKind.FRAME, Layer.BANNER,
                    MAX.resolve("banner/ability_" + site + ".png"),
                    HIGH.resolve("banner/ability_" + site + ".png"),
                    MEDIUM.resolve("banner/ability_" + site + ".png")));
            specs.add(SpriteSpec.layer("provision_plate." + FrameKeys.key(faction), AtlasKind.FRAME, Layer.PROVISION_PLATE,
                    MAX.resolve("banner/provision_" + site + ".png")));
        }
        specs.add(SpriteSpec.layer("provision_icon", AtlasKind.FRAME, Layer.PROVISION_ICON,
                MAX.resolve("banner/provision_icon.png")));
        specs.add(SpriteSpec.layer("armor_icon", AtlasKind.FRAME, Layer.ARMOR_ICON,
                MAX.resolve("other/trinket_armor.png")));
        for (var type : CardType.values()) {
            trinket(type).ifPresent(file -> specs.add(SpriteSpec.layer("trinket." + FrameKeys.trinketKey(type),
                    AtlasKind.FRAME, Layer.TRINKET, MAX.resolve("other/" + file))));
        }
        specs.add(SpriteSpec.layer("ability_provision_icon", AtlasKind.FRAME, Layer.ABILITY_PROVISION_ICON,
                MAX.resolve("other/ability_provision.png")));
        for (var rarity : Rarity.values()) {
            specs.add(SpriteSpec.layer("rarity." + FrameKeys.key(rarity), AtlasKind.FRAME, Layer.RARITY,
                    MAX.resolve("other/rarity_" + FrameKeys.key(rarity) + ".png")));
        }
        for (int n = 0; n <= MAX_NUMBER; n++) {
            var digits = "%02d".formatted(n);
            specs.add(SpriteSpec.layer("power." + n, AtlasKind.NUMBERS, Layer.POWER,
                    MAX.resolve("number/power_" + digits + ".png")));
            specs.add(SpriteSpec.layer("armor." + n, AtlasKind.NUMBERS, Layer.ARMOR,
                    MAX.resolve("number/armor_" + digits + ".png")));
            specs.add(SpriteSpec.layer("provision." + n, AtlasKind.NUMBERS, Layer.PROVISION,
                    MAX.resolve("number/provision_" + digits + ".png")));
            specs.add(SpriteSpec.layer("ability_provision." + n, AtlasKind.NUMBERS, Layer.ABILITY_PROVISION,
                    MAX.resolve("number/ability_" + digits + ".png")));
        }
        for (var faction : Faction.values()) {
            specs.add(SpriteSpec.back("back." + FrameKeys.key(faction), CARD_BACKS.resolve(dumpName(faction) + ".png")));
            specs.add(SpriteSpec.icon("icon.faction." + FrameKeys.key(faction),
                    FACTION_ICONS.resolve("color_faction_" + dumpName(faction) + ".png")));
        }
        specs.add(SpriteSpec.icon("icon.mulligan", UBER.resolve("trinket-mulligan.png")));
        specs.add(SpriteSpec.icon("icon.leader", UBER.resolve("trinket-leader.png")));
        return List.copyOf(specs);
    }

    /// the card database's file of a type's trinket: units have none, leader abilities wear a crown.
    private static Optional<String> trinket(CardType type) {
        return Optional.ofNullable(switch (type) {
            case UNIT -> null;
            case SPECIAL -> "trinket_special.png";
            case ARTIFACT -> "trinket_artifact.png";
            case STRATAGEM -> "trinket_stratagem.png";
            case LEADER_ABILITY -> "ability_crown.png";
        });
    }

    /// The faction as the card database's banner files spell it (`northern-realms`, `monster`).
    static String siteName(Faction faction) {
        return dumpName(faction).replace('_', '-');
    }

    /// The faction as the dump spells it (`northern_realms`, `monster`).
    static String dumpName(Faction faction) {
        return faction == Faction.MONSTERS ? "monster" : FrameKeys.key(faction);
    }

    /// File names without `.png` in `dir`, sorted; none when the directory is missing.
    private static List<String> stems(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(f -> f.getFileName().toString())
                    .filter(name -> name.endsWith(".png"))
                    .map(name -> name.substring(0, name.length() - ".png".length()))
                    .sorted()
                    .toList();
        }
    }
}
