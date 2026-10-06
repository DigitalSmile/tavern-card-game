package io.github.digitalsmile.gwent.tools.atlas.manifest;

import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;

/// One page of an atlas: a PNG below the bake output.
///
/// @param file   `{atlas}-{index}.png`, relative to the bake output
public record AtlasPage(AtlasKind atlas, int index, String file, int width, int height) {

    /// The file name of a page.
    public static String fileName(AtlasKind atlas, int index) {
        return atlas.key() + "-" + index + ".png";
    }
}
