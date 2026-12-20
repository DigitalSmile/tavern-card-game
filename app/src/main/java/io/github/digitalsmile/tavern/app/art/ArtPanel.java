package io.github.digitalsmile.tavern.app.art;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.core.image.ImageSource;
import dev.goldberry.widgets.core.image.ImageView;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/// A panel over a card's art (ADR 0189): the picture fills it, cut to its shape, a shade darkens it towards
/// the words laid over it. Without the art the panel is the shade on its own colour. The stylesheet sizes the
/// panel through its classes; its art is [#ART] (or [#BLANK] when there is none) and the words' column [#OVER].
public final class ArtPanel {

    public static final String CLASS = "art-panel";
    public static final String ART = "art-panel-art";
    public static final String BLANK = "art-panel-blank";
    public static final String OVER = "art-panel-over";

    private ArtPanel() {
    }

    /// The panel with `art` under `over`, described by `alt`.
    ///
    /// @param attributes the panel's id and classes; [#CLASS] is added
    public static Widget of(Optional<ImageSource> art, String alt, List<Widget> over, Attributes attributes) {
        Widget base = art.<Widget>map(source -> new ImageView(source, alt).fit(Fit.COVER)
                        .withAttributes(Attributes.NONE.classes(ART)))
                .orElseGet(() -> new Column(List.of(), Attributes.NONE.classes(ART, BLANK)));
        var classes = Stream.concat(Stream.of(CLASS), attributes.classes().stream()).distinct().toArray(String[]::new);
        return new Stack(List.of(base, new Column(over, Attributes.NONE.classes(OVER))), attributes.classes(classes));
    }
}
