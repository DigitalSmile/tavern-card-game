package io.github.digitalsmile.tavern.json.codec;

import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.JsonString;
import io.github.digitalsmile.tavern.json.JsonValue;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.LongFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/// How a [WireCodec] writes a type it does not take apart itself: a card definition by its id, an identity's id
/// as text, a Run file's card moved as an array. Reading may refuse a value with a [WireException]; an
/// `IllegalArgumentException`, an `IllegalStateException` or a `JsonException` it throws is one too.
///
/// @param <T> the type adapted
public interface Adapter<T> {

    JsonValue write(T value);

    T read(JsonValue json);

    /// A type `write` writes and `read` reads.
    static <T> Adapter<T> of(Function<? super T, ? extends JsonValue> write,
                             Function<? super JsonValue, ? extends T> read) {
        Objects.requireNonNull(write, "write");
        Objects.requireNonNull(read, "read");
        return new Adapter<>() {
            @Override
            public JsonValue write(T value) {
                return write.apply(value);
            }

            @Override
            public T read(JsonValue json) {
                return read.apply(json);
            }
        };
    }

    /// A type written as an int: `id` gives it, `of` takes it back.
    static <T> Adapter<T> ofInt(ToIntFunction<T> id, IntFunction<T> of) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(of, "of");
        return Adapter.of(value -> JsonValue.of(id.applyAsInt(value)), json -> of.apply(Shape.toInt(numeric(json))));
    }

    /// A type written as a long: `number` gives it, `of` takes it back.
    static <T> Adapter<T> ofLong(ToLongFunction<T> number, LongFunction<T> of) {
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(of, "of");
        return Adapter.of(value -> JsonValue.of(number.applyAsLong(value)), json -> of.apply(Shape.toLong(numeric(json))));
    }

    /// A type written as a string: `text` gives it, `of` takes it back.
    static <T> Adapter<T> ofString(Function<T, String> text, Function<String, T> of) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(of, "of");
        return Adapter.of(value -> JsonValue.of(text.apply(value)), json -> {
            if (!(json instanceof JsonString(var value))) {
                throw new WireException("not a string: " + json);
            }
            return of.apply(value);
        });
    }

    private static JsonNumber numeric(JsonValue json) {
        if (!(json instanceof JsonNumber number)) {
            throw new WireException("not a number: " + json);
        }
        return number;
    }
}
