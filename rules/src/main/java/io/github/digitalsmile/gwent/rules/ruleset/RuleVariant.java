package io.github.digitalsmile.gwent.rules.ruleset;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/// Rule details where the client research of 2026-10-05 found evidence against the engine's
/// behaviour, but not strong enough evidence to change it (docs/rules.md D10–D18, ADR 0036). Each
/// one is off in [RuleSet#STANDARD]; a [RuleSet] with the variant switches to the behaviour the
/// evidence suggests.
public enum RuleVariant {

    /// D10 (community): a passed player keeps getting automatic turns while the opponent plays, with
    /// their turn start (cooldowns, row effects, start abilities) and turn end (Timers,
    /// Vitality/Bleeding, Patience, end abilities) but no actions; none after the second pass.
    PASSED_PLAYER_TURNS,

    /// D11 (community): no pass once an Order or the leader ability was used this turn, as long as a
    /// card can still be played.
    NO_PASS_AFTER_ACTION,

    /// D12 (community): "whenever" reactions (and Graces) wait until the ability whose effect
    /// caused them has resolved completely, instead of following each of its effects.
    REACTIONS_AFTER_ABILITY,

    /// D13 (fan site): each Shupe form offers 3 of its 5 abilities, drawn at random.
    SHUPE_THREE_OF_FIVE,

    /// D14 (beta rule): single-target "highest / lowest" picks break ties at random with the match
    /// PRNG instead of taking the first in board order.
    RANDOM_TIES,

    /// D15 (inference): Bleeding and Vitality count as statuses for every card that counts or moves
    /// statuses.
    BLEEDING_AND_VITALITY_ARE_STATUSES,

    /// D16 (no source): "half" rounds up instead of down.
    HALVES_ROUND_UP,

    /// D17 (indirect, patch 10.9): "at the end of the round" abilities also run for Locked units.
    LOCKED_ROUND_END,

    /// D18 (patch 10.11): looking at deck units skips those with a printed Immunity (Spotter).
    IMMUNITY_IN_DECK;

    /// The command-line name: lower case with dashes (`random-ties`).
    public String label() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// Variants from a command-line list: `none`, `all`, or labels separated by commas
    /// (`random-ties,halves-round-up`).
    ///
    /// @throws IllegalArgumentException for an unknown label
    public static Set<RuleVariant> parseList(String text) {
        var trimmed = text.strip().toLowerCase(Locale.ROOT);
        if (trimmed.equals("none") || trimmed.isEmpty()) {
            return Set.of();
        }
        if (trimmed.equals("all")) {
            return EnumSet.allOf(RuleVariant.class);
        }
        var variants = EnumSet.noneOf(RuleVariant.class);
        for (var label : trimmed.split(",")) {
            variants.add(Arrays.stream(values()).filter(v -> v.label().equals(label.strip())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("unknown rule variant '" + label.strip()
                            + "'; known: none, all, " + Arrays.stream(values()).map(RuleVariant::label).toList())));
        }
        return variants;
    }
}
