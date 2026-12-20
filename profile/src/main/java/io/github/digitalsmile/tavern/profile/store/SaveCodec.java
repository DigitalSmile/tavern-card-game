package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.save.SavedGame;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.ReplayFormat;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/// The profile file's `save` (ADR 0102): an unfinished Random game.
///
/// ```json
/// "save": {"opponent": "zyvik", "deck": "nr-commandos", "tier": "T2", "faction": "northern-realms",
///          "mode": "modern", "saved": "2026-10-08T09:30:00Z", "replay": "<replay format 2>"}
/// ```
///
/// `tier` and `faction` are the filters, left out when not set; `mode` is left out for Classic (ADR 0182); the replay is [ReplayFormat]'s text, whose
/// errors are `IllegalArgumentException`s too.
final class SaveCodec {

    private SaveCodec() {
    }

    static JsonValue write(SavedGame save) {
        var root = JsonObject.builder().put("opponent", save.opponent()).put("deck", save.deck());
        save.filters().tier().ifPresent(tier -> root.put("tier", tier.name()));
        save.filters().faction().ifPresent(faction -> root.put("faction", Words.of(faction)));
        if (save.mode() != Mode.CLASSIC) {
            root.put("mode", save.mode().word());
        }
        return root.put("saved", save.saved().toString()).put("replay", ReplayFormat.write(save.replay())).build();
    }

    static SavedGame read(JsonObject root) {
        try {
            var filters = new RandomFilters(
                    root.find("tier").map(value -> StrengthTier.parse(value.asText())),
                    root.find("faction").map(value -> Words.parse(Faction.class, value.asText())));
            var mode = root.find("mode").map(value -> Mode.parse(value.asText())).orElse(Mode.CLASSIC);
            return new SavedGame(root.string("opponent"), root.string("deck"), filters, mode,
                    ReplayFormat.parse(root.string("replay")), Instant.parse(root.string("saved")));
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new JsonException("not a saved game: " + e.getMessage(), e);
        }
    }
}
