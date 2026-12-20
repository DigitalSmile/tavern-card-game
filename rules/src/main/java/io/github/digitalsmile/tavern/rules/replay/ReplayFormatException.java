package io.github.digitalsmile.tavern.rules.replay;

/// A replay text could not be parsed.
public final class ReplayFormatException extends IllegalArgumentException {

    private final int line;

    public ReplayFormatException(int line, String message) {
        super("line " + line + ": " + message);
        this.line = line;
    }

    /// 1-based line number of the problem.
    public int line() {
        return line;
    }
}
