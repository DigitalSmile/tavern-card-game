package io.github.digitalsmile.tavern.tools.common;

import io.github.digitalsmile.tavern.cards.data.DataFile;
import io.github.digitalsmile.tavern.json.Words;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.Set;
import java.util.stream.Collectors;

/// Minimal GNU-style option parser: `--name value`, `--name=value` and bare `--flag`.
///
/// Every option must be declared up front, so typos fail fast instead of being ignored.
public final class Args {

    /// The grabber's output root, which the other tools read from: `./dump`.
    public static final Path DUMP = Path.of("dump");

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

    /// The card database dump: `--data`, else what `-Dtavern.data` or `$TAVERN_DATA` name ([DataFile#named()]).
    public Optional<Path> dataFile() {
        return path("data").or(DataFile::named);
    }

    /// The card database dump as [#dataFile()] finds it, else `./data.json` ([DataFile#DEFAULT]), as the
    /// game looks for it ([DataFile#locate()]).
    public Path dataFileOrDefault() {
        return dataFile().orElse(DataFile.DEFAULT);
    }

    /// The card database dump as [#dataFile()] finds it.
    ///
    /// @throws UsageException when neither `--data` nor the settings name one
    public Path requireDataFile() {
        return dataFile().orElseThrow(
                () -> new UsageException("--data <data.json> is required (or set -Dtavern.data or TAVERN_DATA)"));
    }

    /// The grabber's output root: `--dump`, else [#DUMP].
    public Path dump() {
        return path("dump").orElse(DUMP);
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

    /// The one constant of `type` the option names by its word ([Words]): `--pool scripted`; `fallback`
    /// when the option is absent.
    ///
    /// @throws UsageException for another word, more than one, or none
    public <E extends Enum<E>> E choice(String name, Class<E> type, E fallback) {
        if (find(name).isEmpty()) {
            return fallback;
        }
        var chosen = list(name, List.of());
        var constant = chosen.size() == 1 ? Words.find(type, chosen.getFirst()) : Optional.<E>empty();
        return constant.orElseThrow(() -> new UsageException("--" + name + " takes one of "
                + Arrays.stream(type.getEnumConstants()).map(Words::of).collect(Collectors.joining(", "))
                + ", got '" + values.get(name) + "'"));
    }

    /// Comma-separated card ids in the order given, without repeats; empty when the option is absent.
    ///
    /// @throws UsageException for an entry that is not a number
    public SequencedSet<Integer> cardIds(String name) {
        var ids = new LinkedHashSet<Integer>();
        for (var id : list(name, List.of())) {
            try {
                ids.add(Integer.parseInt(id));
            } catch (NumberFormatException _) {
                throw new UsageException("--" + name + " takes numeric card ids, got '" + id + "'");
            }
        }
        return Collections.unmodifiableSequencedSet(ids);
    }

    private static int parseInt(String name, String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException _) {
            throw new UsageException("--" + name + " needs an integer, got '" + value + "'");
        }
    }
}
