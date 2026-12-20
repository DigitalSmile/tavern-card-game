package io.github.digitalsmile.tavern.dedicated;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// What `tavern-host` is started with (ADR 0201), from `--name=value` arguments:
///
/// | Argument | Default | What |
/// |---|---|---|
/// | `--port` | 7530 | the control channel's port; the games' lobbies take free ports |
/// | `--bind` | `0.0.0.0` | the address to listen on |
/// | `--shared` | the bound address | the host the games' codes name: a LAN address or a router's |
/// | `--key` | made at random and printed | the control key the host's client must give |
/// | `--tls` | none | a PKCS#12 key store: TLS 1.3 with its key |
/// | `--password` | none | the key store's password |
/// | `--data` | `tavern.data`, `TAVERN_DATA`, `./data.json` | the card dump |
/// | `--max-games` | 8 | the most games open at once |
/// | `--saves` | none | the directory paused games are kept in, and loaded from (ADR 0232) |
///
/// @param port     the control channel's port, 0 for any free one
/// @param bind     the address to listen on
/// @param shared   the host the codes name
/// @param key      the control key, made at random when absent
/// @param tls      the key store, for TLS
/// @param password its password
/// @param data     the card dump
/// @param maxGames the most games open at once
/// @param saves    where paused games are kept; none when the host keeps none
public record HostOptions(int port, String bind, Optional<String> shared, Optional<String> key, Optional<Path> tls,
                          Optional<String> password, Optional<Path> data, int maxGames, Optional<Path> saves) {

    /// The control channel's port unless given.
    public static final int PORT = 7530;
    /// The most games open at once unless given.
    public static final int MAX_GAMES = 8;
    /// The arguments, for `--help`.
    public static final String USAGE = """
            usage: tavern-host [--port=7530] [--bind=0.0.0.0] [--shared=HOST] [--key=KEY]
                              [--tls=KEYSTORE.p12 --password=PASSWORD] [--data=data.json] [--max-games=8]
                              [--saves=DIRECTORY]""";

    private static final Set<String> NAMES = Set.of("port", "bind", "shared", "key", "tls", "password", "data",
            "max-games", "saves");

    public HostOptions {
        if (port < 0 || port > 65_535) {
            throw new IllegalArgumentException("no port " + port);
        }
        Objects.requireNonNull(bind, "bind");
        Objects.requireNonNull(shared, "shared");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(tls, "tls");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(saves, "saves");
        if (tls.isPresent() != password.isPresent()) {
            throw new IllegalArgumentException("--tls and --password go together");
        }
        if (maxGames < 1) {
            throw new IllegalArgumentException("--max-games of " + maxGames);
        }
    }

    /// The options `args` give.
    ///
    /// @throws IllegalArgumentException for an unknown argument or a value that is not one
    public static HostOptions parse(List<String> args) {
        var given = new HashMap<String, String>();
        for (var arg : args) {
            int equals = arg.indexOf('=');
            if (!arg.startsWith("--") || equals < 0) {
                throw new IllegalArgumentException("not an argument: " + arg);
            }
            var name = arg.substring(2, equals);
            var value = arg.substring(equals + 1);
            if (!NAMES.contains(name)) {
                throw new IllegalArgumentException("no argument --" + name);
            }
            if (value.isBlank()) {
                throw new IllegalArgumentException("--" + name + " without a value");
            }
            given.put(name, value);
        }
        return new HostOptions(number(given, "port", PORT), given.getOrDefault("bind", "0.0.0.0"),
                text(given, "shared"), text(given, "key"), text(given, "tls").map(Path::of), text(given, "password"),
                text(given, "data").map(Path::of), number(given, "max-games", MAX_GAMES),
                text(given, "saves").map(Path::of));
    }

    private static Optional<String> text(Map<String, String> given, String name) {
        return Optional.ofNullable(given.get(name));
    }

    private static int number(Map<String, String> given, String name, int fallback) {
        var value = given.get(name);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + name + "=" + value + " is not a number", e);
        }
    }
}
