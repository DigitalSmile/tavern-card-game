package io.github.digitalsmile.gwent.net.wire;

import io.github.digitalsmile.gwent.json.JsonNumber;
import io.github.digitalsmile.gwent.json.JsonString;
import io.github.digitalsmile.gwent.json.JsonValue;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.LongFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/// How a [WireCodec] writes a type that is not a plain record: a card definition by its id, an
/// identity's id as text. Decoding may refuse a value with a [WireException].
///
/// @param <T> the type adapted
public interface Adapter<T> {

    JsonValue write(T value);

    T read(JsonValue json);

    /// A type written as an int: `id` gives it, `of` takes it back.
    static <T> Adapter<T> ofInt(ToIntFunction<T> id, IntFunction<T> of) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(of, "of");
        return new Adapter<>() {
            @Override
            public JsonValue write(T value) {
                return JsonValue.of(id.applyAsInt(value));
            }

            @Override
            public T read(JsonValue json) {
                if (!(json instanceof JsonNumber number)) {
                    throw new WireException("not a number: " + json);
                }
                return of.apply(WireCodec.toInt(number));
            }
        };
    }

    /// A type written as a long: `number` gives it, `of` takes it back.
    static <T> Adapter<T> ofLong(ToLongFunction<T> number, LongFunction<T> of) {
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(of, "of");
        return new Adapter<>() {
            @Override
            public JsonValue write(T value) {
                return JsonValue.of(number.applyAsLong(value));
            }

            @Override
            public T read(JsonValue json) {
                if (!(json instanceof JsonNumber value)) {
                    throw new WireException("not a number: " + json);
                }
                return of.apply(WireCodec.toLong(value));
            }
        };
    }

    /// A type written as a string: `text` gives it, `of` takes it back.
    static <T> Adapter<T> ofString(Function<T, String> text, Function<String, T> of) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(of, "of");
        return new Adapter<>() {
            @Override
            public JsonValue write(T value) {
                return JsonValue.of(text.apply(value));
            }

            @Override
            public T read(JsonValue json) {
                if (!(json instanceof JsonString(var value))) {
                    throw new WireException("not a string: " + json);
                }
                return of.apply(value);
            }
        };
    }
}
