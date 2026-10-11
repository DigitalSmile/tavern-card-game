package io.github.digitalsmile.gwent.net.wire;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonBoolean;
import io.github.digitalsmile.gwent.json.JsonNull;
import io.github.digitalsmile.gwent.json.JsonNumber;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonString;
import io.github.digitalsmile.gwent.json.JsonValue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/// The records of the Intent / View boundary as JSON (ADR 0197), read from their own shape: a record
/// is an object of its components, a member of a sealed interface also names its record in
/// [#TYPE], an enum is its constant's name, a `List` or a `Set` an array, a `Map` an array of
/// `[key, value]` pairs, an `Optional` its value or `null`. Anything else needs an [Adapter]: a card
/// definition travels as its id and is looked up again on the other side.
///
/// Writing is canonical: sets and maps are written in their keys' order, so the same value is the
/// same text in every process. Reading is strict: a missing or unknown member, a number out of range,
/// a record name of another type or a value its record refuses is a [WireException], never a
/// half-read value. Only the types reachable from the type asked for can be made, so a peer cannot
/// name a class of its choosing.
///
/// [#check(Type)] walks a type's whole graph up front, so a new event a codec cannot carry fails a
/// test rather than a match. Thread-safe.
public final class WireCodec {

    /// The member that names the record of a sealed interface's member.
    public static final String TYPE = "@type";

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final Comparator<Object> NATURAL = (a, b) -> ((Comparable) a).compareTo(b);

    private final Map<Class<?>, Adapter<?>> adapters;
    private final Map<Class<?>, Shape> shapes = new ConcurrentHashMap<>();
    private final Map<Class<?>, Map<String, Class<?>>> variants = new ConcurrentHashMap<>();

    private WireCodec(Map<Class<?>, Adapter<?>> adapters) {
        this.adapters = Map.copyOf(adapters);
    }

    public static Builder builder() {
        return new Builder();
    }

    /// `value` as JSON of `type`.
    ///
    /// @throws WireException if a value in it cannot be carried (a `null`, a type without a shape)
    public <T> JsonValue write(Class<T> type, T value) {
        return write((Type) type, value);
    }

    /// The value of `type` that `json` holds.
    ///
    /// @throws WireException if `json` is not one
    public <T> T read(Class<T> type, JsonValue json) {
        Objects.requireNonNull(json, "json");
        return type.cast(read((Type) type, json));
    }

    /// Checks that every type reachable from `type` can be carried.
    ///
    /// @throws WireException naming the first one that cannot
    public void check(Type type) {
        check(type, new HashSet<>(), type.getTypeName());
    }

    // ---------------------------------------------------------------- writing

    private JsonValue write(Type type, Object value) {
        if (value == null) {
            throw new WireException("null where " + type.getTypeName() + " was due");
        }
        var raw = raw(type);
        var adapter = adapters.get(raw);
        if (adapter != null) {
            return writeAdapted(adapter, value);
        }
        if (raw == int.class || raw == Integer.class || raw == long.class || raw == Long.class) {
            return JsonValue.of(((Number) value).longValue());
        }
        if (raw == boolean.class || raw == Boolean.class) {
            return JsonValue.of((Boolean) value);
        }
        if (raw == String.class) {
            return JsonValue.of((String) value);
        }
        if (raw.isEnum()) {
            return JsonValue.of(((Enum<?>) value).name());
        }
        if (raw == Optional.class) {
            var optional = (Optional<?>) value;
            return optional.isEmpty() ? JsonNull.INSTANCE : write(argument(type, 0), optional.get());
        }
        if (raw == List.class) {
            var element = argument(type, 0);
            var values = new ArrayList<JsonValue>();
            for (var item : (List<?>) value) {
                values.add(write(element, item));
            }
            return new JsonArray(values);
        }
        if (raw == Set.class) {
            var element = argument(type, 0);
            var values = new ArrayList<JsonValue>();
            for (var item : sorted((Set<?>) value)) {
                values.add(write(element, item));
            }
            return new JsonArray(values);
        }
        if (raw == Map.class) {
            var key = argument(type, 0);
            var entry = argument(type, 1);
            var map = (Map<?, ?>) value;
            var pairs = new ArrayList<JsonValue>();
            for (var k : sorted(map.keySet())) {
                pairs.add(new JsonArray(List.of(write(key, k), write(entry, map.get(k)))));
            }
            return new JsonArray(pairs);
        }
        if (raw.isRecord()) {
            return writeRecord(value, false);
        }
        if (raw.isSealed() && raw.isInterface()) {
            var kind = value.getClass();
            if (!variants(raw).containsValue(kind)) {
                throw new WireException(kind.getName() + " is not a member of " + raw.getName());
            }
            return writeRecord(value, true);
        }
        throw new WireException("no shape for " + type.getTypeName());
    }

    @SuppressWarnings("unchecked")
    private static JsonValue writeAdapted(Adapter<?> adapter, Object value) {
        return ((Adapter<Object>) adapter).write(value);
    }

    private JsonObject writeRecord(Object value, boolean named) {
        var shape = shape(value.getClass());
        var object = JsonObject.builder();
        if (named) {
            object.put(TYPE, value.getClass().getSimpleName());
        }
        for (int i = 0; i < shape.components().size(); i++) {
            var component = shape.components().get(i);
            Object part;
            try {
                part = shape.accessors().get(i).invoke(value);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new WireException("cannot read " + component.getName() + " of " + value.getClass().getName(), e);
            }
            object.put(component.getName(), write(component.getGenericType(), part));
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

    private Object read(Type type, JsonValue json) {
        var raw = raw(type);
        var adapter = adapters.get(raw);
        if (adapter != null) {
            return adapter.read(json);
        }
        if (raw == int.class || raw == Integer.class) {
            return toInt(number(json, type));
        }
        if (raw == long.class || raw == Long.class) {
            return toLong(number(json, type));
        }
        if (raw == boolean.class || raw == Boolean.class) {
            if (json instanceof JsonBoolean(var value)) {
                return value;
            }
            throw mismatch(type, json);
        }
        if (raw == String.class) {
            if (json instanceof JsonString(var value)) {
                return value;
            }
            throw mismatch(type, json);
        }
        if (raw.isEnum()) {
            if (json instanceof JsonString(var name)) {
                for (var constant : raw.getEnumConstants()) {
                    if (((Enum<?>) constant).name().equals(name)) {
                        return constant;
                    }
                }
                throw new WireException("no " + raw.getSimpleName() + " " + name);
            }
            throw mismatch(type, json);
        }
        if (raw == Optional.class) {
            return json instanceof JsonNull ? Optional.empty() : Optional.of(read(argument(type, 0), json));
        }
        if (raw == List.class) {
            var element = argument(type, 0);
            var values = new ArrayList<>();
            for (var item : array(json, type).values()) {
                values.add(read(element, item));
            }
            return List.copyOf(values);
        }
        if (raw == Set.class) {
            var element = argument(type, 0);
            var values = new LinkedHashSet<>();
            for (var item : array(json, type).values()) {
                if (!values.add(read(element, item))) {
                    throw new WireException("a set of " + type.getTypeName() + " holds " + item + " twice");
                }
            }
            return Set.copyOf(values);
        }
        if (raw == Map.class) {
            var key = argument(type, 0);
            var entry = argument(type, 1);
            var map = new LinkedHashMap<>();
            for (var item : array(json, type).values()) {
                var pair = array(item, type);
                if (pair.size() != 2) {
                    throw new WireException("a pair of " + pair.size() + " in " + type.getTypeName());
                }
                if (map.put(read(key, pair.get(0)), read(entry, pair.get(1))) != null) {
                    throw new WireException("the key " + pair.get(0) + " twice in " + type.getTypeName());
                }
            }
            return Map.copyOf(map);
        }
        if (raw.isRecord()) {
            return readRecord(raw, object(json, type), false);
        }
        if (raw.isSealed() && raw.isInterface()) {
            var object = object(json, type);
            if (!(object.find(TYPE).orElse(JsonNull.INSTANCE) instanceof JsonString(var name))) {
                throw new WireException("no " + TYPE + " for " + raw.getSimpleName());
            }
            var kind = variants(raw).get(name);
            if (kind == null) {
                throw new WireException("no " + raw.getSimpleName() + " " + name);
            }
            return readRecord(kind, object, true);
        }
        throw new WireException("no shape for " + type.getTypeName());
    }

    private Object readRecord(Class<?> type, JsonObject object, boolean named) {
        var shape = shape(type);
        var expected = shape.components().size() + (named ? 1 : 0);
        if (object.members().size() != expected) {
            throw new WireException(type.getSimpleName() + " with members " + object.members().keySet());
        }
        var args = new Object[shape.components().size()];
        for (int i = 0; i < args.length; i++) {
            var component = shape.components().get(i);
            var member = object.find(component.getName())
                    .orElseThrow(() -> new WireException(type.getSimpleName() + " without " + component.getName()));
            args[i] = read(component.getGenericType(), member);
        }
        try {
            return shape.constructor().newInstance(args);
        } catch (InvocationTargetException e) {
            throw new WireException("a refused " + type.getSimpleName() + ": " + e.getCause().getMessage(), e.getCause());
        } catch (InstantiationException | IllegalAccessException e) {
            throw new WireException("cannot make " + type.getName(), e);
        }
    }

    private static JsonNumber number(JsonValue json, Type type) {
        if (json instanceof JsonNumber number) {
            return number;
        }
        throw mismatch(type, json);
    }

    private static JsonArray array(JsonValue json, Type type) {
        if (json instanceof JsonArray array) {
            return array;
        }
        throw mismatch(type, json);
    }

    private static JsonObject object(JsonValue json, Type type) {
        if (json instanceof JsonObject object) {
            return object;
        }
        throw mismatch(type, json);
    }

    private static WireException mismatch(Type type, JsonValue json) {
        var text = json.toString();
        return new WireException("not a " + type.getTypeName() + ": " + (text.length() > 80 ? text.substring(0, 80) + "…" : text));
    }

    static int toInt(JsonNumber number) {
        var value = toLong(number);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new WireException("out of an int's range: " + number.text());
        }
        return (int) value;
    }

    private static long toLong(JsonNumber number) {
        try {
            return Long.parseLong(number.text());
        } catch (NumberFormatException e) {
            throw new WireException("not an integer: " + number.text(), e);
        }
    }

    // ---------------------------------------------------------------- shapes

    private void check(Type type, Set<Type> seen, String path) {
        if (!seen.add(type)) {
            return;
        }
        var raw = raw(type);
        if (adapters.containsKey(raw) || raw.isPrimitive() && raw != void.class && raw != char.class
                && raw != float.class && raw != double.class && raw != byte.class && raw != short.class
                || raw == Integer.class || raw == Long.class || raw == Boolean.class || raw == String.class
                || raw.isEnum()) {
            return;
        }
        if (raw == Optional.class || raw == List.class || raw == Set.class) {
            check(argument(type, 0), seen, path);
        } else if (raw == Map.class) {
            check(argument(type, 0), seen, path);
            check(argument(type, 1), seen, path);
        } else if (raw.isRecord()) {
            for (var component : shape(raw).components()) {
                check(component.getGenericType(), seen, path + "." + component.getName());
            }
        } else if (raw.isSealed() && raw.isInterface()) {
            for (var kind : variants(raw).values()) {
                check(kind, seen, path + "<" + kind.getSimpleName() + ">");
            }
        } else {
            throw new WireException("no shape for " + type.getTypeName() + " at " + path);
        }
    }

    private Shape shape(Class<?> type) {
        return shapes.computeIfAbsent(type, Shape::of);
    }

    /// The records of a sealed interface by their simple names, through sealed interfaces under it.
    private Map<String, Class<?>> variants(Class<?> sealed) {
        return variants.computeIfAbsent(sealed, kind -> {
            var found = new HashMap<String, Class<?>>();
            collect(kind, found);
            return Map.copyOf(found);
        });
    }

    private static void collect(Class<?> sealed, Map<String, Class<?>> found) {
        for (var kind : sealed.getPermittedSubclasses()) {
            if (kind.isRecord()) {
                var previous = found.put(kind.getSimpleName(), kind);
                if (previous != null) {
                    throw new WireException(sealed.getName() + " has two records named " + kind.getSimpleName());
                }
            } else if (kind.isSealed() && kind.isInterface()) {
                collect(kind, found);
            } else {
                throw new WireException(kind.getName() + " under " + sealed.getName() + " is not a record");
            }
        }
    }

    private static Class<?> raw(Type type) {
        return switch (type) {
            case Class<?> kind -> kind;
            case ParameterizedType parameterized -> (Class<?>) parameterized.getRawType();
            default -> throw new WireException("no shape for " + type.getTypeName());
        };
    }

    private static Type argument(Type type, int index) {
        if (type instanceof ParameterizedType parameterized) {
            return parameterized.getActualTypeArguments()[index];
        }
        throw new WireException(type.getTypeName() + " without its type arguments");
    }

    /// A record's components, their accessors and its canonical constructor.
    private record Shape(List<RecordComponent> components, List<Method> accessors, Constructor<?> constructor) {

        static Shape of(Class<?> type) {
            var components = List.of(type.getRecordComponents());
            var types = components.stream().map(RecordComponent::getType).toArray(Class<?>[]::new);
            try {
                var accessors = components.stream().map(RecordComponent::getAccessor).toList();
                var constructor = type.getDeclaredConstructor(types);
                // a record of a test or of a package-private wire type
                accessors.forEach(Method::trySetAccessible);
                constructor.trySetAccessible();
                return new Shape(components, accessors, constructor);
            } catch (NoSuchMethodException e) {
                throw new WireException("no canonical constructor of " + type.getName(), e);
            }
        }
    }

    /// Adds the adapters.
    public static final class Builder {

        private final Map<Class<?>, Adapter<?>> adapters = new HashMap<>();

        private Builder() {
        }

        /// Writes and reads `type`, and every value of it, with `adapter`.
        public <T> Builder adapt(Class<T> type, Adapter<T> adapter) {
            adapters.put(Objects.requireNonNull(type, "type"), Objects.requireNonNull(adapter, "adapter"));
            return this;
        }

        public WireCodec build() {
            return new WireCodec(adapters);
        }
    }
}
