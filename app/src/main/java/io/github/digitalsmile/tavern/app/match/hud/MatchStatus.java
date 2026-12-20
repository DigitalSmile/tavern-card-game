package io.github.digitalsmile.tavern.app.match.hud;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Everything the HUD's widgets show, as plain data (ADR 0043): rebuilt after every action, every
/// hover and every click. The board's numbers are the overlay's (ADR 0046).
///
/// @param round     current round
/// @param prompt    what the human is to do, or what is happening
/// @param commands  what the keys and the coin submit (ADR 0125): Done, Pass, End turn, the leader
///                  ability, and Skip of a question answered on the table
/// @param log       the latest log lines, oldest first
/// @param message   why the last click did nothing, if it did
/// @param result    the result screen, once the match is over
public record MatchStatus(int round, String prompt, List<Command> commands, List<String> log,
                          Optional<String> message, Optional<MatchResult> result) {

    public MatchStatus {
        Objects.requireNonNull(prompt, "prompt");
        commands = List.copyOf(commands);
        log = List.copyOf(log);
    }

    /// This status with `notes` under its result, when it has one.
    public MatchStatus withNotes(List<String> notes) {
        return new MatchStatus(round, prompt, commands, log, message,
                result.map(found -> found.withNotes(notes)));
    }
}
