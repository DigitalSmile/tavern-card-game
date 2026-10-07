package io.github.digitalsmile.gwent.roster.character;

import java.util.Arrays;
import java.util.Locale;

/// What a Character records about a player after a Match and reads before the next (game-flow 2.4):
/// the keys of its Dossier. Slice 3 records them (ADR 0098).
public enum MemoryKey {
    /// The player's deck list.
    DECKLIST,
    /// Hand size when the player passes, per round.
    PASS_POINT,
    /// How deep the player bleeds a round.
    BLEED_RATE,
    /// The largest single-turn swing.
    MAX_BURST,
    /// The row the player prefers.
    ROW_PREFERENCE,
    /// The player's cards that scored most.
    ENGINE_LIST,
    /// Whether the player held removal for a finisher.
    ANSWER_KEPT,
    /// What the player mulligans.
    MULLIGAN_PATTERN,
    /// Which traps the player sets off.
    TRAP_TRIGGERS;

    /// Game-flow's word: `pass-point`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static MemoryKey parse(String word) {
        return Arrays.stream(values()).filter(key -> key.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Memory key " + word));
    }
}
