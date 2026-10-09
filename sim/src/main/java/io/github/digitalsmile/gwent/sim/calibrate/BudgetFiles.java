package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.json.JsonNumber;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.roster.store.RosterFiles;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/// Writes the Budgets the tuning found into the roster's Character files (ADR 0107), so the measuring
/// round-robin, the game and the exit test play the Characters as they were tuned. A file keeps
/// everything else as it was; its `budget` is replaced, or added at its end. The time cap stays the
/// Tier's.
public final class BudgetFiles {

    /// The roster's Character files, from the repository's root.
    public static final Path ROSTER = Path.of("roster/src/main/resources/io/github/digitalsmile/gwent/roster/character");

    /// The Character files the game reads: those of the roster directory of [RosterFiles] when there is
    /// one (the calibration bundle's), else the repository's [#ROSTER].
    public static Path characters() {
        return RosterFiles.directory().map(directory -> directory.resolve("character")).orElse(ROSTER);
    }

    private BudgetFiles() {
    }

    /// Gives each Character of `budgets` (by id) its Budget in its file `id.json` in `dir`.
    public static void apply(Path dir, Map<String, Budget> budgets) throws IOException {
        for (var entry : budgets.entrySet()) {
            var file = dir.resolve(entry.getKey() + ".json");
            var json = JsonReader.read(file).asObject();
            var updated = JsonObject.builder();
            json.members().forEach((key, value) -> {
                if (!key.equals("budget")) {
                    updated.put(key, value);
                }
            });
            JsonWriter.writeFile(file, updated.put("budget", budget(entry.getValue())).build());
        }
    }

    /// `budget` as a Character file writes it.
    static JsonObject budget(Budget budget) {
        return JsonObject.builder().put("iterations", budget.iterations()).put("noise", number(budget.noise()))
                .put("prior", number(budget.prior())).put("depth", budget.depth()).put("slip", number(budget.slip()))
                .put("blunder", number(budget.blunder())).build();
    }

    private static JsonValue number(double value) {
        return value == Math.rint(value) ? JsonValue.of((long) value) : new JsonNumber(String.format(Locale.ROOT, "%s", value));
    }
}
