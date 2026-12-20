package io.github.digitalsmile.tavern.tools.cardimport;

import io.github.digitalsmile.tavern.cards.fixture.FixtureDump;
import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.script.AbilityScripts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardImportTest {

    @Test
    void keywordsCountCardsPerKeywordMostFrequentFirst() {
        var pool = CardPool.from(FixtureDump.read(), AbilityScripts.NONE);

        var keywords = CardImport.keywords(pool.entries().toList());

        assertEquals(List.of("deploy", "order"), List.copyOf(keywords.keySet()));
        assertEquals(2, keywords.get("deploy"));
        assertEquals(2, keywords.get("order"));
    }

    @Test
    void runReportsThePoolItsExclusionsAndTheCoverage() throws Exception {
        var log = new ByteArrayOutputStream();

        var exit = new CardImport(new CardImportConfig(FixtureDump.path()), new PrintStream(log, true, StandardCharsets.UTF_8)).run();

        assertEquals(0, exit);
        var report = log.toString(StandardCharsets.UTF_8);
        assertTrue(report.contains("Read 4 cards from dump 14.4.0; excluded"), report);
        assertTrue(report.contains("faction Syndicate"), report);
        assertTrue(report.contains("deploy"), report);
        assertTrue(report.contains("Coverage (implemented / collectible pool)"), report);
    }

    @Test
    void theDataOptionNamesTheDump() {
        assertEquals(Path.of("d.json"), CardImportConfig.fromArgs(List.of("--data", "d.json")).data());
    }
}
