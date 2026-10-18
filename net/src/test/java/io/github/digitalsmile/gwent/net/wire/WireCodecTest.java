package io.github.digitalsmile.gwent.net.wire;

import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.PlayerOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.seat.RandomPlayer;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.host.view.Fact.Happened;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.host.view.Viewer;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.net.fixture.Tables;
import io.github.digitalsmile.gwent.net.lobby.CharacterPick;
import io.github.digitalsmile.gwent.net.lobby.EntrantView;
import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.LobbyView;
import io.github.digitalsmile.gwent.net.lobby.cup.CupEntrant;
import io.github.digitalsmile.gwent.net.lobby.cup.CupRow;
import io.github.digitalsmile.gwent.net.lobby.cup.CupSeries;
import io.github.digitalsmile.gwent.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.gwent.net.lobby.cup.CupView;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.Invalid;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.NotPredefined;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.SameFaction;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.UnknownCard;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.UnknownDeck;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupProblem.WrongCount;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.Watch;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage.SubmitLineup;
import io.github.digitalsmile.gwent.net.protocol.Protocol;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.tournament.bracket.Placing;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Tag;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class WireCodecTest {

    private final WireCodec codec = Protocol.codec(Tables.DATA.pool());
    private final WireCodec plain = WireCodec.builder().build();

    record Sample(int number, long big, boolean flag, String text, Zone zone, Optional<String> maybe,
                  List<Integer> list, Set<String> set, Map<Integer, String> map) {
    }

    sealed interface Shape permits Circle, Square {
    }

    record Circle(int radius) implements Shape {
    }

    record Square(int side) implements Shape {

        Square {
            if (side < 0) {
                throw new IllegalArgumentException("a negative side");
            }
        }
    }

    record Holder(Shape shape) {
    }

    record Unsupported(double ratio) {
    }

    private static final Sample SAMPLE = new Sample(-7, 1L << 40, true, "Ciri \"Zireael\"", Zone.GRAVEYARD,
            Optional.of("x"), List.of(3, 1, 2), Set.of("b", "a"), Map.of(2, "two", 1, "one"));

    private <T> T roundTrip(WireCodec with, Class<T> type, T value) {
        var text = JsonWriter.compact(with.write(type, value));
        return with.read(type, JsonReader.parse(text));
    }

    @Test
    void aRecordGoesThereAndBack() {
        assertEquals(SAMPLE, roundTrip(plain, Sample.class, SAMPLE));
        var empty = new Sample(0, 0, false, "", Zone.DECK, Optional.empty(), List.of(), Set.of(), Map.of());
        assertEquals(empty, roundTrip(plain, Sample.class, empty));
    }

    @Test
    void aSealedMemberIsNamed() {
        var json = plain.write(Holder.class, new Holder(new Square(3)));
        assertEquals("{\"shape\":{\"@type\":\"Square\",\"side\":3}}", JsonWriter.compact(json));
        assertEquals(new Holder(new Square(3)), plain.read(Holder.class, json));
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
        // a set with a value twice, a map with a key twice
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"set\":[]", "\"set\":[\"a\",\"a\"]")));
        assertThrows(WireException.class, () -> read(Sample.class, good.replace("\"map\":[]", "\"map\":[[1,\"a\"],[1,\"b\"]]")));
        // a record of no member of the interface, none named, one its constructor refuses
        assertThrows(WireException.class, () -> read(Holder.class, "{\"shape\":{\"@type\":\"Triangle\",\"side\":3}}"));
        assertThrows(WireException.class, () -> read(Holder.class, "{\"shape\":{\"side\":3}}"));
        assertThrows(WireException.class, () -> read(Holder.class, "{\"shape\":{\"@type\":\"Square\",\"side\":-1}}"));
    }

    @Test
    void aNullOrATypeWithoutShapeIsNotCarried() {
        assertThrows(WireException.class, () -> plain.write(Holder.class, new Holder(null)));
        assertThrows(WireException.class, () -> plain.check(Unsupported.class));
        assertThrows(WireException.class, () -> plain.write(Unsupported.class, new Unsupported(0.5)));
    }

    @Test
    void theProtocolsTypesCanAllBeCarried() {
        codec.check(ServerMessage.class);
        codec.check(Event.class);
        codec.check(Action.class);
        assertTrue(Event.class.getPermittedSubclasses().length > 50);
    }

    @Test
    void everyViewAndPromptOfRealMatchesGoesThereAndBack() {
        var engine = Tables.engine();
        var events = new HashSet<Class<?>>();
        int messages = 0;
        var decks = StarterDecks.all();
        for (int i = 0; i < decks.size(); i++) {
            var mine = decks.get(i).deck(Tables.DATA.pool());
            var theirs = decks.get((i + 1) % decks.size()).deck(Tables.DATA.pool());
            for (long seed = 1; seed <= 3; seed++) {
                var sent = new ArrayList<ServerMessage>();
                var host = MatchHost.builder(engine, new MatchSetup(RuleSet.STANDARD, seed * 13 + i, mine, theirs))
                        .seat(Seat.FIRST, new Telling(seed, sent)).seat(Seat.SECOND, new Telling(~seed, sent))
                        .watch(Viewer.SPECTATOR, view -> sent.add(new Shown(view))).viewSeed(seed).start();
                host.run(10_000);
                assertTrue(host.over());
                for (var message : sent) {
                    assertEquals(message, roundTrip(codec, ServerMessage.class, message));
                    if (message instanceof Shown(View view)) {
                        view.facts().forEach(fact -> {
                            if (fact instanceof Happened(Event event)) {
                                events.add(event.getClass());
                            }
                        });
                    }
                }
                messages += sent.size();
            }
        }
        assertTrue(messages > 1_000, messages + " messages");
        assertTrue(events.size() > 25, events.size() + " kinds of event");
    }

    @Test
    void theLobbysMessagesGoThereAndBack() {
        var setup = GameSetup.cup(Mode.MODERN, BracketKind.LEAGUE, 6, new SeriesFormat(3, 3, 1))
                .withCharacters(List.of(new CharacterPick.Named("josta"), new CharacterPick.OfTier(StrengthTier.T2)));
        var view = new LobbyView(Optional.of("01234-56789"), setup, LobbyPhase.DECKS,
                List.of(new EntrantView("Ann", true, true, true, false, 900, Optional.empty()),
                        new EntrantView("Josta", false, true, true, true, 1210, Optional.of("josta"))),
                1, Optional.of(Duration.ofSeconds(200)));
        assertEquals(new Lobby(view), roundTrip(codec, ServerMessage.class, new Lobby(view)));
        var problems = new LineupChecked(List.of(new WrongCount(2, 3), new UnknownDeck(0, "x"), new NotPredefined(1),
                new UnknownCard(1, 7), new SameFaction(2, Faction.SKELLIGE),
                new Invalid(0, new ProvisionsExceeded(170, 165))));
        assertEquals(problems, roundTrip(codec, ServerMessage.class, problems));
        var lineup = new SubmitLineup(List.of(new Predefined("nr-siege"),
                new Built("Mine", new DeckList(1, 2, List.of(3, 3, 4)))));
        assertEquals(lineup, roundTrip(codec, ClientMessage.class, lineup));
    }

    @Test
    void theCupsMessagesGoThereAndBack() {
        // ADR 0202: a league of three under way, a Series played, one on a table, a rest
        var entrants = List.of(new CupEntrant("Ann", Optional.empty(), false),
                new CupEntrant("Josta", Optional.of("josta"), false), new CupEntrant("Bob", Optional.empty(), false));
        var series = List.of(new CupSeries(0, 0, 0, -1, CupSeriesStatus.BYE, Optional.of(0), 0, 0, 0, 0),
                new CupSeries(0, 1, 1, 2, CupSeriesStatus.PLAYED, Optional.of(1), 0, 1, 0, 140),
                new CupSeries(1, 0, 0, 2, CupSeriesStatus.PLAYING, Optional.empty(), 0, 0, 0, 0));
        var table = List.of(new CupRow(2, 1, 1, 140, Optional.of(Placing.WINNER), 500),
                new CupRow(0, 0, 0, 0, Optional.empty(), 0));
        var state = new CupState(new CupView(BracketKind.LEAGUE, SeriesFormat.BO1, entrants, series, table, 0, false));
        assertEquals(state, roundTrip(codec, ServerMessage.class, state));
        assertEquals(new Watch(2), roundTrip(codec, ClientMessage.class, new Watch(2)));
    }

    private <T> T read(Class<T> type, String text) {
        JsonValue json = JsonReader.parse(text);
        return plain.read(type, json);
    }

    /// A random player that also keeps what a host would send it.
    private static final class Telling implements PlayerOccupant {

        private final RandomPlayer random;
        private final List<ServerMessage> sent;

        Telling(long seed, List<ServerMessage> sent) {
            this.random = new RandomPlayer(seed);
            this.sent = sent;
        }

        @Override
        public void see(View view) {
            sent.add(new Shown(view));
        }

        @Override
        public Optional<Action> act(Prompt prompt) {
            // with and without a timer
            var timeLeft = prompt.sequence() % 2 == 0 ? Optional.<Duration>empty() : Optional.of(Duration.ofMillis(prompt.sequence() * 997L));
            sent.add(new Asked(prompt, timeLeft));
            return random.act(prompt);
        }
    }
}
