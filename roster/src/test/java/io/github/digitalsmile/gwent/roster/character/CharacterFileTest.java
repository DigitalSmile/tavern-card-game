package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.character.rule.NoLeaderBefore;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtLead;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CharacterFileTest {

    private static final String FILE = """
            {"id": "tester", "origin": "B&W", "tier": "T3", "deck": "ng-soldiers",
             "name": {"en": "Tester", "ru": "Тестер"}, "title": {"en": "officer"},
             "values": {"tempo": 1.4, "risk": -0.5},
             "signature": [{"text": {"en": "Banks a lead"}, "rule": "pass-at-lead", "round": 1, "lead": 12},
                           {"text": {"en": "Thinks ahead"}}],
             "flaws": [{"text": {"en": "Sees no hazard"}, "mask": ["hazard", "cards"]}],
             "memory": ["max-burst", "pass-point"]}
            """;

    private static CharacterProfile read(String json) {
        return CharacterFile.read(JsonReader.parse(json), DeckPool.standard());
    }

    @Test
    void aCharacterReadsAsWritten() {
        var character = read(FILE);
        assertEquals("tester", character.id());
        assertEquals("Тестер", character.name().in("ru"));
        assertEquals("officer", character.title().in("ru"), "English when there is no Russian");
        assertEquals(Origin.BLOOD_AND_WINE, character.origin());
        assertEquals(StrengthTier.T3, character.tier());
        assertEquals("ng-soldiers", character.deck().id());
        assertEquals(new Values(1.4, 1, 1, 1, 1, -0.5), character.values(), "Values left out are neutral");
        assertEquals(Optional.of(new PassAtLead(1, 12)), character.signature().getFirst().rule());
        assertEquals(Optional.empty(), character.signature().getLast().rule());
        assertEquals(Set.of(Mask.HAZARD, Mask.CARDS), character.flaws().getFirst().masked());
        assertEquals(List.of(MemoryKey.MAX_BURST, MemoryKey.PASS_POINT), character.memory());
        assertEquals(List.of(new PassAtLead(1, 12)), character.persona().filters());
    }

    @Test
    void theLeaderRuleMayGiveWay() {
        var character = read(FILE.replace("\"rule\": \"pass-at-lead\", \"round\": 1, \"lead\": 12",
                "\"rule\": \"no-leader-before\", \"round\": 3, \"unless-losing\": true"));
        assertEquals(Optional.of(new NoLeaderBefore(3, true)), character.signature().getFirst().rule());
    }

    @Test
    void aBrokenFileIsRefused() {
        for (var broken : List.of(
                FILE.replace("ng-soldiers", "ng-nothing"),
                FILE.replace("pass-at-lead", "win-always"),
                FILE.replace("\"tempo\"", "\"luck\""),
                FILE.replace("\"tempo\": 1.4", "\"tempo\": 4"),
                FILE.replace("\"T3\"", "\"T9\""),
                FILE.replace("\"B&W\"", "\"W4\""),
                FILE.replace("\"hazard\", \"cards\"", "\"answers\""),
                FILE.replace("\"max-burst\"", "\"pass-point\""),
                FILE.replace("\"max-burst\"", "\"luck\""),
                FILE.replace("{\"text\": {\"en\": \"Thinks ahead\"}}",
                        "{\"text\": {\"en\": \"A\"}}, {\"text\": {\"en\": \"B\"}}"),
                FILE.replace("[{\"text\": {\"en\": \"Sees no hazard\"}, \"mask\": [\"hazard\", \"cards\"]}]", "[]"),
                FILE.replace("{\"en\": \"Tester\", \"ru\": \"Тестер\"}", "{\"ru\": \"Тестер\"}"))) {
            assertThrows(JsonException.class, () -> read(broken), broken);
        }
    }

    @ParameterizedTest
    @EnumSource(MemoryKey.class)
    void aMemoryKeyReadsBackFromItsWord(MemoryKey key) {
        assertEquals(key, MemoryKey.parse(key.word()));
    }

    @ParameterizedTest
    @EnumSource(Origin.class)
    void anOriginReadsBackFromItsCode(Origin origin) {
        assertEquals(origin, Origin.parse(origin.code()));
    }

    @ParameterizedTest
    @EnumSource(StrengthTier.class)
    void aTierReadsBackFromItsName(StrengthTier tier) {
        assertEquals(tier, StrengthTier.parse(tier.name()));
        assertEquals(tier.ordinal() + 1, tier.number());
    }
}
