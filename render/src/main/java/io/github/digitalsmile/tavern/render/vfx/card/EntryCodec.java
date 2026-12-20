package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.particle.Bursts;
import io.github.digitalsmile.tavern.render.particle.Emitter;
import io.github.digitalsmile.tavern.render.particle.Range;
import io.github.digitalsmile.tavern.render.vfx.Anchor;
import io.github.digitalsmile.tavern.render.vfx.DecalKind;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.ImpulseKind;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.RibbonKind;
import io.github.digitalsmile.tavern.render.vfx.SurfaceKind;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/// Reads a card's effect entry from its JSON file (ADR 0070):
///
/// ```json
/// {
///   "card": 122101,
///   "name": "Bloody Baron",
///   "moments": {
///     "deploy": {"coverage": "class"},
///     "order": {
///       "coverage": "own", "class": "ORDER", "flavor": "BLOOD", "capture": "",
///       "drop": ["light"],
///       "layers": [
///         {"type": "burst", "emitter": "droplets", "colour": [0.55, 0.03, 0.07], "count": 20, "lift": 0.03, "at": 0.1},
///         {"type": "track", "kind": "glow", "colour": [2.0, 0.2, 0.2], "strength": 1, "at": 0, "duration": 0.4}
///       ]
///     }
///   }
/// }
/// ```
///
/// Layers (`at` in seconds at speed ×1; `anchor` `target` or `source`, target by default):
///
/// - `burst`: `emitter` (`sparks`, `motes`, `ring`, `shards`, `droplets` with `colour` and `count`;
///   `motes` also `life` [min, max]; `embers`, `ash` with `count`; `deploy-dust`, `light-dust`),
///   `lift`, `at`, `anchor`;
/// - `track`: `kind` (`flash`, `glow`, `dissolve`, `materialize`, `sweep`, `jolt`), `colour`,
///   `strength`, `at`, `duration`, `anchor`;
/// - `shake`: `amplitude`, `at`, `duration`;
/// - `light`: `colour`, `radius`, `lift`, `at`, `duration`, `anchor`;
/// - `ribbon`: `kind` (`projectile`, `trail`), `colour`, `width`, `arc`, `at`, `duration`;
/// - `decal`: `kind` (`scorch`, `dust-ring`), `size`, `at`, `life`;
/// - `ripple`: `strength`, `radius`, `at`, `duration`;
/// - `impulse`: `kind` (`vignette`, `chromatic`), `strength`, `at`, `duration`.
///
/// A member it does not know is an error, so a misspelt one is never silently ignored.
public final class EntryCodec {

    private static final Set<String> ENTRY = Set.of("card", "name", "moments");
    private static final Set<String> MOMENT = Set.of("coverage", "class", "flavor", "capture", "drop", "layers");

    private EntryCodec() {
    }

    /// The entry `root` holds.
    ///
    /// @throws JsonException when it is not a valid entry
    public static CardEntry read(JsonObject root) {
        known(root, ENTRY, "entry");
        int card = root.integer("card");
        try {
            var moments = new EnumMap<CardMoment, MomentEntry>(CardMoment.class);
            root.object("moments").members().forEach((key, value) -> moments.put(CardMoment.parse(key), moment(value.asObject())));
            return new CardEntry(card, root.string("name", ""), moments);
        } catch (IllegalArgumentException e) {
            throw new JsonException("card " + card + ": " + e.getMessage());
        }
    }

    private static MomentEntry moment(JsonObject json) {
        known(json, MOMENT, "moment");
        var drop = EnumSet.noneOf(LayerKind.class);
        json.find("drop").ifPresent(list -> list.asArray().values().forEach(kind -> drop.add(LayerKind.parse(kind.asText()))));
        var layers = new ArrayList<Layer>();
        json.find("layers").ifPresent(list -> list.asArray().values().forEach(layer -> layers.add(layer(layer.asObject()))));
        return new MomentEntry(Coverage.parse(json.string("coverage")),
                json.find("class").map(value -> EffectClass.valueOf(upper(value.asText()))),
                json.find("flavor").map(value -> Flavor.valueOf(upper(value.asText()))),
                drop, layers,
                json.find("capture").map(JsonValue::asText).filter(text -> !text.isBlank()));
    }

    /// One layer.
    static Layer layer(JsonObject json) {
        var type = LayerKind.parse(json.string("type"));
        return switch (type) {
            case BURST -> {
                known(json, Set.of("type", "emitter", "colour", "count", "life", "lift", "at", "anchor"), "burst");
                yield new Layer.Burst(emitter(json), number(json, "lift", 0), number(json, "at", 0), anchor(json));
            }
            case TRACK -> {
                known(json, Set.of("type", "kind", "colour", "strength", "at", "duration", "anchor"), "track");
                yield new Layer.Track(SurfaceKind.valueOf(upper(json.string("kind"))), colour(json),
                        number(json, "strength", 1), number(json, "at", 0), required(json, "duration"), anchor(json));
            }
            case SHAKE -> {
                known(json, Set.of("type", "amplitude", "at", "duration"), "shake");
                yield new Layer.Shake(required(json, "amplitude"), number(json, "at", 0), required(json, "duration"));
            }
            case LIGHT -> {
                known(json, Set.of("type", "colour", "radius", "lift", "at", "duration", "anchor"), "light");
                yield new Layer.Light(colour(json), required(json, "radius"), number(json, "lift", 0.3f),
                        number(json, "at", 0), required(json, "duration"), anchor(json));
            }
            case RIBBON -> {
                known(json, Set.of("type", "kind", "colour", "width", "arc", "at", "duration"), "ribbon");
                yield new Layer.Ribbon(RibbonKind.valueOf(upper(json.string("kind"))), colour(json),
                        required(json, "width"), number(json, "arc", 0), number(json, "at", 0), required(json, "duration"));
            }
            case DECAL -> {
                known(json, Set.of("type", "kind", "size", "at", "life"), "decal");
                yield new Layer.Decal(DecalKind.valueOf(upper(json.string("kind"))), required(json, "size"),
                        number(json, "at", 0), required(json, "life"));
            }
            case RIPPLE -> {
                known(json, Set.of("type", "strength", "radius", "at", "duration"), "ripple");
                yield new Layer.Ripple(required(json, "strength"), required(json, "radius"), number(json, "at", 0),
                        required(json, "duration"));
            }
            case IMPULSE -> {
                known(json, Set.of("type", "kind", "strength", "at", "duration"), "impulse");
                yield new Layer.Impulse(ImpulseKind.valueOf(upper(json.string("kind"))), required(json, "strength"),
                        number(json, "at", 0), required(json, "duration"));
            }
        };
    }

    /// A burst's emitter, from the catalogue of [Bursts].
    private static Emitter emitter(JsonObject json) {
        var name = json.string("emitter");
        return switch (name) {
            case "sparks" -> Bursts.sparks(colour(json), count(json));
            case "motes" -> Bursts.motes(colour(json), count(json), life(json));
            case "ring" -> Bursts.ring(colour(json), count(json));
            case "shards" -> Bursts.shards(colour(json), count(json));
            case "droplets" -> Bursts.droplets(colour(json), count(json));
            case "embers" -> Bursts.embers(count(json));
            case "ash" -> Bursts.ash(count(json));
            case "deploy-dust" -> Bursts.deployDust(false);
            case "light-dust" -> Bursts.lightDust();
            default -> throw new JsonException("no emitter '" + name + "'");
        };
    }

    private static Range life(JsonObject json) {
        var life = json.array("life");
        if (life.size() != 2) {
            throw new JsonException("life is [min, max]");
        }
        return Range.of((float) number(life.get(0)), (float) number(life.get(1)));
    }

    private static int count(JsonObject json) {
        return json.integer("count");
    }

    private static Vec3 colour(JsonObject json) {
        var rgb = json.array("colour");
        if (rgb.size() != 3) {
            throw new JsonException("a colour is [r, g, b]");
        }
        return Vec3.of(number(rgb.get(0)), number(rgb.get(1)), number(rgb.get(2)));
    }

    private static Anchor anchor(JsonObject json) {
        return json.find("anchor").map(value -> Anchor.valueOf(upper(value.asText()))).orElse(Anchor.TARGET);
    }

    private static float required(JsonObject json, String key) {
        return (float) number(json.get(key));
    }

    private static float number(JsonObject json, String key, float fallback) {
        return json.find(key).map(value -> (float) number(value)).orElse(fallback);
    }

    private static double number(JsonValue value) {
        if (value instanceof JsonNumber number) {
            return number.doubleValue();
        }
        throw new JsonException("not a number: " + value);
    }

    private static void known(JsonObject json, Set<String> keys, String what) {
        for (var key : json.members().keySet()) {
            if (!keys.contains(key)) {
                throw new JsonException("a " + what + " has no member '" + key + "'");
            }
        }
    }

    /// `dust-ring` → `DUST_RING`.
    private static String upper(String text) {
        return text.strip().toUpperCase(Locale.ROOT).replace('-', '_');
    }
}
