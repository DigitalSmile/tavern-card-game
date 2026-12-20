package io.github.digitalsmile.tavern.profile.store;

import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.deck.SavedDeck;
import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.record.FinishedRun;
import io.github.digitalsmile.tavern.profile.record.Ladders;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Rating;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.profile.record.RunCup;
import io.github.digitalsmile.tavern.profile.record.RunMatch;
import io.github.digitalsmile.tavern.profile.save.SavedGame;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProfileCodecTest {

    private static Profile sample() {
        var profile = Profile.starting(StarterDecks.NILFGAARD);
        var decks = profile.decks().add(new SavedDeck("Spies", new DeckList(1, 2, List.of(3, 3, 4)))).select(0);
        var free = profile.freePlay().add(new SavedDeck("Anything", new DeckList(5, 6, List.of())));
        return new Profile(profile.starter(), profile.collection().add(99), decks, free, profile.record(),
                profile.save());
    }

    private static Profile roundTrip(Profile profile) {
        return ProfileCodec.read(JsonReader.parse(JsonWriter.pretty(ProfileCodec.write(profile))));
    }

    @Test
    void aProfileComesBackAsItWasWritten() {
        var profile = sample();
        assertEquals(profile, roundTrip(profile));
    }

    @Test
    void anEmptyProfileHasNoStarterInItsFile() {
        var profile = Profile.empty();
        assertEquals(profile, roundTrip(profile));
        assertFalse(JsonWriter.pretty(ProfileCodec.write(profile)).contains("starter"));
    }

    @ParameterizedTest
    @CsvSource({"NORTHERN_REALMS, northern-realms", "NILFGAARD, nilfgaard", "MONSTERS, monsters",
            "SKELLIGE, skellige", "SCOIATAEL, scoiatael"})
    void theStarterIsKeptByItsFactionsWord(Faction faction, String word) {
        var base = Profile.empty();
        var profile = new Profile(Optional.of(faction), base.collection(), base.decks(), base.freePlay(), base.record(),
                base.save());
        var file = JsonReader.parse(JsonWriter.pretty(ProfileCodec.write(profile))).asObject();
        assertEquals(word, file.string("starter"));
        assertEquals(profile, ProfileCodec.read(file));
    }

    @Test
    void theRecordComesBackAsItWasWritten() {
        var dossier = Dossier.EMPTY.record(new Observation(new DeckList(1, 2, List.of(3)), Map.of(1, 6), OptionalInt.of(2),
                14, Map.of(3, 9), List.of(3)), List.of(MemoryKey.values()));
        var ladders = Ladders.EMPTY.book(Mode.CLASSIC, Faction.NILFGAARD, 237, true, new Rating(916));
        var record = Record.EMPTY.withLadders(ladders).withDossier("zyvik", dossier)
                .withSettings(Map.of("language", "ru", "cards", "simple")).withRecent("velerad").withRecent("zyvik");
        var profile = sample().withRecord(record);
        assertEquals(profile, roundTrip(profile));
        assertEquals(Record.EMPTY, roundTrip(Profile.empty()).record());
        assertFalse(JsonWriter.pretty(ProfileCodec.write(Profile.empty())).contains("runs"));
    }

    @Test
    void finishedRunsComeBackAsTheyWereWritten() {
        var run = new FinishedRun(Mode.CLASSIC, Instant.parse("2026-10-10T18:00:00Z"), List.of(
                new RunCup(Optional.of("tavern-cup"), List.of("player", "velerad", "zyvik", "otto-bamber"), 1, 625),
                new RunCup(Optional.empty(), List.of("vetala", "player", "zyvik", "velerad"), 2, 300)),
                List.of(new RunMatch(Faction.NILFGAARD, 160, true), new RunMatch(Faction.NORTHERN_REALMS, 0, false)));
        var profile = sample().withRecord(Record.EMPTY.withRun(run).withRun(run));
        assertEquals(profile, roundTrip(profile));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"mode\": \"chess\", \"ended\": \"2026-10-10T18:00:00Z\", \"cups\": [], \"matches\": []}",
            "{\"mode\": \"classic\", \"ended\": \"yesterday\", \"cups\": [], \"matches\": []}",
            "{\"mode\": \"classic\", \"ended\": \"2026-10-10T18:00:00Z\", \"cups\": [{\"standings\": [\"player\"], \"place\": 2, \"bonus\": 0}], \"matches\": []}",
            "{\"mode\": \"classic\", \"ended\": \"2026-10-10T18:00:00Z\", \"cups\": [], \"matches\": [{\"faction\": \"nilfgaard\", \"points\": 10}]}",
            "{\"mode\": \"classic\", \"ended\": \"2026-10-10T18:00:00Z\", \"cups\": [], \"matches\": [{\"faction\": \"nilfgaard\", \"points\": -1, \"won\": false}]}"
    })
    void aBrokenFinishedRunIsRefused(String run) {
        var json = "{\"schema\": 2, \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, "
                + "\"freePlay\": {\"selected\": 0, \"list\": []}, \"record\": {\"ladders\": {\"modes\": {}, "
                + "\"classic\": {}, \"ratings\": {}}, \"dossiers\": {}, \"runs\": [" + run + "]}}";
        assertThrows(JsonException.class, () -> ProfileCodec.read(JsonReader.parse(json)));
    }

    @Test
    void aSavedGameComesBackAsItWasWritten() {
        var replay = new Replay(42, new DeckList(1, 2, List.of(3)), new DeckList(4, 5, List.of(6)),
                List.of(new EndMulligan(), new Pass()));
        var filters = RandomFilters.ANY.withTier(Optional.of(StrengthTier.T2)).withFaction(Optional.of(Faction.NILFGAARD));
        var save = new SavedGame("zyvik", "nr-commandos", filters, replay, Instant.parse("2026-10-08T09:30:00Z"));
        var profile = sample().withSave(Optional.of(save));
        assertEquals(profile, roundTrip(profile));
        var bare = new SavedGame("zyvik", "nr-commandos", RandomFilters.ANY, replay, Instant.EPOCH);
        assertEquals(Optional.of(bare), roundTrip(Profile.empty().withSave(Optional.of(bare))).save());
        assertFalse(JsonWriter.pretty(ProfileCodec.write(Profile.empty())).contains("save"));
        var modern = new SavedGame("zyvik", "nr-siege", RandomFilters.ANY, Mode.MODERN, replay, Instant.EPOCH);
        assertEquals(Optional.of(modern), roundTrip(Profile.empty().withSave(Optional.of(modern))).save(),
                "the Mode kept (ADR 0182)");
        assertEquals(Mode.CLASSIC, bare.mode(), "Classic when the file says nothing");
        assertThrows(IllegalArgumentException.class, () -> new SavedGame("zyvik", "nr-commandos", RandomFilters.ANY,
                new Replay(RuleSet.STANDARD, 1, replay.deck0(), replay.deck1(), List.of(), OptionalInt.of(0)),
                Instant.EPOCH), "a conceded match is over");
    }

    @Test
    void aProfileOfSchemaOneHasAnEmptyRecord() {
        var json = """
                {"schema": 1, "collection": [], "decks": {"selected": 0, "list": []}, "freePlay": {"selected": 0, "list": []}}
                """;
        assertEquals(Record.EMPTY, ProfileCodec.read(JsonReader.parse(json)).record());
        assertEquals(2, ProfileCodec.SCHEMA);
    }

    @Test
    void theFileReadsAsDocumented() {
        var json = """
                {
                  "schema": 1,
                  "starter": "northern-realms",
                  "collection": [{"card": 122101, "copies": 2}],
                  "decks": {"selected": 0, "list": [{"name": "Siege Engineers", "leader": 202181, "stratagem": 202140, "cards": [122101]}]},
                  "freePlay": {"selected": 0, "list": []}
                }
                """;
        var profile = ProfileCodec.read(JsonReader.parse(json));
        assertEquals(Optional.of(Faction.NORTHERN_REALMS), profile.starter());
        assertEquals(2, profile.collection().copies(122101));
        assertEquals(new DeckList(202181, 202140, List.of(122101)), profile.decks().get(0).list());
        assertEquals(0, profile.freePlay().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"schema\": 3, \"starter\": \"nilfgaard\", \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 2, \"starter\": \"nilfgaard\", \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 2, \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}, \"record\": {\"ladders\": {\"modes\": {\"chess\": {\"score\": 1, \"matches\": 1, \"wins\": 0}}, \"classic\": {}, \"ratings\": {}}, \"dossiers\": {}}}",
            "{\"schema\": 2, \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}, \"record\": {\"ladders\": {\"modes\": {}, \"classic\": {}, \"ratings\": {}}, \"dossiers\": {\"zyvik\": {\"matches\": -1}}}}",
            "{\"schema\": 1, \"starter\": \"syndicate\", \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 1, \"starter\": \"nilfgaard\", \"collection\": [{\"card\": 1, \"copies\": 1}, {\"card\": 1, \"copies\": 2}], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 1, \"starter\": \"nilfgaard\", \"collection\": [{\"card\": 1, \"copies\": 0}], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 1, \"starter\": \"nilfgaard\", \"collection\": [], \"decks\": {\"selected\": 3, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 1, \"starter\": \"nilfgaard\", \"collection\": [], \"decks\": {\"selected\": 0, \"list\": [{\"name\": \" \", \"leader\": 1, \"stratagem\": 2, \"cards\": []}]}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
            "{\"schema\": 1, \"starter\": \"nilfgaard\", \"collection\": []}",
            "[]"
    })
    void whatIsNotAProfileIsRefused(String json) {
        assertThrows(JsonException.class, () -> ProfileCodec.read(JsonReader.parse(json)));
    }
}
