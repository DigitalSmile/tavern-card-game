package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/// A drafted effect entry (ADR 0140): each moment of a card `class`, or `own` with its motif, at the
/// card's scale in its faction's palette. [#json()] is the entry's file, in the house layout (one
/// layer a line), which `EntryCodec` reads.
///
/// @param moments each moment's motif, empty for `class`
public record EntryDraft(int card, String name, Map<CardMoment, Optional<Motif>> moments, Scale scale,
                         Palette palette) {

    public EntryDraft {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(scale, "scale");
        Objects.requireNonNull(palette, "palette");
        var sorted = new EnumMap<CardMoment, Optional<Motif>>(CardMoment.class);
        sorted.putAll(moments);
        moments = Collections.unmodifiableMap(sorted);
    }

    /// The file's name: `<card>.json`.
    public String file() {
        return card + ".json";
    }

    /// The moments that are `own`, with their motifs.
    public Map<CardMoment, Motif> own() {
        var out = new EnumMap<CardMoment, Motif>(CardMoment.class);
        moments.forEach((moment, motif) -> motif.ifPresent(found -> out.put(moment, found)));
        return out;
    }

    /// The entry's file.
    public String json() {
        var parts = new ArrayList<String>();
        moments.forEach((moment, motif) -> parts.add(motif.map(found -> own(moment, found))
                .orElse("    \"" + moment.key() + "\": {\"coverage\": \"class\"}")));
        return "{\n  \"card\": " + card + ",\n  \"name\": \"" + escape(name) + "\",\n  \"moments\": {\n"
                + String.join(",\n", parts) + "\n  }\n}\n";
    }

    private String own(CardMoment moment, Motif motif) {
        var out = new StringBuilder("    \"" + moment.key() + "\": {\n      \"coverage\": \"own\",\n");
        motif.flavor().filter(flavor -> flavor != palette.flavor())
                .ifPresent(flavor -> out.append("      \"flavor\": \"").append(flavor.name()).append("\",\n"));
        if (motif.unlit()) {
            out.append("      \"drop\": [\"light\"],\n");
        }
        out.append("      \"layers\": [\n");
        out.append(motif.layers(scale, palette).stream().map(layer -> "        " + layer.json())
                .collect(Collectors.joining(",\n")));
        return out.append("\n      ]\n    }").toString();
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
