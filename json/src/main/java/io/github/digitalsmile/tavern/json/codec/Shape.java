package io.github.digitalsmile.tavern.json.codec;

import io.github.digitalsmile.tavern.json.JsonNumber;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/// A type as a [WireCodec] carries it: one node per type, made once from the type's declaration and kept
/// ([Shapes]). Writing and reading each switch over it.
sealed interface Shape {

    /// A number, a boolean or a string.
    enum Scalar implements Shape {
        INT,
        LONG,
        BOOLEAN,
        STRING
    }

    /// An enum: each constant by its name, in [Naming]'s form.
    ///
    /// @param names  the names by ordinal
    /// @param byName the constants by name
    record Constant(Class<?> type, List<String> names, Map<String, Object> byName) implements Shape {
    }

    /// An `Optional`: its value, or `null`; a record's member that is empty may be left out ([WireCodec.Builder#omitEmpty]).
    record Maybe(Shape value) implements Shape {
    }

    /// A `List`: an array.
    record ListOf(Type type, Shape element) implements Shape {
    }

    /// A `Set`: an array in its elements' natural order, each once.
    record SetOf(Type type, Shape element) implements Shape {
    }

    /// A `Map`: an array of `[key, value]` pairs in the keys' natural order, each key once.
    record MapOf(Type type, Shape key, Shape value) implements Shape {
    }

    /// A record: an object of its components, in their order.
    record Struct(Class<?> type, List<Member> members, Constructor<?> constructor) implements Shape {
    }

    /// A record's component.
    record Member(String name, Method accessor, Shape shape) {
    }

    /// A sealed interface: the object of one of its records, which names the record in the codec's type member.
    ///
    /// @param byName the records' shapes by their names
    /// @param names  the records' names by class
    record Union(Class<?> type, Map<String, Shape> byName, Map<Class<?>, String> names) implements Shape {
    }

    /// A type an [Adapter] writes and reads.
    record Adapted(Class<?> type, Adapter<Object> adapter) implements Shape {
    }

    /// A type written as another, its file's shape (the Run file's records, ADR 0229): `to` makes the other, `from`
    /// takes it back.
    record Mapped(Class<?> type, Shape file, Function<Object, Object> to, Function<Object, Object> from)
            implements Shape {
    }

    /// A type whose shape is still being made where it refers to itself; set once it is made, before any value
    /// is carried.
    final class Ref implements Shape {

        private final Type type;
        private Shape target;

        Ref(Type type) {
            this.type = type;
        }

        Shape target() {
            return Objects.requireNonNull(target, () -> type.getTypeName() + " not made yet");
        }

        void target(Shape value) {
            target = value;
        }
    }

    /// The record shape `shape` is, through a [Ref].
    static Struct struct(Shape shape) {
        return (Struct) (shape instanceof Ref ref ? ref.target() : shape);
    }

    static int toInt(JsonNumber number) {
        var value = toLong(number);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new WireException("out of an int's range: " + number.text());
        }
        return (int) value;
    }

    static long toLong(JsonNumber number) {
        try {
            return Long.parseLong(number.text());
        } catch (NumberFormatException e) {
            throw new WireException("not an integer: " + number.text(), e);
        }
    }
}
