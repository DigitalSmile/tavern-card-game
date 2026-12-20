package io.github.digitalsmile.tavern.net.lobby.save;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.series.PlayedMatch;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holding;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.SeriesMatch;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A paused game's file and the store of them (ADR 0232).
class SavedGameCodecTest {

    private static final DeckList LIST = new DeckList(1, 2, List.of(3, 3, 4));
    private static final UUID ANN = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID BOB = UUID.fromString("00000000-0000-4000-8000-000000000002");

    private final SavedGameCodec codec = new SavedGameCodec();

    /// A `run` league of Ann, Bob and Josta paused after its first Series, the second under way.
    static SavedGame game(UUID id) {
        var setup = GameSetup.run(BracketKind.LEAGUE, 3, SeriesFormat.BO3)
                .withCharacters(List.of(new CharacterPick.Named("josta")));
        var deck = new SavedGame.Deck("built-northern_realms", "Mine", LIST);
        var people = List.of(new SavedGame.Person(ANN, "Ann", 1012, List.of(deck)),
                new SavedGame.Person(BOB, "Bob", 988, List.of(deck)));
        var collection = new CardCollection(new CardStock(Map.of(4, 2)), new CardStock(Map.of(3, 2)));
        var holdings = new Holdings(setup.terms().allowances(), Map.of("person-0", new Holding(collection, 132),
                "person-1", new Holding(collection, 130), "josta", new Holding(collection, 150)),
                List.of(new Transfer(3, "person-1", "pot"), new Transfer(3, "person-1", "person-0")));
        var outcome = new SeriesOutcome(Side.A, 2, 1, 220, 90);
        var replay = new Replay(5, LIST, LIST, List.of());
        var held = new Escrow.Held(Band.I, Stake.of(3), Stake.tradeUp(5, 6));
        var won = new PlayedMatch("a", "b", Optional.of(Side.A), false);
        var ended = new SeriesResult(Optional.of(Side.A), List.of(won), List.of(replay), new Pair<>(0, 1),
                new Pair<>(220, 90), held);
        var underway = new SavedGame.Underway(1, 0, List.of(deck), List.of(deck), List.of(), List.of(),
                List.of(new SeriesMatch("built-northern_realms", "built-northern_realms", Optional.empty())),
                List.of(new PlayedMatch("built-northern_realms", "built-northern_realms", Optional.empty(), false)),
                List.of(replay), new Pair<>(0, 0), new Pair<>(50, 50), Optional.of(new Escrow.Unstaked(
                Escrow.Why.DECLINED)), 1);
        var cup = new SavedGame.Cup(11, List.of("josta", "person-0", "person-1", "bye"),
                List.of(new SavedGame.Played(0, 1, outcome)), Optional.of(holdings),
                List.of(new SavedGame.Paid("person-1", Stake.of(3))), List.of(new SavedGame.Ended(0, 1, ended)),
                List.of(underway), List.of());
        return new SavedGame(id, setup, ANN, people, List.of("josta"), cup);
    }

    @Test
    void aSavedGameReadsBackAsItWasWritten() {
        var game = game(UUID.randomUUID());
        var text = JsonWriter.compact(codec.write(game));
        assertEquals(game, codec.read(JsonReader.parse(text)));
        assertTrue(text.startsWith("{\"schema\":1,"), text);
        assertTrue(text.contains("\"kind\":\"held\""), text);
        assertThrows(JsonException.class, () -> codec.read(JsonReader.parse(text.replace("\"schema\":1",
                "\"schema\":2"))), "a schema this host does not know");
    }

    @Test
    void theStoreKeepsEachGameByItsIdAndAPauseAgainReplacesIt(@TempDir Path directory) throws Exception {
        var store = new FileGameStore(directory.resolve("games"));
        assertEquals(List.of(), store.names());
        var id = UUID.randomUUID();
        var name = store.save(game(id));
        assertEquals(id.toString(), name);
        assertEquals(game(id), store.load(name));
        var later = game(id);
        assertEquals(name, store.save(later));
        assertEquals(List.of(name), store.names(), "the same game, one file");
        var other = store.save(game(UUID.randomUUID()));
        assertEquals(List.of(name, other).stream().sorted().toList(), store.names());
        assertThrows(GameStoreException.class, () -> store.load("../" + name), "not a game's name");
        assertThrows(GameStoreException.class, () -> store.load(UUID.randomUUID().toString()), "no such game");
        Files.writeString(directory.resolve("games").resolve(name + ".json"), "{\"schema\": 1}");
        assertThrows(GameStoreException.class, () -> store.load(name), "a file that is no game");
    }
}
