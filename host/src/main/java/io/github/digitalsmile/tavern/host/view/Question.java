package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;

import java.util.List;
import java.util.Objects;

/// The choice a player has to answer, as a viewer may see it (ADR 0094). The chooser sees every
/// option, in aliases for targets; the others see only the targets they can see, and no Create
/// offers.
///
/// @param player    who chooses
/// @param kind      what the options are: aliases, rows, card ids, yes/no
/// @param options   the options; `PendingChoice.DECLINE` for Skip
/// @param source    the alias of the card that asks, −1 for none
/// @param remaining picks left in this question, this one included
/// @param placement whether it asks for the row of a unit played from outside the hand
public record Question(int player, ChoiceKind kind, List<Integer> options, int source, int remaining,
                       boolean placement) {

    public Question {
        Objects.requireNonNull(kind, "kind");
        options = List.copyOf(options);
    }
}
