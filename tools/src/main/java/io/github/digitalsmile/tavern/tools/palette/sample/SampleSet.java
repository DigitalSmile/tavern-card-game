package io.github.digitalsmile.tavern.tools.palette.sample;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;

/// A samples file (ADR 0042): which regions of which reference pictures measure which colour
/// tokens. A token may be sampled in several pictures; its pixels are pooled.
///
/// ```json
/// {"schema": 1, "samples": [
///   {"token": "gold-300", "image": "match-1080.png", "regions": [[1712, 486, 6, 14]], "note": "leading score"}
/// ]}
/// ```
public record SampleSet(List<SampleSpec> samples) {

    public static final int SCHEMA = 1;

    public SampleSet {
        samples = List.copyOf(samples);
    }

    /// The samples by token, in file order.
    public SequencedMap<String, List<SampleSpec>> byToken() {
        var byToken = new LinkedHashMap<String, List<SampleSpec>>();
        samples.forEach(s -> byToken.computeIfAbsent(s.token(), _ -> new ArrayList<>()).add(s));
        return byToken;
    }

    public static SampleSet read(Path file) throws IOException {
        return parse(JsonReader.read(file).asObject());
    }

    static SampleSet parse(JsonObject root) {
        int schema = root.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("samples schema " + schema + ", expected " + SCHEMA);
        }
        var samples = new ArrayList<SampleSpec>();
        for (var value : root.array("samples").values()) {
            var sample = value.asObject();
            var regions = sample.array("regions").map(SampleSet::rect);
            samples.add(new SampleSpec(sample.string("token"), sample.string("image"), regions,
                    sample.string("note", "")));
        }
        return new SampleSet(samples);
    }

    /// `[x, y, width, height]`.
    public static Rect rect(JsonValue value) {
        var numbers = value.asArray();
        if (numbers.size() != 4) {
            throw new IllegalArgumentException("a region is [x, y, width, height], got " + numbers.size() + " numbers");
        }
        return new Rect(numbers.get(0).asInt(), numbers.get(1).asInt(), numbers.get(2).asInt(), numbers.get(3).asInt());
    }

    /// `x,y,w,h` from the command line.
    public static Rect rect(String text) {
        var parts = text.split(",");
        var numbers = new ArrayList<JsonValue>();
        for (var part : parts) {
            numbers.add(JsonValue.of(Long.parseLong(part.strip())));
        }
        return rect(new JsonArray(numbers));
    }
}
