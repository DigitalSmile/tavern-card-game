package io.github.digitalsmile.tavern.app.match.browse;

import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;

import java.util.List;
import java.util.Objects;

/// What the graveyard browser shows (ADR 0058): whose graveyard, its filters with their counts, the
/// filter on, and the cards that pass it, newest first. A card's action is empty: a press inspects
/// it.
///
/// @param title   `Your graveyard (12)`
/// @param filters every filter's button text, in [CardFilter] order
public record Browse(TableSide seat, String title, List<String> filters, CardFilter filter, List<PickCard> cards) {

    public Browse {
        Objects.requireNonNull(seat, "seat");
        Objects.requireNonNull(title, "title");
        filters = List.copyOf(filters);
        Objects.requireNonNull(filter, "filter");
        cards = List.copyOf(cards);
    }
}
