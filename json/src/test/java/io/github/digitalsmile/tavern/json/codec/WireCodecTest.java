package io.github.digitalsmile.tavern.json.codec;

import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.codec.Shape.ListOf;
import io.github.digitalsmile.tavern.json.codec.Shape.Maybe;
import io.github.digitalsmile.tavern.json.codec.Shape.Ref;
import io.github.digitalsmile.tavern.json.codec.Shape.Scalar;
import io.github.digitalsmile.tavern.json.codec.Shape.Struct;
import io.github.digitalsmile.tavern.json.codec.Shape.Union;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WireCodecTest {

    private final WireCodec plain = WireCodec.builder().build();

    enum Zone {
        DECK, HAND, GRAVEYARD, NORTHERN_REALMS
    }

    record Sample(int number, long big, boolean flag, String text, Zone zone, Optional<String> maybe,
                  List<Integer> list, Set<String> set, Map<Integer, String> map) {
    }

    sealed interface Figure permits Circle, Square, Corner {
    }

    record Circle(int radius) implements Figure {
    }

    record Square(int side) implements Figure {

        Square {
            if (side < 0) {
                throw new IllegalArgumentException("a negative side");
            }
        }
    }

    sealed interface Corner extends Figure permits HandPicked {
    }

    record HandPicked(List<String> names) implements Corner {
    }

    record Holder(Figure figure) {
    }

    record Unsupported(double ratio) {
    }

    /// A value of each of two sides, as the wire's `Pair` is.
    record Two<T>(T a, T b) {
    }

    record Twos(Two<List<String>> lists, Two<Integer> counts, Optional<Two<Boolean>> flags) {
    }

    /// A tree: a type that holds itself.
    record Node(String name, List<Node> children, Optional<Node> next) {
    }

    /// A type the game has and a file writes as another.
    record Money(long cents) {
    }

    record Wallet(Money money, Optional<Money> spare) {
    }

    record MoneyFile(String text) {
    }

    private static final Sample SAMPLE = new Sample(-7, 1L << 40, true, "Ciri \"Zireael\"", Zone.GRAVEYARD,
            Optional.of("x"), List.of(3, 1, 2), Set.of("b", "a"), Map.of(2, "two", 1, "one"));

    private static <T> T roundTrip(WireCodec with, Class<T> type, T value) {
        var text = JsonWriter.compact(with.write(type, value));
        return with.read(type, JsonReader.parse(text));
    }

    private <T> T read(Class<T> type, String text) {
        JsonValue json = JsonReader.parse(text);
        return plain.read(type, json);
    }

    @Test
    void aRecordGoesThereAndBack() {
        assertEquals(SAMPLE, roundTrip(plain, Sample.class, SAMPLE));
        var empty = new Sample(0, 0, false, "", Zone.DECK, Optional.empty(), List.of(), Set.of(), Map.of());
        assertEquals(empty, roundTrip(plain, Sample.class, empty));
        assertEquals("{\"number\":0,\"big\":0,\"flag\":false,\"text\":\"\",\"zone\":\"DECK\",\"maybe\":null,"
                + "\"list\":[],\"set\":[],\"map\":[]}", JsonWriter.compact(plain.write(Sample.class, empty)));
    }

    @Test
    void aSealedMemberIsNamedThroughTheInterfacesUnderIt() {
        var json = plain.write(Holder.class, new Holder(new Square(3)));
        assertEquals("{\"figure\":{\"@type\":\"Square\",\"side\":3}}", JsonWriter.compact(json));
        assertEquals(new Holder(new Square(3)), plain.read(Holder.class, json));
        var picked = new Holder(new HandPicked(List.of("a")));
        assertEquals("{\"figure\":{\"@type\":\"HandPicked\",\"names\":[\"a\"]}}",
                JsonWriter.compact(plain.write(Holder.class, picked)));
        assertEquals(picked, roundTrip(plain, Holder.class, picked));
    }

    @Test
    void setsAndMapsAreWrittenInTheirKeysOrder() {
        var forwards = new LinkedHashMap<Integer, String>();
        forwards.put(1, "one");
        forwards.put(2, "two");
        var backwards = new TreeMap<Integer, String>((a, b) -> b - a);
        backwards.putAll(forwards);
        var one = SAMPLE;
        var two = new Sample(one.number(), one.big(), one.flag(), one.text(), one.zone(), one.maybe(), one.list(),
                new HashSet<>(List.of("a", "b")), backwards);
        var text = JsonWriter.compact(plain.write(Sample.class, one));
        assertEquals(text, JsonWriter.compact(plain.write(Sample.class, two)));
        assertTrue(text.contains("\"set\":[\"a\",\"b\"],\"map\":[[1,\"one\"],[2,\"two\"]]"), text);
    }

    @Test
    void readingIsStrict() {
        var good = "{\"number\":1,\"big\":2,\"flag\":true,\"text\":\"t\",\"zone\":\"HAND\",\"maybe\":null,"
                + "\"list\":[],\"set\":[],\"map\":[]}";
        assertEquals(1, read(Sample.class, good).number());
        // a member missing, one too many, of another kind, an unknown constant, a number out of range
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"number\":1,", "")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("{", "{\"extra\":1,")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"flag\":true", "\"flag\":1")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("HAND", "POCKET")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"number\":1", "\"number\":4294967296")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"number\":1", "\"number\":1.5")));
        // an Optional left out where the codec writes null
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"maybe\":null,", "")));
        // a set with a value twice, a map with a key twice, a pair of three
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"set\":[]", "\"set\":[\"a\",\"a\"]")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"map\":[]", "\"map\":[[1,\"a\"],[1,\"b\"]]")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"map\":[]", "\"map\":[[1,\"a\",2]]")));
        // a record of no member of the interface, none named, one its constructor refuses
        assertThrows(WireException.class, () -> read(Holder.class, "{\"figure\":{\"@type\":\"Triangle\",\"side\":3}}"));
        assertThrows(WireException.class, () -> read(Holder.class, "{\"figure\":{\"side\":3}}"));
        assertThrows(WireException.class, () -> read(Holder.class, "{\"figure\":{\"@type\":\"Square\",\"side\":-1}}"));
    }

    @Test
    void aNullOrATypeWithoutShapeIsNotCarried() {
        assertThrows(WireException.class, () -> plain.write(Holder.class, new Holder(null)));
        var unsupported = assertThrows(WireException.class, () -> plain.check(Unsupported.class));
        assertTrue(unsupported.getMessage().contains("Unsupported.ratio"), unsupported.getMessage());
        assertThrows(WireException.class, () -> plain.write(Unsupported.class, new Unsupported(0.5)));
        assertThrows(WireException.class, () -> plain.check(Two.class), "a generic record without its arguments");
    }

    @Test
    void aGenericRecordTakesItsArgumentsFromWhereItIs() {
        var twos = new Twos(new Two<>(List.of("x"), List.of()), new Two<>(1, 2), Optional.of(new Two<>(true, false)));
        var json = plain.write(Twos.class, twos);
        assertEquals("{\"lists\":{\"a\":[\"x\"],\"b\":[]},\"counts\":{\"a\":1,\"b\":2},"
                + "\"flags\":{\"a\":true,\"b\":false}}", JsonWriter.compact(json));
        assertEquals(twos, plain.read(Twos.class, json));
        assertThrows(WireException.class, () -> read(Twos.class,
                "{\"lists\":{\"a\":[1],\"b\":[]},\"counts\":{\"a\":1,\"b\":2},\"flags\":null}"));
    }

    @Test
    void aTypeThatHoldsItselfIsMadeOnce() {
        var tree = new Node("root", List.of(new Node("leaf", List.of(), Optional.empty())),
                Optional.of(new Node("next", List.of(), Optional.empty())));
        assertEquals(tree, roundTrip(plain, Node.class, tree));
        var shapes = new Shapes(Map.of(), Map.of(), Naming.DECLARED);
        var node = assertInstanceOf(Struct.class, shapes.of(Node.class));
        assertSame(node, shapes.of(Node.class), "kept");
        var children = assertInstanceOf(ListOf.class, node.members().get(1).shape());
        assertSame(node, assertInstanceOf(Ref.class, children.element()).target(), "the tree refers to itself");
        assertSame(Scalar.STRING, node.members().getFirst().shape());
        assertInstanceOf(Maybe.class, node.members().get(2).shape());
    }

    @Test
    void theUnionKnowsEveryRecordUnderIt() {
        var shapes = new Shapes(Map.of(), Map.of(), Naming.WORDS);
        var union = assertInstanceOf(Union.class, shapes.of(Figure.class));
        assertEquals(Set.of("circle", "square", "hand-picked"), union.byName().keySet());
        assertEquals("hand-picked", union.names().get(HandPicked.class));
    }

    @Test
    void aFilesCodecNamesInWordsAndLeavesEmptyOptionalsOut() {
        var file = WireCodec.builder().naming(Naming.WORDS).typeMember("kind").omitEmpty().build();
        record Entry(Zone zone, Optional<String> note, Figure figure) {
        }
        var entry = new Entry(Zone.NORTHERN_REALMS, Optional.empty(), new HandPicked(List.of()));
        var json = file.write(Entry.class, entry);
        assertEquals("{\"zone\":\"northern-realms\",\"figure\":{\"kind\":\"hand-picked\",\"names\":[]}}",
                JsonWriter.compact(json));
        assertEquals(entry, file.read(Entry.class, json));
        var noted = new Entry(Zone.HAND, Optional.of("n"), new Circle(1));
        assertEquals(noted, roundTrip(file, Entry.class, noted));
        assertEquals(entry, file.read(Entry.class, JsonReader.parse(
                "{\"zone\":\"northern-realms\",\"note\":null,\"figure\":{\"kind\":\"hand-picked\",\"names\":[]}}")));
        assertThrows(WireException.class, () -> file.read(Entry.class, JsonReader.parse(
                "{\"zone\":\"NORTHERN_REALMS\",\"figure\":{\"kind\":\"hand-picked\",\"names\":[]}}")));
        assertThrows(WireException.class, () -> file.read(Entry.class, JsonReader.parse(
                "{\"zone\":\"hand\",\"figure\":{\"@type\":\"circle\",\"radius\":1}}")));
    }

    @Test
    void aTypeGoesViaItsFilesTypeAndAnAdaptersRefusalIsTheCodecs() {
        var codec = WireCodec.builder()
                .via(Money.class, MoneyFile.class, money -> new MoneyFile(money.cents() / 100 + "." + money.cents() % 100),
                        file -> new Money(Long.parseLong(file.text().replace(".", ""))))
                .adapt(Duration.class, Adapter.ofLong(Duration::toMillis, Duration::ofMillis))
                .build();
        var wallet = new Wallet(new Money(1250), Optional.empty());
        var json = codec.write(Wallet.class, wallet);
        assertEquals("{\"money\":{\"text\":\"12.50\"},\"spare\":null}", JsonWriter.compact(json));
        assertEquals(wallet, codec.read(Wallet.class, json));
        var refused = assertThrows(WireException.class, () -> codec.read(Wallet.class,
                JsonReader.parse("{\"money\":{\"text\":\"lots\"},\"spare\":null}")));
        assertTrue(refused.getMessage().contains("a refused Money"), refused.getMessage());
        var adapted = WireCodec.builder().adapt(Money.class, Adapter.ofString(money -> Long.toString(money.cents()),
                text -> new Money(Long.parseLong(text)))).build();
        assertThrows(WireException.class, () -> adapted.read(Wallet.class,
                JsonReader.parse("{\"money\":\"x\",\"spare\":null}")));
        // an adapter of the JSON itself: a JsonException it meets is the codec's refusal too
        var raw = WireCodec.builder().adapt(Money.class, Adapter.of(
                money -> JsonObject.builder().put("cents", money.cents()).build(),
                value -> new Money(value.asObject().longInteger("cents")))).build();
        var spare = new Wallet(new Money(5), Optional.of(new Money(7)));
        assertEquals("{\"money\":{\"cents\":5},\"spare\":{\"cents\":7}}", JsonWriter.compact(raw.write(Wallet.class,
                spare)));
        assertEquals(spare, roundTrip(raw, Wallet.class, spare));
        assertThrows(WireException.class, () -> raw.read(Wallet.class, JsonReader.parse("{\"money\":5,\"spare\":null}")));
        assertThrows(IllegalArgumentException.class, () -> WireCodec.builder()
                .adapt(Money.class, Adapter.ofLong(Money::cents, Money::new))
                .via(Money.class, MoneyFile.class, money -> new MoneyFile(""), file -> new Money(0)));
    }

    @Test
    void manyThreadsMakeAndUseTheSameShapes() throws InterruptedException {
        var codec = WireCodec.builder().build();
        var tree = new Node("root", List.of(new Node("leaf", List.of(), Optional.empty())), Optional.empty());
        var failures = new ConcurrentLinkedQueue<Throwable>();
        var threads = new ArrayList<Thread>();
        for (int i = 0; i < 8; i++) {
            threads.add(Thread.ofPlatform().start(() -> {
                try {
                    for (int j = 0; j < 200; j++) {
                        assertEquals(tree, roundTrip(codec, Node.class, tree));
                        assertEquals(SAMPLE, roundTrip(codec, Sample.class, SAMPLE));
                    }
                } catch (Throwable e) {
                    failures.add(e);
                }
            }));
        }
        for (var thread : threads) {
            thread.join();
        }
        assertTrue(failures.isEmpty(), failures.toString());
    }
}
