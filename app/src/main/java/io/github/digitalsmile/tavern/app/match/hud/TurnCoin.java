package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The coin as the match's turn button (ADR 0125), in place of a command panel: a click on it
/// submits Done, End turn or Skip, whichever is offered (Enter does the same), and a press held on
/// it passes, as Space held does (ADR 0091). Its caption says both.
public final class TurnCoin {

    private TurnCoin() {
    }

    /// What a click on the coin submits now: the first of `commands` that ends the mulligan, ends the
    /// turn or skips a question.
    public static Optional<Command> click(List<Command> commands) {
        return commands.stream().filter(command -> clicks(command.action())).findFirst();
    }

    /// Whether a click on the coin submits `action`: Done, End turn, or Skip.
    public static boolean clicks(Action action) {
        return switch (action) {
            case EndMulligan _, EndTurn _ -> true;
            case Choose(var selection) -> selection.equals(List.of(PendingChoice.DECLINE));
            default -> false;
        };
    }

    /// The pass a press held on the coin submits, when one is offered.
    public static Optional<Command> hold(List<Command> commands) {
        return commands.stream().filter(command -> command.action() instanceof Pass).findFirst();
    }

    /// The coin's caption, a line each: what a click does, and that a press held passes; empty when
    /// the coin does nothing now.
    public static List<String> caption(List<Command> commands, Texts texts) {
        var lines = new ArrayList<String>();
        click(commands).ifPresent(command -> lines.add(command.label()));
        hold(commands).ifPresent(_ -> lines.add(texts.get(MatchMsg.COIN_HOLD_TO_PASS)));
        return lines;
    }
}
