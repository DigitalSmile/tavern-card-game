package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.host.view.Fact.Happened;
import io.github.digitalsmile.tavern.rules.event.Event;

import java.util.List;
import java.util.Objects;

/// What one viewer may know of one step of a match (game-flow section 8): the opening, or one
/// applied Intent. A View never holds the other Seat's hand, the order of any deck, or a hidden
/// card's numbers; instance ids are aliases that say nothing about deck lists (ADR 0093).
///
/// @param viewer    who it is made for
/// @param sequence  0 for the opening, `n` for the step of the `n`th applied Intent
/// @param facts     what happened, in order
/// @param snapshot  the table after it (ADR 0094)
public record View(Viewer viewer, int sequence, List<Fact> facts, Snapshot snapshot) {

    /// A card id or deck position the viewer may not know.
    public static final int HIDDEN = -1;

    public View {
        Objects.requireNonNull(viewer, "viewer");
        if (sequence < 0) {
            throw new IllegalArgumentException("sequence " + sequence);
        }
        facts = List.copyOf(facts);
        Objects.requireNonNull(snapshot, "snapshot");
    }

    /// The events of [#facts()], without the identities.
    public List<Event> events() {
        return facts.stream().<Event>mapMulti((fact, out) -> {
            if (fact instanceof Happened(Event event)) {
                out.accept(event);
            }
        }).toList();
    }
}
