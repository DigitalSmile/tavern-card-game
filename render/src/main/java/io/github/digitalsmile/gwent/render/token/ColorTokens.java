package io.github.digitalsmile.gwent.render.token;

import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/// The colour tokens (design system 1.1, ADR 0042) as the game reads them: `colors.json` in this
/// package's resources, in table order. `gwent-tools palette` corrects them from reference pictures.
public record ColorTokens(List<ColorToken> tokens) {

    public static final int SCHEMA = 1;
    /// Resource name of the bundled tokens.
    public static final String RESOURCE = "colors.json";

    public ColorTokens {
        tokens = List.copyOf(tokens);
        var names = new HashSet<String>();
        for (var token : tokens) {
            if (!names.add(token.name())) {
                throw new IllegalArgumentException("colour token " + token.name() + " is listed twice");
            }
        }
    }

    public Optional<ColorToken> find(String name) {
        return tokens.stream().filter(t -> t.name().equals(name)).findFirst();
    }

    /// These tokens with `token` in place of the one of the same name.
    public ColorTokens with(ColorToken token) {
        if (find(token.name()).isEmpty()) {
            throw new IllegalArgumentException("no colour token " + token.name());
        }
        return new ColorTokens(tokens.stream().map(t -> t.name().equals(token.name()) ? token : t).toList());
    }

    /// The tokens the game ships with.
    public static ColorTokens bundled() {
        try (InputStream in = ColorTokens.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("no bundled " + RESOURCE);
            }
            return parse(JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).asObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static ColorTokens read(Path file) throws IOException {
        return parse(JsonReader.read(file).asObject());
    }

    public void write(Path file) throws IOException {
        JsonWriter.writeFile(file, json());
    }

    static ColorTokens parse(JsonObject root) {
        int schema = root.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("colour token schema " + schema + ", expected " + SCHEMA);
        }
        var tokens = new ArrayList<ColorToken>();
        root.object("tokens").members().forEach((name, value) -> {
            var token = value.asObject();
            tokens.add(new ColorToken(name, token.string("group"), token.string("value"),
                    ColorSource.of(token.string("source")), token.string("use", ""),
                    token.find("sample").map(JsonValue::asText)));
        });
        return new ColorTokens(tokens);
    }

    public JsonObject json() {
        var byName = JsonObject.builder();
        for (var token : tokens) {
            var json = JsonObject.builder()
                    .put("group", token.group())
                    .put("value", token.value())
                    .put("source", token.source().code())
                    .put("use", token.use());
            token.sample().ifPresent(sample -> json.put("sample", sample));
            byName.put(token.name(), json.build());
        }
        return JsonObject.builder().put("schema", SCHEMA).put("tokens", byName.build()).build();
    }
}
