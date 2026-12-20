package io.github.digitalsmile.tavern.tools.cues.check;

import io.github.digitalsmile.tavern.audio.cue.Bus;
import io.github.digitalsmile.tavern.audio.cue.CueMap;
import io.github.digitalsmile.tavern.tools.cues.catalog.ExpectedCue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/// Checks a cue map against the cues the game plays and against an audio pack directory (design
/// system 8: "the baker validates it: every slot has at least one file, unused files are listed").
public final class CueCheck {

    /// File types the pack's audio comes in; other files (licences, notes) are not "unused audio".
    public static final Set<String> AUDIO_EXTENSIONS = Set.of("ogg", "opus", "wav", "flac", "mp3");

    private CueCheck() {
    }

    public static CueReport check(CueMap map, List<ExpectedCue> expected, Path pack) throws IOException {
        var byId = new LinkedHashMap<String, Bus>();
        expected.forEach(cue -> byId.put(cue.id(), cue.bus()));
        var absent = new ArrayList<String>();
        byId.keySet().stream().filter(id -> map.slot(id).isEmpty()).forEach(absent::add);

        var unknown = new ArrayList<String>();
        var wrongBus = new TreeMap<String, Bus>();
        var missingFiles = new TreeMap<String, List<String>>();
        var unmapped = new ArrayList<String>();
        var fewVariants = new TreeMap<String, Integer>();
        var used = new HashSet<String>();
        boolean packFound = Files.isDirectory(pack);
        for (var slot : map.slots()) {
            var bus = byId.get(slot.id());
            if (bus == null) {
                unknown.add(slot.id());
            } else if (bus != slot.bus()) {
                wrongBus.put(slot.id(), slot.bus());
            }
            if (!slot.mapped()) {
                unmapped.add(slot.id());
            } else if (slot.files().size() < slot.variants()) {
                fewVariants.put(slot.id(), slot.files().size());
            }
            var missing = slot.files().stream().filter(f -> !Files.isRegularFile(pack.resolve(f))).toList();
            if (!missing.isEmpty()) {
                missingFiles.put(slot.id(), missing);
            }
            used.addAll(slot.files());
        }
        var unused = packFound ? audioFiles(pack).stream().filter(f -> !used.contains(f)).toList() : List.<String>of();
        return new CueReport(absent, unknown, wrongBus, missingFiles, unmapped, fewVariants, unused, packFound);
    }

    /// The audio files below `pack`, relative and `/`-separated, sorted.
    static List<String> audioFiles(Path pack) throws IOException {
        try (Stream<Path> files = Files.walk(pack)) {
            return files.filter(Files::isRegularFile)
                    .filter(f -> AUDIO_EXTENSIONS.contains(extension(f)))
                    .map(f -> pack.relativize(f).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        }
    }

    private static String extension(Path file) {
        var name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
