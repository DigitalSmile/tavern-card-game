package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.Objects;

/// One parsed line of console input.
public sealed interface Command {

    /// Submit a game action.
    record Submit(Action action) implements Command {

        public Submit {
            Objects.requireNonNull(action, "action");
        }
    }

    /// Print the command list.
    record Help() implements Command {
    }

    /// Print the board again.
    record Show() implements Command {
    }

    /// Leave the match.
    record Quit() implements Command {
    }

    /// Unparseable input; `message` explains why.
    record Invalid(String message) implements Command {
    }
}
