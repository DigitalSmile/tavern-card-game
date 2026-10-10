package io.github.digitalsmile.gwent.app.tournament;

import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.profile.record.RunCup;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;

import java.util.Optional;

/// How the Tournament's pages name things (ADR 0169): entrants, Cups and their rules.
public final class TournamentTexts {

    private TournamentTexts() {
    }

    /// `entrant`'s name: "You", or the Character's.
    static String name(Entrant entrant, Texts texts) {
        return switch (entrant) {
            case Entrant.Player() -> texts.get(Msg.PLAYER_NAME);
            case Entrant.Seated(var character) -> character.name().in(texts.language().code());
        };
    }

    /// The name of the entrant `id` of a Cup's standings: "You", or the Character's; the id itself for a
    /// Character the roster no longer has.
    public static String entrant(String id, Texts texts) {
        return id.equals(Entrant.PLAYER.id()) ? texts.get(Msg.PLAYER_NAME)
                : Roster.standard().find(id).map(character -> character.name().in(texts.language().code())).orElse(id);
    }

    /// The preset's name.
    static String name(CupPreset preset, Texts texts) {
        return texts.get(switch (preset) {
            case TAVERN_CUP -> Msg.CUP_TAVERN_CUP;
            case HIGH_STAKES -> Msg.CUP_HIGH_STAKES;
            case MASTERS -> Msg.CUP_MASTERS;
        });
    }

    /// The name of a Cup of `rules`: its preset's, else the Tournament's.
    public static String name(CupRules rules, Texts texts) {
        return name(CupPreset.of(rules), texts);
    }

    /// The name of a finished Run's Cup (ADR 0173): its preset's, else the Tournament's.
    public static String name(RunCup cup, Texts texts) {
        return name(cup.preset().flatMap(CupPreset::parse), texts);
    }

    private static String name(Optional<CupPreset> preset, Texts texts) {
        return preset.map(found -> name(found, texts)).orElse(texts.get(Msg.TOURNAMENT_TITLE));
    }

    /// What `rules` are: the field, its Tiers, the bracket, the Series, and its Lineups and Bans when it
    /// has more than one deck or any Ban.
    static String rules(CupRules rules, Texts texts) {
        int low = 1;
        int high = 5;
        if (rules.rule() instanceof FieldRule.ByTier(var tiers, var _)) {
            low = tiers.low().number();
            high = tiers.high().number();
        }
        var bracket = texts.get(rules.bracket() == BracketKind.KNOCKOUT ? Msg.BRACKET_KNOCKOUT : Msg.BRACKET_LEAGUE);
        var format = rules.format();
        var text = new StringBuilder(texts.get(Msg.CUP_RULES, rules.field(), low, high, bracket, format.length()));
        if (format.lineup() > 1) {
            text.append(texts.get(Msg.CUP_RULES_LINEUP, format.lineup()));
        }
        if (format.bans() > 0) {
            text.append(texts.get(Msg.CUP_RULES_BANS, format.bans()));
        }
        return text.toString();
    }
}
