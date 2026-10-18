package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/// Game-flow 7.3's preset Cups. Masters, which game-flow offers once four factions are released, is
/// offered: five are (ADR 0116, ADR 0167).
public enum CupPreset {
    /// 8, T1–T2, knockout, Bo1, one deck.
    TAVERN_CUP(new CupRules(8, new FieldRule.ByTier(new TierRange(StrengthTier.T1, StrengthTier.T2)),
            BracketKind.KNOCKOUT, SeriesFormat.BO1)),
    /// 8, T2–T3, knockout, Bo3 Conquest, two decks, no Ban.
    HIGH_STAKES(new CupRules(8, new FieldRule.ByTier(new TierRange(StrengthTier.T2, StrengthTier.T3)),
            BracketKind.KNOCKOUT, SeriesFormat.BO3)),
    /// 16, T3–T4, knockout, Bo5 Conquest, four decks, one Ban.
    MASTERS(new CupRules(16, new FieldRule.ByTier(new TierRange(StrengthTier.T3, StrengthTier.T4)),
            BracketKind.KNOCKOUT, SeriesFormat.BO5));

    private final CupRules rules;

    CupPreset(CupRules rules) {
        this.rules = rules;
    }

    public CupRules rules() {
        return rules;
    }

    /// The word the Record keeps a finished Cup by (ADR 0173): `TAVERN_CUP` → `tavern-cup`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The preset whose rules are `rules`; empty for a custom Cup.
    public static Optional<CupPreset> of(CupRules rules) {
        return Arrays.stream(values()).filter(preset -> preset.rules.equals(rules)).findFirst();
    }

    /// The preset of `word`, if there is one.
    public static Optional<CupPreset> parse(String word) {
        return Arrays.stream(values()).filter(preset -> preset.word().equals(word)).findFirst();
    }
}
