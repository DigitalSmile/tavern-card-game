package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.event.Event;

import java.util.Objects;

/// One line of a [View], in the order it happened.
public sealed interface Fact {

    /// Something happened: a rules event with the instance ids replaced by the viewer's aliases and
    /// what the viewer may not know taken out ([View#HIDDEN]).
    record Happened(Event event) implements Fact {

        public Happened {
            Objects.requireNonNull(event, "event");
        }
    }

    /// The viewer learns, or learns again after a transform, which card the instance `alias` is. It
    /// comes before the event that shows the card: a draw into the own hand, a card leaving a deck
    /// for the board, the options of the viewer's own choice.
    record Identified(int alias, int cardId) implements Fact {
    }
}
