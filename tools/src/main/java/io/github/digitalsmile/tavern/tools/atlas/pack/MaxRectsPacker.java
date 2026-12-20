package io.github.digitalsmile.tavern.tools.atlas.pack;

import io.github.digitalsmile.tavern.faces.geom.Rect;

import java.util.ArrayList;
import java.util.List;

/// Packs rectangles into pages with the MaxRects algorithm, best-short-side-fit rule
/// (Jylänki, "A Thousand Ways to Pack the Bin", 2010). The free space of a page is kept as a list
/// of maximal free rectangles; a placed rectangle splits every free rectangle it overlaps into up
/// to four, and free rectangles inside others are pruned.
///
/// Items are placed in the order given, each into the first page it fits; a page is opened when
/// none fits. The result depends only on the input, so a bake is reproducible.
public final class MaxRectsPacker {

    private final int pageWidth;
    private final int pageHeight;

    public MaxRectsPacker(int pageWidth, int pageHeight) {
        if (pageWidth <= 0 || pageHeight <= 0) {
            throw new IllegalArgumentException("page size " + pageWidth + "×" + pageHeight);
        }
        this.pageWidth = pageWidth;
        this.pageHeight = pageHeight;
    }

    /// A packer of square pages.
    public MaxRectsPacker(int pageSize) {
        this(pageSize, pageSize);
    }

    /// Where an item went: its page and its rectangle there (of the requested size).
    public record Placement(int page, Rect rect) {
    }

    /// The placements of items with the given sizes, in input order.
    ///
    /// @throws IllegalArgumentException if an item is larger than a page
    public List<Placement> pack(List<Size> sizes) {
        var pages = new ArrayList<List<Rect>>();
        var placements = new ArrayList<Placement>(sizes.size());
        for (var size : sizes) {
            if (size.width() > pageWidth || size.height() > pageHeight) {
                throw new IllegalArgumentException(size + " does not fit a page of " + pageWidth + "×" + pageHeight);
            }
            Placement placement = null;
            for (int p = 0; p < pages.size() && placement == null; p++) {
                placement = place(pages.get(p), p, size);
            }
            if (placement == null) {
                var free = new ArrayList<Rect>();
                free.add(new Rect(0, 0, pageWidth, pageHeight));
                pages.add(free);
                placement = place(free, pages.size() - 1, size);
            }
            placements.add(placement);
        }
        return List.copyOf(placements);
    }

    /// A width and a height to place.
    public record Size(int width, int height) {

        public long area() {
            return (long) width * height;
        }
    }

    private static Placement place(List<Rect> free, int page, Size size) {
        Rect best = null;
        int bestShort = Integer.MAX_VALUE;
        int bestLong = Integer.MAX_VALUE;
        for (var f : free) {
            if (size.width() <= f.width() && size.height() <= f.height()) {
                int dx = f.width() - size.width();
                int dy = f.height() - size.height();
                int shortSide = Math.min(dx, dy);
                int longSide = Math.max(dx, dy);
                if (shortSide < bestShort || (shortSide == bestShort && longSide < bestLong)) {
                    best = new Rect(f.x(), f.y(), size.width(), size.height());
                    bestShort = shortSide;
                    bestLong = longSide;
                }
            }
        }
        if (best == null) {
            return null;
        }
        split(free, best);
        prune(free);
        return new Placement(page, best);
    }

    /// Replaces every free rectangle `used` overlaps by the parts of it outside `used`.
    private static void split(List<Rect> free, Rect used) {
        var added = new ArrayList<Rect>();
        for (var it = free.iterator(); it.hasNext(); ) {
            var f = it.next();
            if (!f.intersects(used)) {
                continue;
            }
            it.remove();
            if (used.x() > f.x()) {
                added.add(new Rect(f.x(), f.y(), used.x() - f.x(), f.height()));
            }
            if (used.right() < f.right()) {
                added.add(new Rect(used.right(), f.y(), f.right() - used.right(), f.height()));
            }
            if (used.y() > f.y()) {
                added.add(new Rect(f.x(), f.y(), f.width(), used.y() - f.y()));
            }
            if (used.bottom() < f.bottom()) {
                added.add(new Rect(f.x(), used.bottom(), f.width(), f.bottom() - used.bottom()));
            }
        }
        free.addAll(added);
    }

    /// Drops free rectangles that lie inside another one (of two equal ones, the later goes).
    private static void prune(List<Rect> free) {
        for (int i = 0; i < free.size(); i++) {
            for (int j = i + 1; j < free.size(); j++) {
                if (free.get(i).contains(free.get(j))) {
                    free.remove(j--);
                } else if (free.get(j).contains(free.get(i))) {
                    free.remove(i--);
                    break;
                }
            }
        }
    }
}
