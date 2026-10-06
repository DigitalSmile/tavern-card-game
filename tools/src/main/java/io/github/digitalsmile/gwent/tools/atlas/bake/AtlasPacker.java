package io.github.digitalsmile.gwent.tools.atlas.bake;

import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.image.Pixels;
import io.github.digitalsmile.gwent.tools.atlas.manifest.AtlasPage;
import io.github.digitalsmile.gwent.tools.atlas.manifest.BakedPiece;
import io.github.digitalsmile.gwent.tools.atlas.manifest.BakedSprite;
import io.github.digitalsmile.gwent.tools.atlas.pack.MaxRectsPacker;
import io.github.digitalsmile.gwent.tools.atlas.pack.MaxRectsPacker.Placement;
import io.github.digitalsmile.gwent.tools.atlas.pack.MaxRectsPacker.Size;
import io.github.digitalsmile.gwent.tools.geom.Rect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;

/// Lays the sprites of one atlas out on pages and draws the pages.
///
/// Pieces are placed largest side first (ties by key and piece, so a bake is reproducible), each
/// with `gutter` pixels of repeated edge around it. An atlas goes onto one page when it can: the
/// smallest power-of-two page (squarer first on equal area) up to `pageSize` a side that holds
/// every piece. Otherwise it fills pages of `pageSize` square, each cut down to the smallest
/// power-of-two width and height that hold its sprites.
public final class AtlasPacker {

    private final int pageSize;
    private final int gutter;

    public AtlasPacker(int pageSize, int gutter) {
        this.pageSize = pageSize;
        this.gutter = gutter;
    }

    /// The pages of an atlas: their manifest entries, their pixels (same order) and the sprites on them.
    public record Packed(List<AtlasPage> pages, List<Pixels> images, List<BakedSprite> sprites) {
    }

    public Packed pack(AtlasKind atlas, List<LoadedSprite> loaded) {
        var items = new ArrayList<Item>();
        for (var sprite : loaded) {
            for (int i = 0; i < sprite.pieces().size(); i++) {
                items.add(new Item(sprite, i, sprite.pieces().get(i)));
            }
        }
        items.sort(Comparator.<Item>comparingInt(item -> Math.max(item.piece().pixels().width(), item.piece().pixels().height()))
                .reversed()
                .thenComparing(item -> item.sprite().spec().key())
                .thenComparingInt(Item::index));
        var sizes = items.stream()
                .map(item -> new Size(item.piece().pixels().width() + 2 * gutter, item.piece().pixels().height() + 2 * gutter))
                .toList();
        var placements = onePage(sizes).orElseGet(() -> new MaxRectsPacker(pageSize).pack(sizes));

        int pageCount = placements.stream().mapToInt(Placement::page).max().orElse(-1) + 1;
        var widths = new int[pageCount];
        var heights = new int[pageCount];
        for (var p : placements) {
            widths[p.page()] = Math.max(widths[p.page()], p.rect().right());
            heights[p.page()] = Math.max(heights[p.page()], p.rect().bottom());
        }
        var pages = new ArrayList<AtlasPage>(pageCount);
        var images = new ArrayList<Pixels>(pageCount);
        for (int i = 0; i < pageCount; i++) {
            int w = powerOfTwo(widths[i]);
            int h = powerOfTwo(heights[i]);
            pages.add(new AtlasPage(atlas, i, AtlasPage.fileName(atlas, i), w, h));
            images.add(Pixels.blank(w, h));
        }
        var baked = new IdentityHashMap<LoadedSprite, BakedPiece[]>();
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            var slot = placements.get(i);
            var pixels = item.piece().pixels();
            var rect = new Rect(slot.rect().x() + gutter, slot.rect().y() + gutter, pixels.width(), pixels.height());
            images.get(slot.page()).blit(pixels, rect.x(), rect.y(), gutter);
            baked.computeIfAbsent(item.sprite(), s -> new BakedPiece[s.pieces().size()])[item.index()] =
                    new BakedPiece(slot.page(), rect, item.piece().card());
        }
        var sprites = loaded.stream()
                .map(s -> new BakedSprite(s.spec().key(), atlas, List.of(baked.get(s)), s.spec().layer(), s.source()))
                .sorted(Comparator.comparing(BakedSprite::key))
                .toList();
        return new Packed(List.copyOf(pages), List.copyOf(images), sprites);
    }

    /// A piece to place: the `index`th of `sprite`'s pieces.
    private record Item(LoadedSprite sprite, int index, LoadedSprite.Piece piece) {
    }

    /// The placements on the smallest single page that holds all `sizes`, if one up to `pageSize` does.
    private Optional<List<Placement>> onePage(List<Size> sizes) {
        long area = sizes.stream().mapToLong(Size::area).sum();
        int widest = sizes.stream().mapToInt(Size::width).max().orElse(1);
        int tallest = sizes.stream().mapToInt(Size::height).max().orElse(1);
        var pages = new ArrayList<Size>();
        for (int w = powerOfTwo(widest); w <= pageSize; w <<= 1) {
            for (int h = powerOfTwo(tallest); h <= pageSize; h <<= 1) {
                if ((long) w * h >= area) {
                    pages.add(new Size(w, h));
                }
            }
        }
        pages.sort(Comparator.comparingLong(Size::area)
                .thenComparingInt(p -> Math.max(p.width(), p.height()))
                .thenComparingInt(Size::height));
        for (var page : pages) {
            var placements = new MaxRectsPacker(page.width(), page.height()).pack(sizes);
            if (placements.stream().allMatch(p -> p.page() == 0)) {
                return Optional.of(placements);
            }
        }
        return Optional.empty();
    }

    /// The smallest power of two at least `value` (and at least 1).
    static int powerOfTwo(int value) {
        return value <= 1 ? 1 : Integer.highestOneBit(value - 1) << 1;
    }
}
