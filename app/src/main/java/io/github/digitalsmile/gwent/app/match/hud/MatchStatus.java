package io.github.digitalsmile.gwent.app.match.hud;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Everything the HUD's widgets show, as plain data (ADR 0043): rebuilt after every action, every
/// hover and every click. The board's numbers are the overlay's (ADR 0046).
///
/// @param round     current round
/// @param prompt    what the human is to do, or what is happening
/// @param commands  the buttons: Done, Pass, End turn, the leader ability
/// @param question  the choice question, when one is pending
/// @param options   the choice panel's buttons: every option, so options off the table can be picked
/// @param hovered   the hovered card's lines: name, power, statuses, ability
/// @param log       the latest log lines, oldest first
/// @param message   why the last click did nothing, if it did
/// @param result    the result screen, once the match is over
public record MatchStatus(int round, String prompt, List<Command> commands,
                          Optional<String> question, List<Command> options, List<String> hovered, List<String> log,
                          Optional<String> message, Optional<MatchResult> result) {

    public MatchStatus {
        Objects.requireNonNull(prompt, "prompt");
        commands = List.copyOf(commands);
        options = List.copyOf(options);
        hovered = List.copyOf(hovered);
        log = List.copyOf(log);
    }

    /// This status with `notes` under its result, when it has one.
    public MatchStatus withNotes(List<String> notes) {
        return new MatchStatus(round, prompt, commands, question, options, hovered, log, message,
                result.map(found -> found.withNotes(notes)));
    }
}
