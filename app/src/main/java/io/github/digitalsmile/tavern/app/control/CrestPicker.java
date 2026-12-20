package io.github.digitalsmile.tavern.app.control;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.core.image.ImageSource;
import dev.goldberry.widgets.core.image.ImageView;
import dev.goldberry.widgets.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

/// A faction chosen by its crest (ADR 0189): a row of emblems in gold rings, the chosen one lit and its name
/// beside the row. Without the frame set's crests a ring holds the name's first letter. It takes the place of a
/// row of buttons with the factions' names; each crest keeps the id the button had.
public final class CrestPicker {

    /// The row's class, and a crest's; a chosen crest also wears [#ON].
    public static final String CLASS = "crest-picker";
    public static final String CREST = "crest";
    public static final String ON = "crest-on";
    /// The chosen crest's name beside the row.
    public static final String CHOSEN = "crest-chosen";

    private CrestPicker() {
    }

    /// A value to choose by its crest: its id, its name, and its emblem if there is one.
    public record Crest<T>(T value, String id, String label, Optional<ImageSource> picture) {

        public Crest {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(picture, "picture");
        }
    }

    /// The row of `crests`, `current` lit and named beside it; a crest pressed hands its value to `choose`.
    ///
    /// @param classes more classes for the row, besides [#CLASS]
    public static <T> Widget of(List<Crest<T>> crests, T current, Consumer<T> choose, String... classes) {
        return of(crests, current, choose, true, classes);
    }

    /// The row of `crests`, `current` lit and, when `named`, named beside it; a crest pressed hands its value to
    /// `choose`.
    ///
    /// @param classes more classes for the row, besides [#CLASS]
    public static <T> Widget of(List<Crest<T>> crests, T current, Consumer<T> choose, boolean named,
                                String... classes) {
        Objects.requireNonNull(choose, "choose");
        var row = new ArrayList<Widget>();
        var chosen = "";
        for (var crest : crests) {
            boolean on = crest.value().equals(current);
            if (on) {
                chosen = crest.label();
            }
            row.add(new Pressable(crest.label(), () -> choose.accept(crest.value()), false,
                    List.of(new Column(List.of(emblem(crest)), Attributes.NONE.classes("crest-ring"))),
                    Attributes.NONE.id(crest.id()).classes(on ? new String[]{CREST, ON} : new String[]{CREST})
                            .tooltip(crest.label())));
        }
        if (named) {
            row.add(new Text(chosen, Attributes.NONE.classes(CHOSEN)));
        }
        var all = Stream.concat(Stream.of(CLASS), Stream.of(classes)).toArray(String[]::new);
        return new Row(row, Attributes.NONE.classes(all));
    }

    /// The crest's emblem, or its name's first letter.
    private static Widget emblem(Crest<?> crest) {
        return crest.picture().<Widget>map(picture -> new ImageView(picture, crest.label()).fit(Fit.CONTAIN)
                        .withAttributes(Attributes.NONE.classes("crest-emblem")))
                .orElseGet(() -> new Text(crest.label().isEmpty() ? "?"
                        : crest.label().substring(0, 1).toUpperCase(Locale.ROOT), Attributes.NONE.classes("crest-letter")));
    }
}
