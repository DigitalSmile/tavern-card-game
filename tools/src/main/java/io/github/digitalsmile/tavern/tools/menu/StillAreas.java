package io.github.digitalsmile.tavern.tools.menu;

import java.util.List;
import java.util.Map;

/// Parts of a backdrop that look like fire by their colours and are not (ADR 0131): the mask leaves
/// them still, so they neither sway nor flicker nor shed embers.
///
/// - The war camp's setting sun: an orange disc as bright and warm as a flame.
public final class StillAreas {

    /// A box over the picture, in fractions of its width and height from its top left.
    public record Area(double left, double top, double right, double bottom) {

        public Area {
            if (!(0 <= left && left < right && right <= 1 && 0 <= top && top < bottom && bottom <= 1)) {
                throw new IllegalArgumentException("an area from (%s, %s) to (%s, %s)".formatted(left, top, right,
                        bottom));
            }
        }

        /// Whether the point `(u, v)` lies in it.
        public boolean contains(double u, double v) {
            return u >= left && u < right && v >= top && v < bottom;
        }
    }

    /// The areas by backdrop key.
    private static final Map<String, List<Area>> AREAS = Map.of(
            "war-camp-at-dusk", List.of(new Area(0.69, 0.32, 0.77, 0.43)));

    private StillAreas() {
    }

    /// The still areas of the backdrop `key`; none for most.
    public static List<Area> of(String key) {
        return AREAS.getOrDefault(key, List.of());
    }
}
