package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.render.vfx.card.CardEffects;
import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import io.github.digitalsmile.gwent.render.vfx.card.EntryCodec;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DraftWriterTest {

    private static EntryDraft draft(int card) {
        return new EntryDraft(card, "Card " + card, Map.of(CardMoment.DEPLOY, Optional.of(Motif.STRIKE)), Scale.BRONZE,
                Palette.of(Faction.SKELLIGE));
    }

    @Test
    void draftsAreWrittenBesideTheEntriesNeverOverThemAndListedInTheIndex(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("200002.json"), "kept");
        Files.writeString(dir.resolve(CardEffects.INDEX), "# entries\n200002.json\n300000.json\n");
        var written = DraftWriter.write(dir, List.of(draft(200002), draft(200003), draft(100001)));
        assertEquals(List.of(200003, 100001), written.stream().map(EntryDraft::card).toList());
        assertEquals("kept", Files.readString(dir.resolve("200002.json")));
        assertEquals(List.of("# entries", "100001.json", "200002.json", "200003.json", "300000.json"),
                Files.readAllLines(dir.resolve(CardEffects.INDEX)));
        for (var card : List.of(200003, 100001)) {
            assertEquals(card, EntryCodec.read(JsonReader.parse(Files.readString(dir.resolve(card + ".json"))).asObject()).card());
        }
    }

    @Test
    void aDirectoryWithoutAnIndexGetsNone(@TempDir Path dir) throws IOException {
        DraftWriter.write(dir, List.of(draft(1)));
        assertEquals(List.of(dir.resolve("1.json")), Files.list(dir).toList());
    }
}
