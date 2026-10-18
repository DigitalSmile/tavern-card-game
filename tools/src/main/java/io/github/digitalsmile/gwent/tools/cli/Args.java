package io.github.digitalsmile.gwent.tools.cli;

import io.github.digitalsmile.gwent.cards.data.DataFile;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// Minimal GNU-style option parser: `--name value`, `--name=value` and bare `--flag`.
///
/// Every option must be declared up front, so typos fail fast instead of being ignored.
public final class Args {

    private final Map<String, String> values;

    private Args(Map<String, String> values) {
        this.values = values;
    }

    /// @param args     command-line tokens after the sub-command
    /// @param options  options that take a value
    /// @param flags    options without a value
    public static Args parse(List<String> args, Set<String> options, Set<String> flags) {
        var values = new LinkedHashMap<String, String>();
        for (var i = 0; i < args.size(); i++) {
            var token = args.get(i);
            if (!token.startsWith("--")) {
                throw new UsageException("unexpected argument '" + token + "'");
            }
            var name = token.substring(2);
            String value = null;
            var eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            if (flags.contains(name)) {
                if (value != null) {
                    throw new UsageException("flag --" + name + " takes no value");
                }
                values.put(name, "true");
            } else if (options.contains(name)) {
                if (value == null) {
                    if (i + 1 >= args.size()) {
                        throw new UsageException("option --" + name + " needs a value");
                    }
                    value = args.get(++i);
                }
                values.put(name, value);
            } else {
                throw new UsageException("unknown option --" + name);
            }
        }
        return new Args(values);
    }

    public Optional<String> find(String name) {
        return Optional.ofNullable(values.get(name));
    }

    public String string(String name, String fallback) {
        return values.getOrDefault(name, fallback);
    }

    public boolean flag(String name) {
        return values.containsKey(name);
    }

    public int integer(String name, int fallback) {
        return find(name).map(v -> parseInt(name, v)).orElse(fallback);
    }

    public Duration millis(String name, Duration fallback) {
        return find(name).map(v -> Duration.ofMillis(parseInt(name, v))).orElse(fallback);
    }

    public Optional<Path> path(String name) {
        return find(name).map(Path::of);
    }

    /// The gwent.one dump: `--data`, else what `-Dgwent.data` or `$GWENT_DATA` name ([DataFile#named()]).
    public Optional<Path> dataFile() {
        return path("data").or(DataFile::named);
    }

    /// Comma-separated list; blank entries are dropped.
    public List<String> list(String name, List<String> fallback) {
        return find(name)
                .map(v -> Arrays.stream(v.split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList())
                .orElse(fallback);
    }

    /// Comma-separated list where every entry must belong to `allowed`.
    public List<String> choices(String name, List<String> fallback, Set<String> allowed) {
        var chosen = list(name, fallback);
        var unknown = new HashSet<>(chosen);
        unknown.removeAll(allowed);
        if (!unknown.isEmpty()) {
            throw new UsageException("--" + name + " accepts " + allowed + ", got " + unknown);
        }
        return chosen;
    }

    private static int parseInt(String name, String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException _) {
            throw new UsageException("--" + name + " needs an integer, got '" + value + "'");
        }
    }
}
