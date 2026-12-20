package io.github.digitalsmile.tavern.cards.coverage;

import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageReportTest {

    @Test
    void countsImplementedPerFactionAndBlockingKeywords() {
        var pool = CardPool.of(List.of(
                card(1, List.of("deploy", "order"), false, false),
                card(2, List.of("deploy"), false, false),
                card(3, List.of(), true, false),
                card(4, List.of("spawn"), false, true)));

        var report = CoverageReport.of(pool);

        assertEquals(1, report.implemented().get(Faction.NILFGAARD));
        assertEquals(3, report.total().get(Faction.NILFGAARD), "tokens don't count");
        assertEquals(List.of("deploy", "order"), List.copyOf(report.blockingKeywords().keySet()));
        assertEquals(2, report.blockingKeywords().get("deploy"));
        assertTrue(report.render().contains("NILFGAARD"));
    }

    private static PoolEntry card(int id, List<String> keywords, boolean implemented, boolean token) {
        var def = new CardDef(id, Faction.NILFGAARD, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 1, 0, 4, List.of(),
                new LinkedHashSet<>(keywords), id, false, implemented);
        return new PoolEntry(def, "BaseSet", token, !keywords.isEmpty(), 0, List.of());
    }
}
