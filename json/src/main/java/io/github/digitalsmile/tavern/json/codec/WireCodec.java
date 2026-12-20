package io.github.digitalsmile.tavern.json.codec;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonBoolean;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.codec.Shape.Adapted;
import io.github.digitalsmile.tavern.json.codec.Shape.Constant;
import io.github.digitalsmile.tavern.json.codec.Shape.ListOf;
import io.github.digitalsmile.tavern.json.codec.Shape.MapOf;
import io.github.digitalsmile.tavern.json.codec.Shape.Mapped;
import io.github.digitalsmile.tavern.json.codec.Shape.Maybe;
import io.github.digitalsmile.tavern.json.codec.Shape.Ref;
import io.github.digitalsmile.tavern.json.codec.Shape.Scalar;
import io.github.digitalsmile.tavern.json.codec.Shape.SetOf;
import io.github.digitalsmile.tavern.json.codec.Shape.Struct;
import io.github.digitalsmile.tavern.json.codec.Shape.Union;
import io.github.digitalsmile.tavern.json.codec.Shapes.Via;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/// Records as JSON, read from their own shape (ADR 0197, ADR 0229): a record is an object of its components, a
/// member of a sealed interface also names its record in the type member ([#TYPE] unless the codec names
/// another), an enum is its constant's name, a `List` or a `Set` an array, a `Map` an array of `[key, value]`
/// pairs, an `Optional` its value or `null`. Anything else needs an [Adapter] (a card definition travels as its
/// id and is looked up again on the other side), or is written as another type ([Builder#via]). The wire's
/// codec names constants and records as declared; a file's may name them in [Naming#WORDS] and leave an empty
/// `Optional` out ([Builder#omitEmpty]).
///
/// Each type's [Shape] is made once and kept; writing and reading switch over it. Writing is canonical: sets and
/// maps are written in their keys' order, so the same value is the same text in every process. Reading is strict:
/// a missing or unknown member, a number out of range, a record name of another type or a value its record or
/// adapter refuses is a [WireException], never a half-read value. Only the types reachable from the type asked
/// for can be made, so a peer cannot name a class of its choosing.
///
/// [#check(Type)] makes a type's shape, and so its whole graph's, up front: a new event a codec cannot carry
/// fails a test rather than a match. Thread-safe.
public final class WireCodec {

    /// The member that names the record of a sealed interface's member, unless the codec names another.
    public static final String TYPE = "@type";

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final Comparator<Object> NATURAL = (a, b) -> ((Comparable) a).compareTo(b);

    private final Shapes shapes;
    private final String typeMember;
    private final boolean omitEmpty;

    private WireCodec(Builder builder) {
        shapes = new Shapes(builder.adapters, builder.vias, builder.naming);
        typeMember = builder.typeMember;
        omitEmpty = builder.omitEmpty;
    }

    public static Builder builder() {
        return new Builder();
    }

    /// `value` as JSON of `type`.
    ///
    /// @throws WireException if a value in it cannot be carried (a `null`, a type without a shape)
    public <T> JsonValue write(Class<T> type, T value) {
        return write(shapes.of(type), value);
    }

    /// The value of `type` that `json` holds.
    ///
    /// @throws WireException if `json` is not one
    public <T> T read(Class<T> type, JsonValue json) {
        Objects.requireNonNull(json, "json");
        return type.cast(read(shapes.of(type), json));
    }

    /// Checks that every type reachable from `type` can be carried.
    ///
    /// @throws WireException naming the first one that cannot
    public void check(Type type) {
        shapes.of(type);
    }

    // ---------------------------------------------------------------- writing

    private JsonValue write(Shape shape, Object value) {
        if (value == null) {
            throw new WireException("null where " + name(shape) + " was due");
        }
        return switch (shape) {
            case Scalar scalar -> switch (scalar) {
                case INT, LONG -> JsonValue.of(((Number) value).longValue());
                case BOOLEAN -> JsonValue.of((Boolean) value);
                case STRING -> JsonValue.of((String) value);
            };
            case Constant constant -> JsonValue.of(constant.names().get(((Enum<?>) value).ordinal()));
            case Maybe maybe -> ((Optional<?>) value).<JsonValue>map(present -> write(maybe.value(), present))
                    .orElse(JsonNull.INSTANCE);
            case ListOf list -> array(list.element(), (List<?>) value);
            case SetOf set -> array(set.element(), sorted((Set<?>) value));
            case MapOf map -> {
                var entries = (Map<?, ?>) value;
                var pairs = new ArrayList<JsonValue>();
                for (var key : sorted(entries.keySet())) {
                    pairs.add(new JsonArray(List.of(write(map.key(), key), write(map.value(), entries.get(key)))));
                }
                yield new JsonArray(pairs);
            }
            case Struct struct -> object(struct, value, Optional.empty());
            case Union union -> {
                var name = union.names().get(value.getClass());
                if (name == null) {
                    throw new WireException(value.getClass().getName() + " is not a member of " + union.type().getName());
                }
                yield object(Shape.struct(union.byName().get(name)), value, Optional.of(name));
            }
            case Adapted adapted -> adapted.adapter().write(value);
            case Mapped mapped -> write(mapped.file(), mapped.to().apply(value));
            case Ref ref -> write(ref.target(), value);
        };
    }

    private JsonArray array(Shape element, Collection<?> items) {
        var values = new ArrayList<JsonValue>(items.size());
        for (var item : items) {
            values.add(write(element, item));
        }
        return new JsonArray(values);
    }

    private JsonObject object(Struct struct, Object value, Optional<String> named) {
        var object = JsonObject.builder();
        named.ifPresent(name -> object.put(typeMember, name));
        for (var member : struct.members()) {
            Object part;
            try {
                part = member.accessor().invoke(value);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new WireException("cannot read " + member.name() + " of " + struct.type().getName(), e);
            }
            if (!(omitEmpty && member.shape() instanceof Maybe && part instanceof Optional<?> optional
                    && optional.isEmpty())) {
                object.put(member.name(), write(member.shape(), part));
            }
        }
        return object.build();
    }

    /// The elements in their natural order when they have one, else as they come.
    private static List<?> sorted(Set<?> values) {
        var list = new ArrayList<Object>(values);
        if (list.stream().allMatch(item -> item instanceof Comparable<?>)) {
            list.sort(NATURAL);
        }
        return list;
    }

    // ---------------------------------------------------------------- reading

    private Object read(Shape shape, JsonValue json) {
        return switch (shape) {
            case Scalar scalar -> switch (scalar) {
                case INT -> Shape.toInt(number(json, shape));
                case LONG -> Shape.toLong(number(json, shape));
                case BOOLEAN -> {
                    if (json instanceof JsonBoolean(var value)) {
                        yield value;
                    }
                    throw mismatch(shape, json);
                }
                case STRING -> {
                    if (json instanceof JsonString(var value)) {
                        yield value;
                    }
                    throw mismatch(shape, json);
                }
            };
            case Constant constant -> {
                if (!(json instanceof JsonString(var name))) {
                    throw mismatch(shape, json);
                }
                var found = constant.byName().get(name);
                if (found == null) {
                    throw new WireException("no " + constant.type().getSimpleName() + " " + name);
                }
                yield found;
            }
            case Maybe maybe -> json instanceof JsonNull ? Optional.empty() : Optional.of(read(maybe.value(), json));
            case ListOf list -> {
                var values = new ArrayList<>();
                for (var item : array(json, shape).values()) {
                    values.add(read(list.element(), item));
                }
                yield List.copyOf(values);
            }
            case SetOf set -> {
                var values = new LinkedHashSet<>();
                for (var item : array(json, shape).values()) {
                    if (!values.add(read(set.element(), item))) {
                        throw new WireException("a set of " + set.type().getTypeName() + " holds " + item + " twice");
                    }
                }
                yield Set.copyOf(values);
            }
            case MapOf map -> {
                var entries = new LinkedHashMap<>();
                for (var item : array(json, shape).values()) {
                    var pair = array(item, shape);
                    if (pair.size() != 2) {
                        throw new WireException("a pair of " + pair.size() + " in " + map.type().getTypeName());
                    }
                    if (entries.put(read(map.key(), pair.get(0)), read(map.value(), pair.get(1))) != null) {
                        throw new WireException("the key " + pair.get(0) + " twice in " + map.type().getTypeName());
                    }
                }
                yield Map.copyOf(entries);
            }
            case Struct struct -> record(struct, object(json, shape), false);
            case Union union -> {
                var object = object(json, shape);
                if (!(object.find(typeMember).orElse(JsonNull.INSTANCE) instanceof JsonString(var name))) {
                    throw new WireException("no " + typeMember + " for " + union.type().getSimpleName());
                }
                var kind = union.byName().get(name);
                if (kind == null) {
                    throw new WireException("no " + union.type().getSimpleName() + " " + name);
                }
                yield record(Shape.struct(kind), object, true);
            }
            case Adapted adapted -> refusing(adapted.type(), () -> adapted.adapter().read(json));
            case Mapped mapped -> {
                var file = read(mapped.file(), json);
                yield refusing(mapped.type(), () -> mapped.from().apply(file));
            }
            case Ref ref -> read(ref.target(), json);
        };
    }

    private Object record(Struct struct, JsonObject object, boolean named) {
        var members = struct.members();
        var args = new Object[members.size()];
        int found = named ? 1 : 0;
        for (int i = 0; i < args.length; i++) {
            var member = members.get(i);
            var json = object.find(member.name());
            if (json.isPresent()) {
                args[i] = read(member.shape(), json.get());
                found++;
            } else if (omitEmpty && member.shape() instanceof Maybe) {
                args[i] = Optional.empty();
            } else {
                throw new WireException(struct.type().getSimpleName() + " without " + member.name());
            }
        }
        if (found != object.members().size()) {
            throw new WireException(struct.type().getSimpleName() + " with members " + object.members().keySet());
        }
        try {
            return struct.constructor().newInstance(args);
        } catch (InvocationTargetException e) {
            throw new WireException("a refused " + struct.type().getSimpleName() + ": " + e.getCause().getMessage(),
                    e.getCause());
        } catch (InstantiationException | IllegalAccessException e) {
            throw new WireException("cannot make " + struct.type().getName(), e);
        }
    }

    /// What `read` makes of a value already read, a refusal a [WireException].
    private static Object refusing(Class<?> type, Supplier<Object> read) {
        try {
            return read.get();
        } catch (IllegalArgumentException | IllegalStateException | JsonException e) {
            throw new WireException("a refused " + type.getSimpleName() + ": " + e.getMessage(), e);
        }
    }

    private static JsonNumber number(JsonValue json, Shape shape) {
        if (json instanceof JsonNumber number) {
            return number;
        }
        throw mismatch(shape, json);
    }

    private static JsonArray array(JsonValue json, Shape shape) {
        if (json instanceof JsonArray array) {
            return array;
        }
        throw mismatch(shape, json);
    }

    private static JsonObject object(JsonValue json, Shape shape) {
        if (json instanceof JsonObject object) {
            return object;
        }
        throw mismatch(shape, json);
    }

    private static WireException mismatch(Shape shape, JsonValue json) {
        var text = json.toString();
        return new WireException("not " + name(shape) + ": " + (text.length() > 80 ? text.substring(0, 80) + "…" : text));
    }

    /// What `shape` carries, for a message.
    private static String name(Shape shape) {
        return switch (shape) {
            case Scalar scalar -> "a " + scalar.name().toLowerCase(Locale.ROOT);
            case Constant constant -> "a " + constant.type().getSimpleName();
            case Maybe maybe -> name(maybe.value()) + " or null";
            case ListOf list -> "a " + list.type().getTypeName();
            case SetOf set -> "a " + set.type().getTypeName();
            case MapOf map -> "a " + map.type().getTypeName();
            case Struct struct -> "a " + struct.type().getSimpleName();
            case Union union -> "a " + union.type().getSimpleName();
            case Adapted adapted -> "a " + adapted.type().getSimpleName();
            case Mapped mapped -> "a " + mapped.type().getSimpleName();
            case Ref ref -> name(ref.target());
        };
    }

    /// The adapters and the naming.
    public static final class Builder {

        private final Map<Class<?>, Adapter<?>> adapters = new HashMap<>();
        private final Map<Class<?>, Via> vias = new HashMap<>();
        private Naming naming = Naming.DECLARED;
        private String typeMember = TYPE;
        private boolean omitEmpty;

        private Builder() {
        }

        /// Writes and reads `type`, and every value of it, with `adapter`.
        public <T> Builder adapt(Class<T> type, Adapter<T> adapter) {
            once(type);
            adapters.put(type, Objects.requireNonNull(adapter, "adapter"));
            return this;
        }

        /// Writes `type` as `file`, which `to` makes of a value and `from` takes back; `from` may refuse one.
        /// A file's shape apart from the game's types: the Run file's members in the file's order, under the
        /// file's names.
        @SuppressWarnings("unchecked")
        public <T, F> Builder via(Class<T> type, Class<F> file, Function<? super T, ? extends F> to,
                                  Function<? super F, ? extends T> from) {
            once(type);
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(from, "from");
            vias.put(type, new Via(Objects.requireNonNull(file, "file"),
                    value -> to.apply((T) value), value -> from.apply((F) value)));
            return this;
        }

        /// Names the constants and records as `value` does; [Naming#DECLARED] unless set.
        public Builder naming(Naming value) {
            naming = Objects.requireNonNull(value, "naming");
            return this;
        }

        /// Names a sealed interface's record in the member `name`; [#TYPE] unless set.
        public Builder typeMember(String name) {
            typeMember = Objects.requireNonNull(name, "name");
            return this;
        }

        /// Leaves an empty `Optional` member out of its object, and reads a member left out as empty.
        public Builder omitEmpty() {
            omitEmpty = true;
            return this;
        }

        private void once(Class<?> type) {
            Objects.requireNonNull(type, "type");
            if (adapters.containsKey(type) || vias.containsKey(type)) {
                throw new IllegalArgumentException(type.getName() + " is adapted already");
            }
        }

        public WireCodec build() {
            return new WireCodec(this);
        }
    }
}
