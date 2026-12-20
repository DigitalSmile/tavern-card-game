package io.github.digitalsmile.tavern.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.control.ChoiceBar;
import io.github.digitalsmile.tavern.app.control.ChoiceBar.Choice;
import io.github.digitalsmile.tavern.app.control.CrestPicker;
import io.github.digitalsmile.tavern.app.control.FactionCrests;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.app.i18n.TournamentMsg;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup.Opponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/// The custom Cup on the Tournament's setup page (game-flow 7.3, ADR 0177): the field, the bracket, the
/// Series and its Bans, and the opponents: by Tier range and faction, anyone, or hand-picked one by one.
/// A choice that does not fit what is chosen (a league of sixteen) cannot be pressed; a field the roster
/// cannot fill says so. The choices are [ChoiceBar]s and the faction a [CrestPicker] (ADR 0189).
public final class CustomCupView {

    /// The line counting the Characters picked.
    public static final String PICKED = "custom-picked";
    /// The warning when too few Characters fit.
    public static final String TOO_FEW = "custom-too-few";
    /// The bars of the field, the bracket, the Series, the Bans, the opponents and the Tier range (ADR 0189).
    public static final String FIELD = "custom-field";
    public static final String BRACKET = "custom-bracket";
    public static final String LENGTH = "custom-length";
    public static final String BANS = "custom-bans";
    public static final String OPPONENTS = "custom-opponents";
    public static final String FROM = "custom-from";
    public static final String TO = "custom-to";

    private CustomCupView() {
    }

    public static String fieldId(int field) {
        return "custom-field-" + field;
    }

    public static String bracketId(BracketKind bracket) {
        return "custom-bracket-" + Words.of(bracket);
    }

    public static String lengthId(int length) {
        return "custom-length-" + length;
    }

    public static String bansId(int bans) {
        return "custom-bans-" + bans;
    }

    public static String opponentsId(Opponents opponents) {
        return "custom-opponents-" + Words.of(opponents);
    }

    public static String fromId(StrengthTier tier) {
        return "custom-from-" + Words.of(tier);
    }

    public static String toId(StrengthTier tier) {
        return "custom-to-" + Words.of(tier);
    }

    /// The id of a faction's button; empty for any.
    public static String factionId(Optional<Faction> faction) {
        return "custom-faction-" + faction.map(Words::of).orElse("any");
    }

    /// The id of the Character `id`'s button among those to pick.
    public static String pickId(String id) {
        return "custom-pick-" + id;
    }

    /// The custom Cup `cup`'s rows; `edit` changes it.
    ///
    /// @param factions the factions' names
    /// @param art      the factions' crests (ADR 0189)
    public static List<Widget> of(CustomCup cup, Roster roster, Texts texts, Function<Faction, String> factions,
                                  MenuArt art, Consumer<UnaryOperator<CustomCup>> edit) {
        var lines = new ArrayList<Widget>();
        var fields = new ArrayList<Choice<Integer>>();
        for (int field : List.of(4, 6, 8, 16)) {
            fields.add(new Choice<>(field, fieldId(field), Integer.toString(field), CupRules.fits(field, cup.bracket())));
        }
        var brackets = new ArrayList<Choice<BracketKind>>();
        for (var bracket : BracketKind.values()) {
            brackets.add(new Choice<>(bracket, bracketId(bracket), texts.get(bracket == BracketKind.KNOCKOUT
                    ? TournamentMsg.BRACKET_KNOCKOUT : TournamentMsg.BRACKET_LEAGUE), CupRules.fits(cup.field(), bracket)));
        }
        lines.add(Ui.row(List.of(
                Ui.field(texts.get(TournamentMsg.CUSTOM_FIELD), ChoiceBar.of(FIELD, fields, cup.field(),
                        field -> edit.accept(found -> found.withField(field)), Css.CHOICE_NUMBERS)),
                Ui.field(texts.get(TournamentMsg.CUSTOM_BRACKET), ChoiceBar.of(BRACKET, brackets, cup.bracket(),
                        bracket -> edit.accept(found -> found.withBracket(bracket))))), Css.CUSTOM_PAIR));
        var lengths = ChoiceBar.choices(List.of(1, 3, 5), CustomCupView::lengthId,
                length -> texts.get(TournamentMsg.CUSTOM_LENGTH, length));
        var bans = new ArrayList<Integer>();
        for (int count = 0; count <= CustomCup.maxBans(cup.length()); count++) {
            bans.add(count);
        }
        lines.add(Ui.row(List.of(
                Ui.field(texts.get(TournamentMsg.CUSTOM_SERIES), ChoiceBar.of(LENGTH, lengths, cup.length(),
                        length -> edit.accept(found -> found.withLength(length))), "custom-wide"),
                Ui.field(texts.get(TournamentMsg.CUSTOM_BANS), ChoiceBar.of(BANS, ChoiceBar.choices(bans, CustomCupView::bansId,
                        count -> Integer.toString(count)), cup.bans(), count -> edit.accept(found -> found.withBans(count)),
                        Css.CHOICE_NUMBERS))), Css.CUSTOM_PAIR));
        lines.add(Ui.field(texts.get(TournamentMsg.CUSTOM_OPPONENTS), ChoiceBar.of(OPPONENTS, ChoiceBar.choices(
                List.of(Opponents.values()), CustomCupView::opponentsId, opponents -> texts.get(switch (opponents) {
                    case BY_TIER -> TournamentMsg.CUSTOM_BY_TIER;
                    case ANYONE -> TournamentMsg.CUSTOM_ANYONE;
                    case HAND_PICKED -> TournamentMsg.CUSTOM_HAND_PICKED;
                })), cup.opponents(), opponents -> edit.accept(found -> found.withOpponents(opponents)))));
        switch (cup.opponents()) {
            case BY_TIER -> lines.addAll(byTier(cup, roster, texts, factions, art, edit));
            case HAND_PICKED -> lines.addAll(handPicked(cup, roster, texts, edit));
            case ANYONE -> {
            }
        }
        if (cup.opponents() != Opponents.HAND_PICKED && !cup.ready(roster)) {
            lines.add(Ui.warning(texts.get(TournamentMsg.CUSTOM_TOO_FEW, cup.candidates(roster), cup.field() - 1),
                    TOO_FEW));
        }
        return lines;
    }

    /// The Tier range, among the Tiers some Character has, and the faction.
    private static List<Widget> byTier(CustomCup cup, Roster roster, Texts texts, Function<Faction, String> factions,
                                       MenuArt art, Consumer<UnaryOperator<CustomCup>> edit) {
        var tiers = roster.all().stream().map(CharacterProfile::tier).distinct().sorted().toList();
        var range = Ui.row(List.of(
                Ui.field(texts.get(TournamentMsg.CUSTOM_FROM), ChoiceBar.of(FROM, ChoiceBar.choices(tiers, CustomCupView::fromId,
                        tier -> "T" + tier.number()), cup.tiers().low(), tier -> edit.accept(found -> found.withLowest(tier)),
                        Css.CHOICE_NUMBERS)),
                Ui.field(texts.get(TournamentMsg.CUSTOM_TO), ChoiceBar.of(TO, ChoiceBar.choices(tiers, CustomCupView::toId,
                        tier -> "T" + tier.number()), cup.tiers().high(), tier -> edit.accept(found -> found.withHighest(tier)),
                        Css.CHOICE_NUMBERS))), Css.CUSTOM_PAIR);
        var present = roster.all().stream().map(CharacterProfile::faction).distinct().sorted().toList();
        return List.of(range, Ui.field(texts.get(TournamentMsg.CUSTOM_FACTION), CrestPicker.of(FactionCrests.withAny(
                texts.get(TournamentMsg.CUSTOM_ANY_FACTION), present, CustomCupView::factionId, factions, art), cup.faction(),
                faction -> edit.accept(found -> found.withFaction(faction)))));
    }

    /// The count of those picked, and every Character to pick or let go, in the roster's order.
    private static List<Widget> handPicked(CustomCup cup, Roster roster, Texts texts,
                                           Consumer<UnaryOperator<CustomCup>> edit) {
        var code = texts.language().code();
        var buttons = new ArrayList<Widget>();
        for (var character : roster.all()) {
            boolean on = cup.picked().stream().anyMatch(found -> found.id().equals(character.id()));
            buttons.add(Ui.choice(texts.get(TournamentMsg.CUSTOM_PICK, character.name().in(code),
                    character.tier().number()), () -> edit.accept(found -> found.toggle(character)), pickId(character.id()),
                    on).disabled(!on && cup.full()));
        }
        return List.of(
                new Text(texts.get(TournamentMsg.CUSTOM_PICKED, cup.picked().size(), cup.field() - 1),
                        Attributes.NONE.id(PICKED).classes(cup.full() ? Css.HOME_LABEL : Css.HOME_WARNING)),
                new Scroll(List.of(new Row(buttons, Attributes.NONE.classes(Css.HOME_LEADERS))), ScrollAxis.VERTICAL,
                        Attributes.NONE.classes("home-picks")));
    }
}
