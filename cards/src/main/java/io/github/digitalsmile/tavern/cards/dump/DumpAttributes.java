package io.github.digitalsmile.tavern.cards.dump;

import java.util.List;

/// The `attributes` block of a dump record, with values as the dump spells them
/// (`"Northern Realms"`, `"Monster"`, `"Ability"` for leader abilities, …).
///
/// @param related card ids the card can create or refers to
public record DumpAttributes(
        String set,
        String type,
        String color,
        String rarity,
        String faction,
        String factionSecondary,
        int power,
        int armor,
        int provision,
        int reach,
        String artist,
        List<Integer> related) {

    public DumpAttributes {
        related = List.copyOf(related);
    }
}
