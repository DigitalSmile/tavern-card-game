package io.github.digitalsmile.tavern.render.vfx.card;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// A card's effect entry (ADR 0070; design system 6.5, `vfx/cards/<cardId>`): its moments.
///
/// @param card    the dump's card id
/// @param name    the card's name, for whoever reads the file
/// @param moments its moments' entries
public record CardEntry(int card, String name, Map<CardMoment, MomentEntry> moments) {

    public CardEntry {
        Objects.requireNonNull(name, "name");
        var copy = new EnumMap<CardMoment, MomentEntry>(CardMoment.class);
        copy.putAll(moments);
        moments = Map.copyOf(copy);
        if (moments.isEmpty()) {
            throw new IllegalArgumentException("card " + card + " has no moment");
        }
    }

    /// The entry of `moment`, if the card has one.
    public Optional<MomentEntry> moment(CardMoment moment) {
        return Optional.ofNullable(moments.get(moment));
    }
}
