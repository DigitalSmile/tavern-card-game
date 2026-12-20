package io.github.digitalsmile.tavern.app.settings;

import java.util.Locale;

/// How the game's window takes the screen (ADR 0081, ADR 0097): fullscreen over a maximized window,
/// or the maximized window alone. F11 switches between them.
public enum DisplayMode {
    FULLSCREEN,
    WINDOW;

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// `fullscreen` or `window`.
    public static DisplayMode parse(String text) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "fullscreen" -> FULLSCREEN;
            case "window", "windowed" -> WINDOW;
            default -> throw new IllegalArgumentException("no display mode " + text + "; fullscreen or window");
        };
    }
}
