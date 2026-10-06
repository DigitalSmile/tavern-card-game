package io.github.digitalsmile.gwent.app.match.hud;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Everything the HUD shows, as plain data (ADR 0043): rebuilt after every action, every hover and
/// every click.
///
/// @param round     current round
/// @param prompt    what the human is to do, or what is happening
/// @param you       the human's numbers
/// @param opponent  the opponent's numbers
/// @param commands  the buttons: Done, Pass, End turn, the leader ability
/// @param question  the choice question, when one is pending
/// @param options   the choice panel's buttons: every option, so options off the table can be picked
/// @param hovered   the hovered card's lines: name, power, statuses, ability
/// @param log       the latest log lines, oldest first
/// @param message   why the last click did nothing, if it did
/// @param result    the match result, once it is over
public record MatchStatus(int round, String prompt, SideStatus you, SideStatus opponent, List<Command> commands,
                          Optional<String> question, List<Command> options, List<String> hovered, List<String> log,
                          Optional<String> message, Optional<String> result) {

    public MatchStatus {
        Objects.requireNonNull(prompt, "prompt");
        commands = List.copyOf(commands);
        options = List.copyOf(options);
        hovered = List.copyOf(hovered);
        log = List.copyOf(log);
    }
}
