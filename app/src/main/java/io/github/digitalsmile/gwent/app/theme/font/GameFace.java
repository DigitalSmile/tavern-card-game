package io.github.digitalsmile.gwent.app.theme.font;

import dev.goldberry.assets.BundledFont.Style;
import dev.goldberry.text.font.FontSource;

import java.io.InputStream;
import java.util.List;

/// The game's own faces (ADR 0132; `assets-local/fonts/spectral/README.md`): Spectral SC for display
/// (titles, buttons, labels), Spectral for names, text and flavour, in place of Inter. The files
/// come from `assets-local/fonts/spectral`, which the build copies beside this class with their licence
/// (SIL OFL 1.1). Card numbers stay in Inter, as they were.
///
/// @param family how a stylesheet names it
/// @param weight its CSS weight
/// @param style  upright or italic
/// @param file   the file beside this class
public record GameFace(String family, int weight, Style style, String file) {

    /// The display family: small capitals for lowercase letters.
    public static final String DISPLAY = "Spectral SC";
    /// The title and text family, which keeps its case.
    public static final String TEXT = "Spectral";

    /// Every face the game ships.
    public static final List<GameFace> ALL = List.of(
            new GameFace(DISPLAY, 700, Style.UPRIGHT, "SpectralSC-Bold.ttf"),
            new GameFace(DISPLAY, 600, Style.UPRIGHT, "SpectralSC-SemiBold.ttf"),
            new GameFace(TEXT, 600, Style.UPRIGHT, "Spectral-SemiBold.ttf"),
            new GameFace(TEXT, 500, Style.UPRIGHT, "Spectral-Medium.ttf"),
            new GameFace(TEXT, 500, Style.ITALIC, "Spectral-MediumItalic.ttf"));

    /// The faces for `Application.fonts()` and offscreen sessions, each read when first drawn.
    public static List<FontSource> sources() {
        return ALL.stream().map(GameFace::source).toList();
    }

    /// The faces whose files are not beside this class: a build without `assets-local/fonts`.
    public static List<GameFace> missing() {
        return ALL.stream().filter(face -> GameFace.class.getResource(face.file()) == null).toList();
    }

    /// This face for the font book, read with the game's own access.
    public FontSource source() {
        return FontSource.stream(family, weight, style, this::open);
    }

    private InputStream open() {
        return GameFace.class.getResourceAsStream(file);
    }

    @Override
    public String toString() {
        return family + " " + weight + (style == Style.ITALIC ? " italic" : "") + " (" + file + ")";
    }
}
