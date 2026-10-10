package io.github.digitalsmile.gwent.profile.record;

import io.github.digitalsmile.gwent.roster.dossier.Dossier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// The player's data outside any Run (game-flow glossary and 7.6, ADR 0100): the ladders and Ratings,
/// every Character's Dossier, the settings and the finished Runs (ADR 0173). Replays join it with their
/// milestone; the free-play decks stay beside it in the profile.
///
/// @param ladders  Score ladders and Ratings
/// @param dossiers each Character's Dossier, by Character id
/// @param settings the settings by name, as the game writes them; empty until they were first kept here
/// @param recent   the Characters of the last Random games, the latest first (game-flow 7.4: the roll
///                 leaves out the last two)
/// @param runs     the Tournament Runs the player ended, the first first
public record Record(Ladders ladders, Map<String, Dossier> dossiers, Optional<Map<String, String>> settings,
                     List<String> recent, List<FinishedRun> runs) {

    /// A new player's.
    public static final Record EMPTY = new Record(Ladders.EMPTY, Map.of(), Optional.empty(), List.of(), List.of());
    /// How many recent opponents the Record keeps.
    public static final int RECENT = 2;

    public Record {
        Objects.requireNonNull(ladders, "ladders");
        dossiers = Map.copyOf(dossiers);
        settings = settings.map(Map::copyOf);
        recent = List.copyOf(recent.subList(0, Math.min(RECENT, recent.size())));
        runs = List.copyOf(runs);
    }

    /// A Record without recent opponents or finished Runs.
    public Record(Ladders ladders, Map<String, Dossier> dossiers, Optional<Map<String, String>> settings) {
        this(ladders, dossiers, settings, List.of(), List.of());
    }

    /// The Record with the Character `id` the latest Random game's opponent.
    public Record withRecent(String id) {
        var next = new ArrayList<String>();
        next.add(id);
        recent.stream().filter(other -> !other.equals(id)).forEach(next::add);
        return new Record(ladders, dossiers, settings, next, runs);
    }

    /// What the Character `id` has recorded about the player; empty when it has met them never.
    public Dossier dossier(String id) {
        return dossiers.getOrDefault(id, Dossier.EMPTY);
    }

    public Record withLadders(Ladders value) {
        return new Record(value, dossiers, settings, recent, runs);
    }

    public Record withDossier(String id, Dossier dossier) {
        var next = new HashMap<>(dossiers);
        next.put(id, dossier);
        return new Record(ladders, next, settings, recent, runs);
    }

    /// The Record with the Character `id`'s Dossier forgotten (game-flow 2.4: the reset).
    public Record withoutDossier(String id) {
        var next = new HashMap<>(dossiers);
        next.remove(id);
        return new Record(ladders, next, settings, recent, runs);
    }

    /// The Record with every Dossier forgotten.
    public Record withoutDossiers() {
        return new Record(ladders, Map.of(), settings, recent, runs);
    }

    public Record withSettings(Map<String, String> value) {
        return new Record(ladders, dossiers, Optional.of(value), recent, runs);
    }

    /// The Record with `run` ended last.
    public Record withRun(FinishedRun run) {
        var next = new ArrayList<>(runs);
        next.add(Objects.requireNonNull(run, "run"));
        return new Record(ladders, dossiers, settings, recent, next);
    }

    /// Whether the player has won a Cup of the preset `preset` in a finished Run (game-flow 6.6: the grand
    /// master comes to a player who won Masters).
    public boolean wonCup(String preset) {
        return runs.stream().anyMatch(run -> run.won(preset));
    }
}
