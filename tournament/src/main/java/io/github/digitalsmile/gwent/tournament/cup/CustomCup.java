package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A custom Cup as the setup page edits it (game-flow 7.3: "field of 4, 8 or 16; opponents hand-picked,
/// filled by Tier range and faction, or random; Bracket knockout or league (league up to 8); Series Bo1, Bo3
/// or Bo5 Conquest with Lineup size and Bans to match", ADR 0177). A value: each change returns the next
/// one, kept valid, so the page can offer only what fits. The Lineup is the decks the Series needs left
/// after the Bans: a best of `length` leaves `(length + 1) / 2`, so the Lineup is that and the Bans.
///
/// The opponents' Tier range and faction, and the Characters picked, are kept while another kind of
/// opponents is chosen, so switching back finds them as they were.
///
/// @param field     the entrants, the player included: 4, 8 or 16
/// @param opponents who the other entrants are
/// @param tiers     the Tiers they are drawn from, by Tier
/// @param faction   their faction, by Tier; empty for any
/// @param picked    the Characters hand-picked, at most `field - 1`, in the order they were picked
/// @param bracket   knockout or league; a league is at most 8
/// @param length    the Matches a Series is the best of: 1, 3 or 5
/// @param bans      the Bans each entrant makes
public record CustomCup(int field, Opponents opponents, TierRange tiers, Optional<Faction> faction,
                        List<CharacterProfile> picked, BracketKind bracket, int length, int bans) {

    /// The kinds of opponents.
    public enum Opponents {
        /// Drawn from a Tier range, of one faction or any.
        BY_TIER,
        /// Drawn from every Character.
        ANYONE,
        /// Chosen one by one.
        HAND_PICKED
    }

    /// A league of four Tavern Characters, best of one: the smallest Cup, and none of the presets.
    public static final CustomCup DEFAULT = new CustomCup(4, Opponents.BY_TIER,
            new TierRange(StrengthTier.T1, StrengthTier.T2), Optional.empty(), List.of(), BracketKind.LEAGUE, 1, 0);

    public CustomCup {
        Objects.requireNonNull(opponents, "opponents");
        Objects.requireNonNull(tiers, "tiers");
        Objects.requireNonNull(faction, "faction");
        picked = List.copyOf(picked);
        Objects.requireNonNull(bracket, "bracket");
        if (!CupRules.FIELDS.contains(field)) {
            throw new IllegalArgumentException("a field of 4, 8 or 16, not " + field);
        }
        if (bracket == BracketKind.LEAGUE && field > CupRules.MAX_LEAGUE) {
            throw new IllegalArgumentException("a league of at most " + CupRules.MAX_LEAGUE + ", not " + field);
        }
        if (picked.size() > field - 1 || picked.stream().map(CharacterProfile::id).distinct().count() < picked.size()) {
            throw new IllegalArgumentException("at most " + (field - 1) + " different Characters picked");
        }
        if (bans < 0 || bans > maxBans(length)) {
            throw new IllegalArgumentException("a best of " + length + " allows 0 to " + maxBans(length) + " Bans");
        }
    }

    /// The most Bans a best of `length` allows: the Lineup holds a deck per released faction at most.
    ///
    /// @throws IllegalArgumentException when `length` is not 1, 3 or 5
    public static int maxBans(int length) {
        if (length != 1 && length != 3 && length != 5) {
            throw new IllegalArgumentException("a Series is the best of 1, 3 or 5 Matches, not " + length);
        }
        return SeriesFormat.MAX_LINEUP - (length + 1) / 2;
    }

    /// The Cup with a field of `value`; the Characters picked beyond it are let go.
    public CustomCup withField(int value) {
        var kept = picked.subList(0, Math.min(picked.size(), Math.max(0, value - 1)));
        return new CustomCup(value, opponents, tiers, faction, kept, bracket, length, bans);
    }

    public CustomCup withOpponents(Opponents value) {
        return new CustomCup(field, value, tiers, faction, picked, bracket, length, bans);
    }

    /// The Cup drawing from `value` up; the range's top rises to it when it was below.
    public CustomCup withLowest(StrengthTier value) {
        var high = tiers.high().compareTo(value) < 0 ? value : tiers.high();
        return new CustomCup(field, opponents, new TierRange(value, high), faction, picked, bracket, length, bans);
    }

    /// The Cup drawing up to `value`; the range's bottom falls to it when it was above.
    public CustomCup withHighest(StrengthTier value) {
        var low = tiers.low().compareTo(value) > 0 ? value : tiers.low();
        return new CustomCup(field, opponents, new TierRange(low, value), faction, picked, bracket, length, bans);
    }

    public CustomCup withFaction(Optional<Faction> value) {
        return new CustomCup(field, opponents, tiers, value, picked, bracket, length, bans);
    }

    /// The Cup with `character` picked, or let go when it was; nothing changes when the field is full.
    public CustomCup toggle(CharacterProfile character) {
        var next = new ArrayList<>(picked);
        if (!next.removeIf(other -> other.id().equals(character.id()))) {
            if (full()) {
                return this;
            }
            next.add(character);
        }
        return new CustomCup(field, opponents, tiers, faction, next, bracket, length, bans);
    }

    public CustomCup withBracket(BracketKind value) {
        return new CustomCup(field, opponents, tiers, faction, picked, value, length, bans);
    }

    /// The Cup's Series the best of `value`; the Bans are cut to what it allows.
    public CustomCup withLength(int value) {
        return new CustomCup(field, opponents, tiers, faction, picked, bracket, value, Math.min(bans, maxBans(value)));
    }

    public CustomCup withBans(int value) {
        return new CustomCup(field, opponents, tiers, faction, picked, bracket, length, value);
    }

    /// Whether as many Characters are picked as the field holds besides the player.
    public boolean full() {
        return picked.size() == field - 1;
    }

    /// Every Series of the Cup.
    public SeriesFormat format() {
        int wins = (length + 1) / 2;
        return new SeriesFormat(length, wins + bans, bans);
    }

    /// Who the other entrants are.
    public FieldRule rule() {
        return switch (opponents) {
            case BY_TIER -> new FieldRule.ByTier(tiers, faction);
            case ANYONE -> new FieldRule.Anyone();
            case HAND_PICKED -> new FieldRule.HandPicked(picked);
        };
    }

    /// How many Characters of `roster` the Cup can draw its field from; for a hand-picked field, those picked.
    public int candidates(Roster roster) {
        return (int) Field.candidates(rule(), roster).stream().map(CharacterProfile::id).distinct().count();
    }

    /// Whether the Cup can be entered: enough Characters fit, or as many as the field holds are picked.
    public boolean ready(Roster roster) {
        return opponents == Opponents.HAND_PICKED ? full() : candidates(roster) >= field - 1;
    }

    /// The Cup's rules.
    ///
    /// @throws IllegalArgumentException when a hand-picked field is not full
    public CupRules rules() {
        return new CupRules(field, rule(), bracket, format());
    }
}
