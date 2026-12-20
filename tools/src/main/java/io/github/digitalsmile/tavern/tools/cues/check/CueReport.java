package io.github.digitalsmile.tavern.tools.cues.check;

import io.github.digitalsmile.tavern.audio.cue.Bus;

import java.util.List;
import java.util.SortedMap;

/// What `tavern-tools cues` found in a cue map. The first four lists are errors: the map and the
/// game disagree, or the map names files the pack lacks. The rest is the state of a draft: slots
/// without files, slots with fewer files than the design asks for, pack files nothing uses.
///
/// @param absent         cue ids the game plays that the map lacks
/// @param unknown        map entries the game never plays
/// @param wrongBus       map entries on another bus than the game expects
/// @param missingFiles   files the map names that the pack lacks, by cue id
/// @param unmapped       cue ids without a file
/// @param fewVariants    cue ids with fewer files than variants asked for, with the file count
/// @param unusedFiles    audio files in the pack no cue names
/// @param packFound      whether the pack directory exists
public record CueReport(List<String> absent, List<String> unknown, SortedMap<String, Bus> wrongBus,
                        SortedMap<String, List<String>> missingFiles, List<String> unmapped,
                        SortedMap<String, Integer> fewVariants, List<String> unusedFiles, boolean packFound) {

    public CueReport {
        absent = List.copyOf(absent);
        unknown = List.copyOf(unknown);
        unmapped = List.copyOf(unmapped);
        unusedFiles = List.copyOf(unusedFiles);
    }

    /// Whether the map disagrees with the game or names files the pack lacks.
    public boolean hasErrors() {
        return !absent.isEmpty() || !unknown.isEmpty() || !wrongBus.isEmpty() || !missingFiles.isEmpty();
    }
}
