package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.CardEffects;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/// Writes drafted entries into an entries' directory (ADR 0140): each as `<card>.json`, never over a
/// file that is there, and lists the new files in the directory's [CardEffects#INDEX] when it has
/// one, keeping its comments and the files sorted.
public final class DraftWriter {

    private DraftWriter() {
    }

    /// Writes `drafts` into `directory`; the drafts written, without those whose file was there.
    public static List<EntryDraft> write(Path directory, Collection<EntryDraft> drafts) throws IOException {
        var written = new ArrayList<EntryDraft>();
        for (var draft : drafts) {
            var file = directory.resolve(draft.file());
            if (!Files.exists(file)) {
                Files.writeString(file, draft.json(), StandardCharsets.UTF_8);
                written.add(draft);
            }
        }
        var index = directory.resolve(CardEffects.INDEX);
        if (Files.exists(index) && !written.isEmpty()) {
            var comments = new ArrayList<String>();
            var files = new TreeSet<String>();
            for (var line : Files.readAllLines(index, StandardCharsets.UTF_8)) {
                if (line.strip().startsWith("#")) {
                    comments.add(line);
                } else if (!line.isBlank()) {
                    files.add(line.strip());
                }
            }
            written.forEach(draft -> files.add(draft.file()));
            var lines = new ArrayList<>(comments);
            lines.addAll(files);
            Files.write(index, lines, StandardCharsets.UTF_8);
        }
        return List.copyOf(written);
    }
}
