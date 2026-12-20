package io.github.digitalsmile.tavern.net.lobby.save;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.codec.Adapter;
import io.github.digitalsmile.tavern.json.codec.Naming;
import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.replay.ReplayFormat;

import java.time.Duration;
import java.util.UUID;

/// A [SavedGame] as its host's file holds it (ADR 0232), schema 1: `{"schema": 1, "game": {…}}`, the game written
/// by a [WireCodec] in its records' members' order, enums and kinds in words, an empty `Optional` left out; an
/// identity's id as text, a time in milliseconds, a replay in `ReplayFormat`'s text. A Collection's cards and every
/// map are written in key order. Thread-safe.
public final class SavedGameCodec {

    /// The schema this host writes, and the only one it reads.
    public static final int SCHEMA = 1;

    private final WireCodec codec = WireCodec.builder().naming(Naming.WORDS).typeMember("kind").omitEmpty()
            .adapt(UUID.class, Adapter.ofString(UUID::toString, UUID::fromString))
            .adapt(Duration.class, Adapter.ofLong(Duration::toMillis, Duration::ofMillis))
            .adapt(Replay.class, Adapter.ofString(ReplayFormat::write, ReplayFormat::parse))
            .build();

    /// The file's object.
    private record GameFile(int schema, SavedGame game) {
    }

    public SavedGameCodec() {
        codec.check(GameFile.class);
    }

    public JsonValue write(SavedGame game) {
        return codec.write(GameFile.class, new GameFile(SCHEMA, game));
    }

    /// @throws JsonException for another schema, or a file that is not a saved game
    public SavedGame read(JsonValue json) {
        int schema = json.asObject().integer("schema");
        if (schema != SCHEMA) {
            throw new JsonException("a saved game of schema " + schema + "; this host reads " + SCHEMA);
        }
        return codec.read(GameFile.class, json).game();
    }
}
