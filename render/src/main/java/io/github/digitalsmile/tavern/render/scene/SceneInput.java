package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/// What the player is doing to the board: the hovered card and the selected one, the marked ones, the
/// dragged one and the point of the surface it floats over, the gap opened for it, and the piles a
/// click acts on and the one under the pointer (ADR 0163).
///
/// Each setter that may leave things as they were says whether it changed anything: [BoardScene]
/// moves its revision only then.
final class SceneInput {

    private OptionalInt dragged = OptionalInt.empty();
    private Vec3 dragPoint = Vec3.ZERO;
    private Optional<Gap> gap = Optional.empty();
    private OptionalInt hovered = OptionalInt.empty();
    private OptionalInt selected = OptionalInt.empty();
    private Set<Integer> marked = Set.of();
    private Set<Pile> markedPiles = Set.of();
    private Optional<Pile> hoveredPile = Optional.empty();

    /// Drags the card with `key` over `point`.
    void drag(int key, Vec3 point) {
        dragged = OptionalInt.of(key);
        dragPoint = Objects.requireNonNull(point, "point");
    }

    /// Lets go of the dragged card; returns whether there was one.
    boolean drop() {
        if (dragged.isPresent()) {
            dragged = OptionalInt.empty();
            return true;
        }
        return false;
    }

    OptionalInt dragged() {
        return dragged;
    }

    /// The point of the surface the dragged card floats over.
    Vec3 dragPoint() {
        return dragPoint;
    }

    boolean gap(Optional<Gap> value) {
        if (!value.equals(gap)) {
            gap = Objects.requireNonNull(value, "value");
            return true;
        }
        return false;
    }

    Optional<Gap> gap() {
        return gap;
    }

    Set<Pile> markedPiles() {
        return markedPiles;
    }

    boolean markedPiles(Set<Pile> value) {
        var copy = Set.copyOf(value);
        if (!copy.equals(markedPiles)) {
            markedPiles = copy;
            return true;
        }
        return false;
    }

    Optional<Pile> hoveredPile() {
        return hoveredPile;
    }

    boolean hoverPile(Optional<Pile> value) {
        if (value.equals(hoveredPile)) {
            return false;
        }
        hoveredPile = Objects.requireNonNull(value, "value");
        return true;
    }

    OptionalInt hovered() {
        return hovered;
    }

    OptionalInt selected() {
        return selected;
    }

    boolean hover(OptionalInt key) {
        if (key.equals(hovered)) {
            return false;
        }
        hovered = key;
        return true;
    }

    /// Selects `key`, or clears the selection when it is already selected.
    void toggleSelected(int key) {
        selected = selected.equals(OptionalInt.of(key)) ? OptionalInt.empty() : OptionalInt.of(key);
    }

    boolean clearSelection() {
        if (selected.isPresent()) {
            selected = OptionalInt.empty();
            return true;
        }
        return false;
    }

    Set<Integer> marked() {
        return marked;
    }

    boolean marked(Set<Integer> keys) {
        var value = Set.copyOf(keys);
        if (!value.equals(marked)) {
            marked = value;
            return true;
        }
        return false;
    }

    /// Lets go of the hovered, selected and dragged cards whose keys are not in `keys`. The marks
    /// stay: keys not in the scene are ignored when drawn.
    void retain(Set<Integer> keys) {
        hovered = keep(hovered, keys);
        selected = keep(selected, keys);
        dragged = keep(dragged, keys);
    }

    private static OptionalInt keep(OptionalInt key, Set<Integer> keys) {
        return key.isPresent() && keys.contains(key.getAsInt()) ? key : OptionalInt.empty();
    }
}
