package io.github.digitalsmile.tavern.tools.grabber.plan;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/// the card database serves the same picture in several sizes, told apart by one path segment:
/// card art `…/art/{low|medium|high|max}/…`, frame set `img/assets/{low|medium|high|max}/…` and
/// `image/card/{low|medium|high|uber}/assets/…`. Each size is the next one scaled by ½, so only
/// the largest is worth downloading; the asset baker derives the smaller ones (plan section 8).
public final class SizeVariants {

    /// Size segments, smallest to largest. `uber` (old frame set) and `max` never share a tree.
    public static final List<String> SIZES = List.of("low", "medium", "high", "max", "uber");

    private SizeVariants() {
    }

    /// Groups URLs that differ only in their size segment, each group largest first, in the order
    /// the groups were first seen. URLs without a size segment form groups of one.
    public static List<List<URI>> largestFirst(Collection<URI> urls) {
        var groups = new LinkedHashMap<String, List<URI>>();
        for (var url : urls) {
            var key = sizeIndex(url)
                    .map(i -> withSegment(url, i, "{size}"))
                    .orElse(url.toString());
            groups.computeIfAbsent(key, _ -> new ArrayList<>()).add(url);
        }
        var result = new ArrayList<List<URI>>();
        for (var group : groups.values()) {
            group.sort(Comparator.comparingInt(SizeVariants::rank).reversed());
            result.add(List.copyOf(group));
        }
        return result;
    }

    /// Rank of the URL's size segment in [#SIZES]; -1 without one.
    static int rank(URI url) {
        return sizeIndex(url).map(i -> SIZES.indexOf(segments(url)[i])).orElse(-1);
    }

    private static Optional<Integer> sizeIndex(URI url) {
        var parts = segments(url);
        for (var i = 0; i < parts.length; i++) {
            if (SIZES.contains(parts[i])) {
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }

    private static String withSegment(URI url, int index, String replacement) {
        var parts = segments(url);
        parts[index] = replacement;
        return url.getScheme() + "://" + url.getRawAuthority() + String.join("/", parts);
    }

    private static String[] segments(URI url) {
        return url.getRawPath().split("/", -1);
    }
}
