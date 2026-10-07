package io.github.digitalsmile.gwent.profile.store;

import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProfileCodecTest {

    private static Profile sample() {
        var profile = Profile.starting(StarterDecks.NILFGAARD);
        var decks = profile.decks().add(new SavedDeck("Spies", new DeckList(1, 2, List.of(3, 3, 4)))).select(0);
        var free = profile.freePlay().add(new SavedDeck("Anything", new DeckList(5, 6, List.of())));
        return profile.withDecks(decks).withFreePlay(free).withCollection(profile.collection().add(99));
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
    @EnumSource(Faction.class)
    void everyFactionHasAWord(Faction faction) {
        assertEquals(faction, ProfileCodec.faction(ProfileCodec.word(faction)));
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
            "{\"schema\": 2, \"starter\": \"nilfgaard\", \"collection\": [], \"decks\": {\"selected\": 0, \"list\": []}, \"freePlay\": {\"selected\": 0, \"list\": []}}",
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
