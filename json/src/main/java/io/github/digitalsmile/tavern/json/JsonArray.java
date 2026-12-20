package io.github.digitalsmile.tavern.json;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public record JsonArray(List<JsonValue> values) implements JsonValue {

    public JsonArray {
        values = List.copyOf(values);
    }

    public static JsonArray ofStrings(Iterable<String> strings) {
        var values = new ArrayList<JsonValue>();
        strings.forEach(s -> values.add(JsonValue.of(s)));
        return new JsonArray(values);
    }

    public static JsonArray ofLongs(Iterable<? extends Number> numbers) {
        var values = new ArrayList<JsonValue>();
        numbers.forEach(n -> values.add(JsonValue.of(n.longValue())));
        return new JsonArray(values);
    }

    public int size() {
        return values.size();
    }

    public JsonValue get(int index) {
        return values.get(index);
    }

    public <T> List<T> map(Function<JsonValue, T> mapper) {
        return values.stream().map(mapper).toList();
    }
}
