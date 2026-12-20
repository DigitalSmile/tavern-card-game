package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.i18n.TournamentMsg;
import io.github.digitalsmile.tavern.profile.record.RunCup;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/// How the Tournament's pages name things (ADR 0169): entrants, Cups and their rules.
public final class TournamentTexts {

    private TournamentTexts() {
    }

    /// `entrant`'s name: "You", or the Character's.
    static String name(Entrant entrant, Texts texts) {
        return switch (entrant) {
            case Entrant.Player() -> texts.get(TournamentMsg.PLAYER_NAME);
            case Entrant.Seated(var character) -> character.name().in(texts.language().code());
            // a multiplayer Cup's (ADR 0202): the id, until the Multiplayer pages (M13 slice 5) name
            // people from the lobby
            case Entrant.Person _, Entrant.Bye _ -> entrant.id();
        };
    }

    /// The name of the entrant `id` of a Cup's standings: "You", or the Character's; the id itself for a
    /// Character the roster no longer has.
    public static String entrant(String id, Texts texts) {
        return id.equals(Entrant.PLAYER.id()) ? texts.get(TournamentMsg.PLAYER_NAME)
                : Roster.standard().find(id).map(character -> character.name().in(texts.language().code())).orElse(id);
    }

    /// The preset's name.
    static String name(CupPreset preset, Texts texts) {
        return texts.get(switch (preset) {
            case TAVERN_CUP -> TournamentMsg.CUP_TAVERN_CUP;
            case HIGH_STAKES -> TournamentMsg.CUP_HIGH_STAKES;
            case MASTERS -> TournamentMsg.CUP_MASTERS;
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
        return preset.map(found -> name(found, texts)).orElse(texts.get(TournamentMsg.TOURNAMENT_TITLE));
    }

    /// What `rules` are: the field, who fills it, the bracket, the Series, and its Lineups and Bans when it
    /// has more than one deck or any Ban.
    static String rules(CupRules rules, Texts texts) {
        return rules(rules.field(), rules.rule(), rules.bracket(), rules.format(), texts);
    }

    /// What a Cup of these parts is, a custom Cup's while it is edited (ADR 0177).
    static String rules(int field, FieldRule rule, BracketKind bracketKind, SeriesFormat format, Texts texts) {
        var who = switch (rule) {
            case FieldRule.ByTier(var tiers, var faction) -> faction
                    .map(found -> texts.get(TournamentMsg.CUP_WHO_TIERS_FACTION, tiers.low().number(), tiers.high().number(),
                            texts.get(Texts.faction(found))))
                    .orElse(texts.get(TournamentMsg.CUP_WHO_TIERS, tiers.low().number(), tiers.high().number()));
            case FieldRule.Anyone() -> texts.get(TournamentMsg.CUP_WHO_ANYONE);
            case FieldRule.HandPicked _, FieldRule.Gathered _ -> texts.get(TournamentMsg.CUP_WHO_PICKED);
        };
        var bracket = texts.get(bracketKind == BracketKind.KNOCKOUT ? TournamentMsg.BRACKET_KNOCKOUT : TournamentMsg.BRACKET_LEAGUE);
        var text = new StringBuilder(texts.get(TournamentMsg.CUP_RULES, field, who, bracket, format.length()));
        if (format.lineup() > 1) {
            text.append(texts.get(TournamentMsg.CUP_RULES_LINEUP, format.lineup()));
        }
        if (format.bans() > 0) {
            text.append(texts.get(TournamentMsg.CUP_RULES_BANS, format.bans()));
        }
        return text.toString();
    }

    /// `stake`'s cards by name, two of a trade-up joined (ADR 0186).
    public static String stake(Stake stake, IntFunction<String> names) {
        return stake.cards().stream().map(names::apply).collect(Collectors.joining(" + "));
    }
}
