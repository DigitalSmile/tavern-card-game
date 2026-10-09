package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.belief.BeliefFlaw;
import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.character.rule.NoLeaderBefore;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtLead;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.Conduct;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterFileTest {

    private static final String FILE = """
            {"id": "tester", "origin": "B&W", "tier": "T3", "deck": "ng-soldiers",
             "name": {"en": "Tester", "ru": "Тестер"}, "title": {"en": "officer"},
             "values": {"tempo": 1.4, "risk": -0.5},
             "signature": [{"text": {"en": "Banks a lead"}, "rule": "pass-at-lead", "round": 1, "lead": 12},
                           {"text": {"en": "Thinks ahead"}}],
             "flaws": [{"text": {"en": "Sees no hazard"}, "mask": ["hazard", "cards"], "belief": ["paranoid"]}],
             "memory": ["max-burst", "pass-point"], "budget": {"iterations": 600, "depth": 3, "slip": 0.2}}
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
        assertEquals(Set.of(BeliefFlaw.PARANOID), character.flaws().getFirst().belief());
        assertEquals(List.of(MemoryKey.MAX_BURST, MemoryKey.PASS_POINT), character.memory());
        assertEquals(List.of(new PassAtLead(1, 12)), character.persona().filters());
        var t3 = StrengthTier.T3.budget();
        assertEquals(new Budget(600, t3.noise(), t3.prior(), 3, 0.2, 0, t3.timeCap()), character.budget(),
                "the rest is the Tier's");
        assertEquals(Optional.of(character.budget()), character.persona().budget());
        assertEquals(character.deck().prior(), character.persona().prior());
    }

    @Test
    void withoutABudgetTheTiersIsTaken() {
        assertEquals(StrengthTier.T3.budget(), read(FILE.replace(", \"budget\": {\"iterations\": 600, \"depth\": 3, \"slip\": 0.2}", ""))
                .budget());
    }

    @Test
    void theLeaderRuleMayGiveWay() {
        var character = read(FILE.replace("\"rule\": \"pass-at-lead\", \"round\": 1, \"lead\": 12",
                "\"rule\": \"no-leader-before\", \"round\": 3, \"unless-losing\": true"));
        assertEquals(Optional.of(new NoLeaderBefore(3, true)), character.signature().getFirst().rule());
    }

    @Test
    void aFlawMayMoveRiskAndNoiseAndASignatureMayPutUnitsFirst() {
        var character = read(FILE.replace("\"mask\": [\"hazard\", \"cards\"], \"belief\": [\"paranoid\"]",
                "\"mask\": [\"hazard-halved\"], \"belief\": [\"frozen\"], \"hunger\": 0.3, \"gamble\": 0.2, \"noise\": 2")
                .replace("\"rule\": \"pass-at-lead\", \"round\": 1, \"lead\": 12", "\"rule\": \"units-first\", \"points\": 2"));
        var flaw = character.flaws().getFirst();
        assertEquals(Set.of(Mask.HAZARD_HALVED), flaw.masked());
        assertEquals(Set.of(BeliefFlaw.FROZEN), flaw.belief());
        assertEquals(Conduct.PLAIN.withHunger(0.3).withGamble(0.2), flaw.conduct());
        assertEquals(2, flaw.noise());
        assertTrue(flaw.played());
        assertEquals(Optional.of(Conduct.PLAIN.withUnitsFirst(2)), character.signature().getFirst().conduct());
        assertEquals(Conduct.PLAIN.withUnitsFirst(2).withHunger(0.3).withGamble(0.2), character.persona().conduct());
        assertEquals(character.budget().noise() * 2, character.persona().budget().orElseThrow().noise(), 1e-9,
                "the Flaw's noise on the Budget's");
        assertEquals(character.budget().noise() * 2, character.thinking().noise(), 1e-9);
        assertThrows(JsonException.class, () -> read(FILE.replace("\"belief\": [\"paranoid\"]",
                "\"belief\": [\"paranoid\"], \"noise\": 0.5")), "noise never falls");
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
                FILE.replace("\"paranoid\"", "\"gullible\""),
                FILE.replace("\"max-burst\"", "\"pass-point\""),
                FILE.replace("\"max-burst\"", "\"luck\""),
                FILE.replace("\"depth\": 3", "\"depth\": 0"),
                FILE.replace("\"depth\"", "\"width\""),
                FILE.replace("{\"text\": {\"en\": \"Thinks ahead\"}}",
                        "{\"text\": {\"en\": \"A\"}}, {\"text\": {\"en\": \"B\"}}"),
                FILE.replace("[{\"text\": {\"en\": \"Sees no hazard\"}, \"mask\": [\"hazard\", \"cards\"], \"belief\": [\"paranoid\"]}]",
                        "[]"),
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

    @Test
    void theTiersThinkHarderUpTheLadder() {
        // game-flow 2.3's starting values, each Tier above the one below
        assertEquals(new Budget(150, 3.0, 0.9).capped(Duration.ofMillis(1500)), StrengthTier.T1.budget());
        var tiers = StrengthTier.values();
        for (int i = 1; i < tiers.length; i++) {
            var lower = tiers[i - 1].budget();
            var higher = tiers[i].budget();
            assertTrue(higher.iterations() > lower.iterations(), tiers[i].name());
            assertTrue(higher.noise() <= lower.noise() && higher.prior() <= lower.prior(), tiers[i].name());
            assertTrue(higher.depth() >= lower.depth(), tiers[i].name());
        }
        assertEquals(Optional.of(Duration.ofMillis(1500)), StrengthTier.T3.budget().timeCap());
        assertEquals(Optional.of(Duration.ofSeconds(3)), StrengthTier.T4.budget().timeCap());
        assertEquals(150, StrengthTier.T1.budget().iterations());
        assertEquals(15_000, StrengthTier.T4.budget().iterations());
    }
}
