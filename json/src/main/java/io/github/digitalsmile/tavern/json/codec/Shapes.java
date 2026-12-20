package io.github.digitalsmile.tavern.json.codec;

import io.github.digitalsmile.tavern.json.codec.Shape.Adapted;
import io.github.digitalsmile.tavern.json.codec.Shape.Constant;
import io.github.digitalsmile.tavern.json.codec.Shape.ListOf;
import io.github.digitalsmile.tavern.json.codec.Shape.MapOf;
import io.github.digitalsmile.tavern.json.codec.Shape.Mapped;
import io.github.digitalsmile.tavern.json.codec.Shape.Maybe;
import io.github.digitalsmile.tavern.json.codec.Shape.Member;
import io.github.digitalsmile.tavern.json.codec.Shape.Ref;
import io.github.digitalsmile.tavern.json.codec.Shape.Scalar;
import io.github.digitalsmile.tavern.json.codec.Shape.SetOf;
import io.github.digitalsmile.tavern.json.codec.Shape.Struct;
import io.github.digitalsmile.tavern.json.codec.Shape.Union;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/// The [Shape]s of a [WireCodec]'s types, each made once from its declaration and kept. Making a type's shape
/// makes the shapes of every type reachable from it, so a type the codec cannot carry fails when its shape is
/// made, before any value is: that is [WireCodec#check]. A record's type variables are those of the type asked
/// for (`Pair<List<String>>`'s components are lists of strings); a type that refers to itself refers to its
/// shape through a [Ref]. Thread-safe: shapes are made under a lock, and only once complete are they kept.
final class Shapes {

    private final Map<Class<?>, Adapter<?>> adapters;
    private final Map<Class<?>, Via> vias;
    private final Naming naming;
    private final Map<Type, Shape> made = new ConcurrentHashMap<>();

    /// A type written as `file`: see [WireCodec.Builder#via].
    record Via(Class<?> file, Function<Object, Object> to, Function<Object, Object> from) {
    }

    Shapes(Map<Class<?>, Adapter<?>> adapters, Map<Class<?>, Via> vias, Naming naming) {
        this.adapters = Map.copyOf(adapters);
        this.vias = Map.copyOf(vias);
        this.naming = Objects.requireNonNull(naming, "naming");
    }

    /// The shape of `type`.
    ///
    /// @throws WireException naming the first type reachable from it that has none
    Shape of(Type type) {
        var found = made.get(type);
        if (found != null) {
            return found;
        }
        synchronized (this) {
            var making = new HashMap<Type, Shape>();
            var shape = make(type, making, type.getTypeName());
            made.putAll(making);
            return shape;
        }
    }

    private Shape make(Type type, Map<Type, Shape> making, String path) {
        var found = made.get(type);
        if (found == null) {
            found = making.get(type);
        }
        if (found != null) {
            return found;
        }
        var raw = raw(type, path);
        var adapter = adapters.get(raw);
        var via = vias.get(raw);
        Shape shape;
        if (adapter != null) {
            shape = new Adapted(raw, adapted(adapter));
        } else if (via != null) {
            shape = new Mapped(raw, make(via.file(), making, path + "→" + via.file().getSimpleName()), via.to(),
                    via.from());
        } else if (raw == int.class || raw == Integer.class) {
            shape = Scalar.INT;
        } else if (raw == long.class || raw == Long.class) {
            shape = Scalar.LONG;
        } else if (raw == boolean.class || raw == Boolean.class) {
            shape = Scalar.BOOLEAN;
        } else if (raw == String.class) {
            shape = Scalar.STRING;
        } else if (raw.isEnum()) {
            shape = constant(raw);
        } else if (raw == Optional.class) {
            shape = new Maybe(make(argument(type, 0), making, path));
        } else if (raw == List.class) {
            shape = new ListOf(type, make(argument(type, 0), making, path));
        } else if (raw == Set.class) {
            shape = new SetOf(type, make(argument(type, 0), making, path));
        } else if (raw == Map.class) {
            shape = new MapOf(type, make(argument(type, 0), making, path), make(argument(type, 1), making, path));
        } else if (raw.isRecord() || raw.isSealed() && raw.isInterface()) {
            // a record or a sealed interface may refer to itself: its shape is a Ref until it is made
            var ref = new Ref(type);
            making.put(type, ref);
            shape = raw.isRecord() ? struct(type, raw, making, path) : union(raw, making, path);
            ref.target(shape);
        } else {
            throw new WireException("no shape for " + type.getTypeName() + " at " + path);
        }
        making.put(type, shape);
        return shape;
    }

    @SuppressWarnings("unchecked")
    private static Adapter<Object> adapted(Adapter<?> adapter) {
        return (Adapter<Object>) adapter;
    }

    private Constant constant(Class<?> type) {
        var names = new ArrayList<String>();
        var byName = new HashMap<String, Object>();
        for (var constant : type.getEnumConstants()) {
            var name = naming.of((Enum<?>) constant);
            names.add(name);
            if (byName.put(name, constant) != null) {
                throw new WireException(type.getName() + " has two constants named " + name);
            }
        }
        return new Constant(type, List.copyOf(names), Map.copyOf(byName));
    }

    private Struct struct(Type type, Class<?> raw, Map<Type, Shape> making, String path) {
        var variables = raw.getTypeParameters();
        var bound = new HashMap<TypeVariable<?>, Type>();
        if (variables.length > 0) {
            if (!(type instanceof ParameterizedType parameterized)) {
                throw new WireException(type.getTypeName() + " without its type arguments at " + path);
            }
            var arguments = parameterized.getActualTypeArguments();
            for (int i = 0; i < variables.length; i++) {
                bound.put(variables[i], arguments[i]);
            }
        }
        var components = raw.getRecordComponents();
        var types = Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new);
        try {
            var constructor = raw.getDeclaredConstructor(types);
            // a record of a test, a package-private wire type or a file's private record
            constructor.trySetAccessible();
            var members = new ArrayList<Member>();
            for (var component : components) {
                var accessor = component.getAccessor();
                accessor.trySetAccessible();
                var resolved = resolve(component.getGenericType(), bound, path);
                members.add(new Member(component.getName(), accessor,
                        make(resolved, making, path + "." + component.getName())));
            }
            return new Struct(raw, List.copyOf(members), constructor);
        } catch (NoSuchMethodException e) {
            throw new WireException("no canonical constructor of " + raw.getName(), e);
        }
    }

    private Union union(Class<?> sealed, Map<Type, Shape> making, String path) {
        var kinds = new LinkedHashMap<String, Class<?>>();
        collect(sealed, kinds);
        var byName = new HashMap<String, Shape>();
        var names = new HashMap<Class<?>, String>();
        kinds.forEach((name, kind) -> {
            byName.put(name, make(kind, making, path + "<" + kind.getSimpleName() + ">"));
            names.put(kind, name);
        });
        return new Union(sealed, Map.copyOf(byName), Map.copyOf(names));
    }

    /// The records of a sealed interface by their names, through sealed interfaces under it.
    private void collect(Class<?> sealed, Map<String, Class<?>> found) {
        for (var kind : sealed.getPermittedSubclasses()) {
            if (kind.isRecord()) {
                var previous = found.put(naming.of(kind), kind);
                if (previous != null) {
                    throw new WireException(sealed.getName() + " has two records named " + naming.of(kind));
                }
            } else if (kind.isSealed() && kind.isInterface()) {
                collect(kind, found);
            } else {
                throw new WireException(kind.getName() + " under " + sealed.getName() + " is not a record");
            }
        }
    }

    /// `type` with the record's type variables in it bound.
    private static Type resolve(Type type, Map<TypeVariable<?>, Type> bound, String path) {
        return switch (type) {
            case Class<?> kind -> kind;
            case TypeVariable<?> variable -> {
                var found = bound.get(variable);
                if (found == null) {
                    throw new WireException("an unbound " + variable.getName() + " at " + path);
                }
                yield found;
            }
            case ParameterizedType parameterized -> {
                var arguments = Arrays.stream(parameterized.getActualTypeArguments())
                        .map(argument -> resolve(argument, bound, path)).toList();
                yield arguments.equals(List.of(parameterized.getActualTypeArguments())) ? parameterized
                        : new Generic((Class<?>) parameterized.getRawType(), arguments);
            }
            default -> throw new WireException("no shape for " + type.getTypeName() + " at " + path);
        };
    }

    private static Class<?> raw(Type type, String path) {
        return switch (type) {
            case Class<?> kind -> kind;
            case ParameterizedType parameterized -> (Class<?>) parameterized.getRawType();
            default -> throw new WireException("no shape for " + type.getTypeName() + " at " + path);
        };
    }

    private static Type argument(Type type, int index) {
        if (type instanceof ParameterizedType parameterized) {
            return parameterized.getActualTypeArguments()[index];
        }
        throw new WireException(type.getTypeName() + " without its type arguments");
    }

    /// A generic type with its type variables bound, equal to the JDK's of the same type.
    private record Generic(Class<?> raw, List<Type> arguments) implements ParameterizedType {

        @Override
        public Type[] getActualTypeArguments() {
            return arguments.toArray(Type[]::new);
        }

        @Override
        public Type getRawType() {
            return raw;
        }

        @Override
        public Type getOwnerType() {
            return raw.getDeclaringClass();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ParameterizedType that && raw.equals(that.getRawType())
                    && Objects.equals(getOwnerType(), that.getOwnerType())
                    && Arrays.equals(getActualTypeArguments(), that.getActualTypeArguments());
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(getActualTypeArguments()) ^ Objects.hashCode(getOwnerType()) ^ raw.hashCode();
        }

        @Override
        public String getTypeName() {
            return raw.getName() + arguments.stream().map(Type::getTypeName).collect(Collectors.joining(", ", "<", ">"));
        }

        @Override
        public String toString() {
            return getTypeName();
        }
    }
}
