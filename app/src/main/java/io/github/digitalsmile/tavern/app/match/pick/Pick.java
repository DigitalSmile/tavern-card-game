package io.github.digitalsmile.tavern.app.match.pick;

import io.github.digitalsmile.tavern.app.match.hud.Command;

import java.util.List;
import java.util.Objects;

/// What the card picker shows (ADR 0057): cards to press, over the dimmed board.
///
/// @param kind     the mulligan or a choice
/// @param title    what it is about: `Mulligan`, `Vilgefortz: choose a target`
/// @param prompt   what to do
/// @param cards    the cards, in order
/// @param commands the buttons under them: Done, Skip, Yes and No
public record Pick(Kind kind, String title, String prompt, List<PickCard> cards, List<Command> commands) {

    /// Why the picker is up.
    public enum Kind {
        /// The round's mulligan: the hand, each card swapped by a press.
        MULLIGAN,
        /// A choice whose options are not on the table: cards in a deck or graveyard, Create offers,
        /// yes/no (no cards then, ADR 0125).
        CHOICE
    }

    public Pick {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(prompt, "prompt");
        cards = List.copyOf(cards);
        commands = List.copyOf(commands);
    }
}
