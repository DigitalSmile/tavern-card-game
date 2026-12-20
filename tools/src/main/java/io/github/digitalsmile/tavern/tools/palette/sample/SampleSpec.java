package io.github.digitalsmile.tavern.tools.palette.sample;

import io.github.digitalsmile.tavern.faces.geom.Rect;

import java.util.List;

/// Where a colour token is sampled: regions of one reference picture.
///
/// @param token   colour token name
/// @param image   picture, relative to the reference directory
/// @param regions regions of flat colour in that picture
/// @param note    what the regions show (`leading score digits, round 2`)
public record SampleSpec(String token, String image, List<Rect> regions, String note) {

    public SampleSpec {
        if (regions.isEmpty()) {
            throw new IllegalArgumentException(token + ": no region");
        }
        regions = List.copyOf(regions);
    }

    /// `image x,y,w,h; x,y,w,h`: where the value was sampled, for the token file.
    public String describe() {
        var parts = regions.stream().map(r -> r.x() + "," + r.y() + "," + r.width() + "," + r.height()).toList();
        return image + " " + String.join("; ", parts);
    }
}
