package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/// What `calibrate check` finds in an installed calibration (game-flow 2.5, ADR 0107, ADR 0208): the M10 exit
/// criterion. Every Character is measured, at [#MIN_MATCHES] games a pair or more, inside its Tier's band
/// ([StrengthTier#outside(double)]), and every deck has a strength and its cards' ratings.
///
/// @param unmeasured the Characters with no Elo
/// @param outside    the Characters outside their band: id, Tier, Elo and the distance to the band
/// @param decks      the decks without a strength or without card ratings
/// @param matches    the games each pair of Characters played
public record CalibrationCheck(List<String> unmeasured, List<String> outside, List<String> decks, int matches) {

    /// The fewest games a pair the exit criterion takes.
    public static final int MIN_MATCHES = 40;

    public CalibrationCheck {
        unmeasured = List.copyOf(unmeasured);
        outside = List.copyOf(outside);
        decks = List.copyOf(decks);
    }

    /// `calibration` checked against `characters` and the decks of ids `decks`.
    public static CalibrationCheck of(Calibration calibration, List<CharacterProfile> characters, List<String> decks) {
        var unmeasured = new ArrayList<String>();
        var outside = new ArrayList<String>();
        for (var character : characters) {
            var elo = calibration.elo(character.id());
            if (elo.isEmpty()) {
                unmeasured.add(character.id());
                continue;
            }
            double off = character.tier().outside(elo.getAsInt());
            if (off > 0) {
                outside.add(String.format(Locale.ROOT, "%s %s at %d, %.0f outside", character.id(), character.tier(),
                        elo.getAsInt(), off));
            }
        }
        var lacking = decks.stream()
                .filter(id -> calibration.deck(id).isEmpty() || calibration.cards(id).isEmpty()).toList();
        return new CalibrationCheck(unmeasured, outside, lacking, calibration.matches());
    }

    /// Whether the calibration meets the exit criterion.
    public boolean passed() {
        return unmeasured.isEmpty() && outside.isEmpty() && decks.isEmpty() && matches >= MIN_MATCHES;
    }

    /// The report, a line per finding, the verdict last.
    public List<String> lines() {
        var lines = new ArrayList<String>();
        unmeasured.forEach(id -> lines.add("not measured: " + id));
        outside.forEach(found -> lines.add("outside its band: " + found));
        decks.forEach(id -> lines.add("no strength or card ratings: " + id));
        if (matches < MIN_MATCHES) {
            lines.add("games per pair: " + matches + ", fewer than " + MIN_MATCHES);
        }
        lines.add(passed() ? "the calibration meets the exit criterion"
                : "the calibration misses the exit criterion");
        return lines;
    }
}
