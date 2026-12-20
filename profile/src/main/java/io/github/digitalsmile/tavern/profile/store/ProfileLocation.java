package io.github.digitalsmile.tavern.profile.store;

import java.nio.file.Path;
import java.util.Locale;
import java.util.function.UnaryOperator;

/// Where the profile file is (ADR 0075): `-Dtavern.profile=<file>`, else `TAVERN_PROFILE`, else the
/// platform's place for an application's data:
///
/// - Linux: `$XDG_DATA_HOME/tavern/profile.json`, by default `~/.local/share/tavern/profile.json`;
/// - macOS: `~/Library/Application Support/Tavern/profile.json`;
/// - Windows: `%APPDATA%\Tavern\profile.json`.
public final class ProfileLocation {

    public static final String PROPERTY = "tavern.profile";
    public static final String ENVIRONMENT = "TAVERN_PROFILE";
    static final String FILE = "profile.json";

    private ProfileLocation() {
    }

    /// The file for this process.
    public static Path locate() {
        return locate(System::getProperty, System::getenv);
    }

    /// The file for `properties` (system properties: `os.name`, `user.home` and [#PROPERTY]) and
    /// `environment`; an absent value is `null`.
    static Path locate(UnaryOperator<String> properties, UnaryOperator<String> environment) {
        var explicit = present(properties.apply(PROPERTY));
        if (explicit != null) {
            return Path.of(explicit);
        }
        var variable = present(environment.apply(ENVIRONMENT));
        if (variable != null) {
            return Path.of(variable);
        }
        var home = Path.of(properties.apply("user.home"));
        var os = properties.apply("os.name").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            var appData = present(environment.apply("APPDATA"));
            return (appData != null ? Path.of(appData) : home.resolve("AppData").resolve("Roaming"))
                    .resolve("Tavern").resolve(FILE);
        }
        if (os.contains("mac")) {
            return home.resolve("Library").resolve("Application Support").resolve("Tavern").resolve(FILE);
        }
        var data = present(environment.apply("XDG_DATA_HOME"));
        return (data != null ? Path.of(data) : home.resolve(".local").resolve("share")).resolve("tavern").resolve(FILE);
    }

    private static String present(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
