package io.github.digitalsmile.tavern.app.control;

import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.option.Option;
import dev.goldberry.widgets.controls.segmented.Segmented;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/// One of a few values chosen on one joined bar (ADR 0189): the toolkit's [Segmented] control, its segments
/// the values, the chosen one under the bar's travelling plate. It takes the place of a row of buttons, one
/// pressed: the Mode, a Tier, who plays, a payout. Each segment keeps the id the button had, so a page's
/// tests press it as they pressed the button.
public final class ChoiceBar {

    /// The class every bar wears; `controls.css` draws it.
    public static final String CLASS = "choice-bar";

    private ChoiceBar() {
    }

    /// A value on the bar: its segment's id and words, and whether it may be chosen now.
    public record Choice<T>(T value, String id, String label, boolean enabled) {

        public Choice {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, "label");
        }

        /// A value that may always be chosen.
        public Choice(T value, String id, String label) {
            this(value, id, label, true);
        }
    }

    /// Every one of `values` as a choice: its segment's id by `id`, its words by `label`.
    public static <T> List<Choice<T>> choices(List<T> values, Function<T, String> id, Function<T, String> label) {
        return values.stream().map(value -> new Choice<>(value, id.apply(value), label.apply(value))).toList();
    }

    /// The bar `id` of `choices`, `current` chosen; a segment pressed hands its value to `choose`.
    ///
    /// @param classes more classes for the bar, besides [#CLASS]
    public static <T> Segmented of(String id, List<Choice<T>> choices, T current, Consumer<T> choose,
                                   String... classes) {
        Objects.requireNonNull(choose, "choose");
        var options = new ArrayList<Option>();
        String selected = null;
        for (var choice : choices) {
            options.add(new Option(choice.id(), choice.label()).disabled(!choice.enabled())
                    .withAttributes(Attributes.NONE.id(choice.id())));
            if (choice.value().equals(current)) {
                selected = choice.id();
            }
        }
        Consumer<String> pressed = value -> choices.stream().filter(choice -> choice.id().equals(value)).findFirst()
                .filter(Choice::enabled).ifPresent(choice -> choose.accept(choice.value()));
        var all = Stream.concat(Stream.of(CLASS), Stream.of(classes)).toArray(String[]::new);
        return new Segmented(selected, List.copyOf(options), null, pressed, false,
                Attributes.NONE.id(id).classes(all));
    }
}
