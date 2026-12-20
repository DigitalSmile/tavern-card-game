package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.faces.premium.PremiumCatalog;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumCoverageTest {

    private static CardDef card(int id, Faction faction) {
        return new CardDef(id, faction, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 3, 0, 4, List.of(), Set.of(),
                id, true, true);
    }

    /// A manifest entry of `id` with both streams and their posters; a placeholder art when asked.
    private static String entry(int id, boolean placeholder) {
        return """
                "%d": {"artId": %d, "streams": {
                  "board": {"file": "%d-board.webm", "codec": "vp9", "width": 270, "height": 388, "audio": false,
                            "poster": "posters/%d-board.jpg"},
                  "inspect": {"file": "%d-inspect.webm", "codec": "av1", "width": 558, "height": 800, "audio": true,
                              "poster": "posters/%d-inspect.jpg"}}%s}
                """.formatted(id, id, id, id, id, id, placeholder ? ", \"placeholderArt\": true" : "");
    }

    private static void files(Path bake, int id) throws IOException {
        Files.createDirectories(bake.resolve("posters"));
        for (var name : List.of(id + "-board.webm", id + "-inspect.webm", "posters/" + id + "-board.jpg",
                "posters/" + id + "-inspect.jpg")) {
            Files.writeString(bake.resolve(name), "x");
        }
    }

    @Test
    void eachCardIsBakedWithoutAVideoOrStillToDo(@TempDir Path bake) throws IOException {
        files(bake, 1);
        files(bake, 2);
        files(bake, 3);
        Files.delete(bake.resolve("posters/3-inspect.jpg"));
        var catalog = PremiumCatalog.of(JsonReader.parse("""
                {"schema": 2, "profiles": [], "cards": {%s, %s, %s,
                 "5": {"artId": 5, "error": "ffmpeg exited with 1"}}}
                """.formatted(entry(1, false), entry(2, true), entry(3, false))).asObject());
        var index = new PremiumIndex(Set.of(1, 2, 3, 4, 5, 6), Set.of(1, 2, 3, 5, 6));
        var cards = List.of(card(1, Faction.MONSTERS), card(2, Faction.MONSTERS), card(3, Faction.SKELLIGE),
                card(4, Faction.SKELLIGE), card(5, Faction.SCOIATAEL), card(6, Faction.SCOIATAEL),
                card(7, Faction.NEUTRAL));

        var coverage = PremiumCoverage.of(cards, id -> "Card " + id, index, catalog, bake);

        assertEquals(List.of(PremiumState.BAKED, PremiumState.BAKED, PremiumState.INCOMPLETE, PremiumState.NO_VIDEO,
                        PremiumState.NOT_BAKED, PremiumState.NOT_BAKED, PremiumState.NOT_GRABBED),
                coverage.rows().stream().map(CardPremium::state).toList());
        assertEquals(List.of("posters/3-inspect.jpg"), coverage.rows().get(2).missing());
        assertEquals(List.of(2), coverage.placeholders().stream().map(CardPremium::card).toList());
        assertEquals(List.of(3, 5, 6, 7), coverage.todo().stream().map(CardPremium::card).toList());
        assertEquals(Map.of(Faction.MONSTERS, 2L), coverage.count(PremiumState.BAKED));
        assertEquals(Map.of(Faction.MONSTERS, 2L, Faction.SKELLIGE, 2L, Faction.SCOIATAEL, 2L, Faction.NEUTRAL, 1L),
                coverage.count());
        assertEquals("4 Card 4", coverage.of(PremiumState.NO_VIDEO).getFirst().line());
    }

    @Test
    void aStreamTheManifestLacksIsMissing(@TempDir Path bake) throws IOException {
        files(bake, 8);
        var catalog = PremiumCatalog.of(JsonReader.parse("""
                {"schema": 2, "profiles": [], "cards": {"8": {"artId": 8, "streams": {
                  "board": {"file": "8-board.webm", "codec": "vp9", "width": 270, "height": 388, "audio": false}}}}}
                """).asObject());

        var row = PremiumCoverage.of(List.of(card(8, Faction.NILFGAARD)), _ -> "Eight",
                new PremiumIndex(Set.of(8), Set.of(8)), catalog, bake).rows().getFirst();

        assertEquals(PremiumState.INCOMPLETE, row.state());
        assertEquals(List.of("board poster", "inspect stream"), row.missing());
    }

    @Test
    void theIndexKnowsWhichCardsHaveAVideo(@TempDir Path dump) throws IOException {
        Files.writeString(dump.resolve("index.json"), """
                {"schema": 1, "cards": {
                  "10": {"artId": 1, "premium": {"available": true, "files": {"mp4": "premium/10.mp4"}}},
                  "11": {"artId": 2, "premium": {"available": false, "files": {}}},
                  "12": {"artId": 3}}}
                """);

        var index = PremiumIndex.read(dump);

        assertEquals(Set.of(10, 11, 12), index.cards());
        assertEquals(Set.of(10), index.videos());
        assertThrows(NoSuchFileException.class, () -> PremiumIndex.read(dump.resolve("none")));
        assertThrows(IllegalArgumentException.class, () -> new PremiumIndex(Set.of(1), Set.of(2)));
    }

    @Test
    void onlyCardsStillToGrabOrBakeAreToDo() {
        for (var state : PremiumState.values()) {
            assertEquals(state != PremiumState.BAKED && state != PremiumState.NO_VIDEO, state.todo(), state.name());
            assertFalse(state.words().isBlank());
        }
        assertTrue(PremiumState.INCOMPLETE.todo());
    }
}
