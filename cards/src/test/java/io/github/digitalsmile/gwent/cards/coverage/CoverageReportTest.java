package io.github.digitalsmile.gwent.cards.coverage;

import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.script.AbilityScripts;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageReportTest {

    @Test
    void countsImplementedPerFactionAndBlockingKeywords() {
        var pool = CardPool.parse(JsonReader.parse("""
                {"schema": 1, "cards": [
                  %s, %s, %s
                ]}
                """.formatted(
                card(1, "NILFGAARD", List.of("deploy", "order"), true),
                card(2, "NILFGAARD", List.of("deploy"), true),
                card(3, "NILFGAARD", List.of(), false))).asObject(), AbilityScripts.NONE);

        var report = CoverageReport.of(pool);

        assertEquals(1, report.implemented().get(Faction.NILFGAARD));
        assertEquals(3, report.total().get(Faction.NILFGAARD));
        assertEquals(List.of("deploy", "order"), List.copyOf(report.blockingKeywords().keySet()));
        assertEquals(2, report.blockingKeywords().get("deploy"));
        assertTrue(report.render().contains("NILFGAARD"));
    }

    private static String card(int id, String faction, List<String> keywords, boolean hasAbility) {
        var json = keywords.stream().map(k -> "\"" + k + "\"").collect(Collectors.joining(", ", "[", "]"));
        return """
                {"id": %d, "faction": "%s", "type": "UNIT", "color": "BRONZE", "rarity": "COMMON", "power": 1,
                 "armor": 0, "provision": 4, "artId": %d, "keywords": %s, "hasAbility": %b}
                """.formatted(id, faction, id, json, hasAbility);
    }
}
