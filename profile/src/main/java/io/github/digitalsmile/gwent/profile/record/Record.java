package io.github.digitalsmile.gwent.profile.record;

import io.github.digitalsmile.gwent.roster.dossier.Dossier;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// The player's data outside any Run (game-flow glossary and 7.6, ADR 0100): the ladders and Ratings,
/// every Character's Dossier, and the settings. Finished Runs and replays join it with their
/// milestones; the free-play decks stay beside it in the profile.
///
/// @param ladders  Score ladders and Ratings
/// @param dossiers each Character's Dossier, by Character id
/// @param settings the settings by name, as the game writes them; empty until they were first kept here
public record Record(Ladders ladders, Map<String, Dossier> dossiers, Optional<Map<String, String>> settings) {

    /// A new player's.
    public static final Record EMPTY = new Record(Ladders.EMPTY, Map.of(), Optional.empty());

    public Record {
        Objects.requireNonNull(ladders, "ladders");
        dossiers = Map.copyOf(dossiers);
        settings = settings.map(Map::copyOf);
    }

    /// What the Character `id` has recorded about the player; empty when it has met them never.
    public Dossier dossier(String id) {
        return dossiers.getOrDefault(id, Dossier.EMPTY);
    }

    public Record withLadders(Ladders value) {
        return new Record(value, dossiers, settings);
    }

    public Record withDossier(String id, Dossier dossier) {
        var next = new HashMap<>(dossiers);
        next.put(id, dossier);
        return new Record(ladders, next, settings);
    }

    /// The Record with the Character `id`'s Dossier forgotten (game-flow 2.4: the reset).
    public Record withoutDossier(String id) {
        var next = new HashMap<>(dossiers);
        next.remove(id);
        return new Record(ladders, next, settings);
    }

    /// The Record with every Dossier forgotten.
    public Record withoutDossiers() {
        return new Record(ladders, Map.of(), settings);
    }

    public Record withSettings(Map<String, String> value) {
        return new Record(ladders, dossiers, Optional.of(value));
    }
}
