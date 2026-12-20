package io.github.digitalsmile.tavern.render.card;

import java.util.Set;

/// The statuses a card on the board shows on its surface (ADR 0068; design system 6.3), as the
/// scene knows them: `:render` sees view data, not the rules' statuses. Bleeding and Vitality show
/// on their ticks, as effects, not here.
public enum CardStatus {
    /// A thin golden barrier with fresnel (ADR 0053's ward).
    SHIELD,
    /// Chains across the card.
    LOCK,
    /// A green film with slow bubbles.
    POISON,
    /// A violet shimmer along the edge.
    VEIL,
    /// A faint purple edge.
    DOOMED,
    /// An eye on a status disc.
    SPYING,
    /// An anchor on a status disc.
    RESILIENCE;

    /// The status's bit in [#mask].
    public int bit() {
        return 1 << ordinal();
    }

    /// The bits of `statuses`.
    public static int mask(Set<CardStatus> statuses) {
        int mask = 0;
        for (var status : statuses) {
            mask |= status.bit();
        }
        return mask;
    }
}
