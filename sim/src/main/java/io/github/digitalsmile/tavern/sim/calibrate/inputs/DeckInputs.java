package io.github.digitalsmile.tavern.sim.calibrate.inputs;

import io.github.digitalsmile.tavern.ai.agent.SearchAgent;
import io.github.digitalsmile.tavern.cards.data.DataFile;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.store.RosterFiles;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.sim.calibrate.BudgetSpec;
import io.github.digitalsmile.tavern.sim.calibrate.RoundRobin;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// What a deck round-robin's outcome depends on (ADR 0175), so a `decks.json` is played once and reused
/// while they stay the same: the dump's bytes, the deck pool's files, the game's code and the neutral
/// Profile's Budget. Each is a SHA-256 in hex, the Budget its [BudgetSpec].
///
/// @param cards  the dump the cards are read from
/// @param decks  `deck/pool.json` and every deck file it names, as JSON
/// @param code   the class files of the rules, cards, AI, roster, JSON and calibration code
/// @param budget the neutral Profile's Budget
public record DeckInputs(String cards, String decks, String code, String budget) {

    /// The member of a `decks.json` that holds them.
    public static final String MEMBER = "inputs";

    private static final String POOL = "deck/pool.json";

    public DeckInputs {
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(budget, "budget");
    }

    /// The inputs of this process: the dump [DataFile] locates, the roster [RosterFiles] reads, the code
    /// it runs and [NeutralProfile#BUDGET].
    public static DeckInputs current() {
        return new DeckInputs(Digests.file(DataFile.locate()), deckFiles(),
                Digests.code(List.of(Engine.class, ScriptRegistry.class, SearchAgent.class, DeckPool.class,
                        JsonReader.class, RoundRobin.class)),
                BudgetSpec.format(NeutralProfile.BUDGET));
    }

    /// The digest of the deck pool's files, read as JSON so their layout does not count.
    static String deckFiles() {
        var index = RosterFiles.read(POOL);
        var parts = new ArrayList<Digests.Part>();
        parts.add(part(POOL, index));
        for (var id : index.asObject().array("decks").map(JsonValue::asText)) {
            var name = "deck/" + id + ".json";
            parts.add(part(name, RosterFiles.read(name)));
        }
        return Digests.parts(parts);
    }

    private static Digests.Part part(String name, JsonValue json) {
        return new Digests.Part(name, JsonWriter.compact(json).getBytes(StandardCharsets.UTF_8));
    }

    /// The inputs as JSON.
    public JsonObject toJson() {
        return JsonObject.builder().put("cards", cards).put("decks", decks).put("code", code).put("budget", budget)
                .build();
    }

    /// The inputs a `decks.json` was played on; empty for one written before they were kept.
    public static Optional<DeckInputs> of(JsonValue decksJson) {
        return decksJson.asObject().find(MEMBER).map(JsonValue::asObject).map(inputs -> new DeckInputs(
                inputs.get("cards").asText(), inputs.get("decks").asText(), inputs.get("code").asText(),
                inputs.get("budget").asText()));
    }

    /// What differs between these inputs and `other`'s, by name (`cards`, `decks`, `code`, `budget`);
    /// empty when they are the same.
    public List<String> differences(DeckInputs other) {
        var differ = new ArrayList<String>();
        if (!cards.equals(other.cards)) {
            differ.add("cards");
        }
        if (!decks.equals(other.decks)) {
            differ.add("decks");
        }
        if (!code.equals(other.code)) {
            differ.add("code");
        }
        if (!budget.equals(other.budget)) {
            differ.add("budget");
        }
        return differ;
    }

    /// Why the decks of `decksJson` cannot stand for a round-robin on `current`: what differs, or that
    /// they were played before the inputs were kept; empty when they can.
    public static Optional<String> stale(JsonValue decksJson, DeckInputs current) {
        var kept = of(decksJson);
        if (kept.isEmpty()) {
            return Optional.of("it does not say what it was played on");
        }
        var differ = kept.get().differences(current);
        return differ.isEmpty() ? Optional.empty()
                : Optional.of("it was played on other " + String.join(", ", differ));
    }
}
