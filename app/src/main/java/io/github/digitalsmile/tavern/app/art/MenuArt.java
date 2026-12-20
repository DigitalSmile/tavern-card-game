package io.github.digitalsmile.tavern.app.art;

import dev.goldberry.image.Image;
import dev.goldberry.render.model.PhysicalRect;
import dev.goldberry.widgets.core.image.ImageSource;
import io.github.digitalsmile.tavern.app.card.face.FaceAssets;
import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.AtlasManifest;
import io.github.digitalsmile.tavern.faces.atlas.BakedSprite;
import io.github.digitalsmile.tavern.faces.layout.FrameKeys;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntFunction;

/// The pictures the menus show besides the UI kit (ADR 0189): the factions' crests, cut from the frame
/// set's icon atlas, and parts of the cards' art ([ArtCrop]) for decks and leaders. Without the asset dump
/// there are none, and the pages draw their words alone.
///
/// The art is read, cut and scaled by the toolkit's shared image loader on its own threads, once a part,
/// so a page shows it a moment after it opens.
public interface MenuArt {

    /// No pictures at all.
    MenuArt NONE = new MenuArt() {
        @Override
        public Optional<ImageSource> crest(Faction faction) {
            return Optional.empty();
        }

        @Override
        public Optional<ImageSource> art(int cardId, ArtCrop crop) {
            return Optional.empty();
        }
    };

    /// The crest of `faction`, if the frame set has it.
    Optional<ImageSource> crest(Faction faction);

    /// The part `crop` of the art of the card `cardId`, if the card and its art are there.
    Optional<ImageSource> art(int cardId, ArtCrop crop);

    /// The card whose art stands for a deck of `cards` led by `leader` (ADR 0189): its dearest gold unit, the
    /// first of them on a tie; a leader ability's art is an emblem rather than a scene, so it stands for a
    /// deck only when the deck has no gold unit.
    default int cover(int leader, List<Integer> cards) {
        return leader;
    }

    /// The pictures of the asset dump `assets` (none without it), the cards found by `defs`.
    static MenuArt of(Optional<FaceAssets> assets, IntFunction<Optional<CardDef>> defs) {
        Objects.requireNonNull(defs, "defs");
        return assets.<MenuArt>map(found -> new Dumped(found, crests(found), defs)).orElse(NONE);
    }

    /// The crests' places on the icon atlas's page, by faction; none when the atlas cannot be read.
    private static Map<Faction, ImageSource> crests(FaceAssets assets) {
        var crests = new EnumMap<Faction, ImageSource>(Faction.class);
        var dir = assets.atlas();
        if (dir.isEmpty()) {
            return crests;
        }
        try {
            var manifest = AtlasManifest.read(dir.get().resolve("manifest.json"));
            var pages = manifest.pages(AtlasKind.ICONS);
            for (var faction : Faction.values()) {
                manifest.sprite("icon.faction." + FrameKeys.key(faction))
                        .flatMap(sprite -> region(sprite, index -> dir.get().resolve(pages.get(index).file())))
                        .ifPresent(source -> crests.put(faction, source));
            }
        } catch (IOException | RuntimeException e) {
            Dumped.LOG.warn("cannot read the icon atlas at {}: {}; the factions show no crests", dir.get(),
                    e.getMessage());
        }
        return crests;
    }

    /// The first piece of `sprite` on its page.
    private static Optional<ImageSource> region(BakedSprite sprite, IntFunction<Path> pages) {
        return sprite.pieces().stream().findFirst().map(piece -> ImageSource.region(ImageSource.file(
                pages.apply(piece.page())), new PhysicalRect(piece.rect().x(), piece.rect().y(), piece.rect().width(),
                piece.rect().height())));
    }

    /// The pictures of an asset dump.
    record Dumped(FaceAssets assets, Map<Faction, ImageSource> crests, IntFunction<Optional<CardDef>> defs)
            implements MenuArt {

        static final Logger LOG = LoggerFactory.getLogger(MenuArt.class);

        public Dumped {
            Objects.requireNonNull(assets, "assets");
            crests = Map.copyOf(crests);
            Objects.requireNonNull(defs, "defs");
        }

        @Override
        public Optional<ImageSource> crest(Faction faction) {
            return Optional.ofNullable(crests.get(faction));
        }

        @Override
        public int cover(int leader, List<Integer> cards) {
            return cards.stream().map(defs::apply).flatMap(Optional::stream)
                    .filter(def -> def.color() == CardColor.GOLD && def.type() == CardType.UNIT)
                    .max(Comparator.comparingInt(CardDef::provision).thenComparing(def -> -cards.indexOf(def.id())))
                    .map(CardDef::id).orElse(leader);
        }

        @Override
        public Optional<ImageSource> art(int cardId, ArtCrop crop) {
            return defs.apply(cardId).flatMap(def -> assets.art(def.artId())).map(file ->
                    ImageSource.supplied("menu-art:" + file + "#" + crop.key(), () -> cut(file, crop)));
        }

        /// The part `crop` of the art in `file`, scaled.
        static Image cut(Path file, ArtCrop crop) {
            var whole = Image.decode(file);
            return whole.cropped(crop.in(whole.width(), whole.height())).scaled(crop.scaledWidth(), crop.scaledHeight());
        }
    }
}
