package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.control.ChoiceBar;
import io.github.digitalsmile.gwent.app.control.ChoiceBar.Choice;
import io.github.digitalsmile.gwent.app.control.CrestPicker;
import io.github.digitalsmile.gwent.app.control.FactionCrests;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup.Opponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/// The custom Cup on the Tournament's setup page (game-flow 7.3, ADR 0177): the field, the bracket, the
/// Series and its Bans, and the opponents: by Tier range and faction, anyone, or hand-picked one by one.
/// A choice that does not fit what is chosen (a league of sixteen) cannot be pressed; a field the roster
/// cannot fill says so. Since ADR 0189 the choices are [ChoiceBar]s and the faction a [CrestPicker].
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
        return "custom-bracket-" + word(bracket.name());
    }

    public static String lengthId(int length) {
        return "custom-length-" + length;
    }

    public static String bansId(int bans) {
        return "custom-bans-" + bans;
    }

    public static String opponentsId(Opponents opponents) {
        return "custom-opponents-" + word(opponents.name());
    }

    public static String fromId(StrengthTier tier) {
        return "custom-from-" + word(tier.name());
    }

    public static String toId(StrengthTier tier) {
        return "custom-to-" + word(tier.name());
    }

    /// The id of a faction's button; empty for any.
    public static String factionId(Optional<Faction> faction) {
        return "custom-faction-" + faction.map(found -> word(found.name())).orElse("any");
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
                    ? Msg.BRACKET_KNOCKOUT : Msg.BRACKET_LEAGUE), CupRules.fits(cup.field(), bracket)));
        }
        lines.add(new Row(List.of(
                labelled(texts.get(Msg.CUSTOM_FIELD), ChoiceBar.of(FIELD, fields, cup.field(),
                        field -> edit.accept(found -> found.withField(field)), "choice-numbers")),
                labelled(texts.get(Msg.CUSTOM_BRACKET), ChoiceBar.of(BRACKET, brackets, cup.bracket(),
                        bracket -> edit.accept(found -> found.withBracket(bracket))))),
                Attributes.NONE.classes("home-row", "custom-pair")));
        var lengths = ChoiceBar.choices(List.of(1, 3, 5), CustomCupView::lengthId,
                length -> texts.get(Msg.CUSTOM_LENGTH, length));
        var bans = new ArrayList<Integer>();
        for (int count = 0; count <= CustomCup.maxBans(cup.length()); count++) {
            bans.add(count);
        }
        lines.add(new Row(List.of(
                labelled(texts.get(Msg.CUSTOM_SERIES), ChoiceBar.of(LENGTH, lengths, cup.length(),
                        length -> edit.accept(found -> found.withLength(length))), "custom-wide"),
                labelled(texts.get(Msg.CUSTOM_BANS), ChoiceBar.of(BANS, ChoiceBar.choices(bans, CustomCupView::bansId,
                        count -> Integer.toString(count)), cup.bans(), count -> edit.accept(found -> found.withBans(count)),
                        "choice-numbers"))),
                Attributes.NONE.classes("home-row", "custom-pair")));
        lines.add(labelled(texts.get(Msg.CUSTOM_OPPONENTS), ChoiceBar.of(OPPONENTS, ChoiceBar.choices(
                List.of(Opponents.values()), CustomCupView::opponentsId, opponents -> texts.get(switch (opponents) {
                    case BY_TIER -> Msg.CUSTOM_BY_TIER;
                    case ANYONE -> Msg.CUSTOM_ANYONE;
                    case HAND_PICKED -> Msg.CUSTOM_HAND_PICKED;
                })), cup.opponents(), opponents -> edit.accept(found -> found.withOpponents(opponents)))));
        switch (cup.opponents()) {
            case BY_TIER -> lines.addAll(byTier(cup, roster, texts, factions, art, edit));
            case HAND_PICKED -> lines.addAll(handPicked(cup, roster, texts, edit));
            case ANYONE -> {
            }
        }
        if (cup.opponents() != Opponents.HAND_PICKED && !cup.ready(roster)) {
            lines.add(new Text(texts.get(Msg.CUSTOM_TOO_FEW, cup.candidates(roster), cup.field() - 1),
                    Attributes.NONE.id(TOO_FEW).classes("home-warning")));
        }
        return lines;
    }

    /// The Tier range, among the Tiers some Character has, and the faction.
    private static List<Widget> byTier(CustomCup cup, Roster roster, Texts texts, Function<Faction, String> factions,
                                       MenuArt art, Consumer<UnaryOperator<CustomCup>> edit) {
        var tiers = roster.all().stream().map(CharacterProfile::tier).distinct().sorted().toList();
        var range = new Row(List.of(
                labelled(texts.get(Msg.CUSTOM_FROM), ChoiceBar.of(FROM, ChoiceBar.choices(tiers, CustomCupView::fromId,
                        tier -> "T" + tier.number()), cup.tiers().low(), tier -> edit.accept(found -> found.withLowest(tier)),
                        "choice-numbers")),
                labelled(texts.get(Msg.CUSTOM_TO), ChoiceBar.of(TO, ChoiceBar.choices(tiers, CustomCupView::toId,
                        tier -> "T" + tier.number()), cup.tiers().high(), tier -> edit.accept(found -> found.withHighest(tier)),
                        "choice-numbers"))),
                Attributes.NONE.classes("home-row", "custom-pair"));
        var present = roster.all().stream().map(CharacterProfile::faction).distinct().sorted().toList();
        return List.of(range, labelled(texts.get(Msg.CUSTOM_FACTION), CrestPicker.of(FactionCrests.withAny(
                texts.get(Msg.CUSTOM_ANY_FACTION), present, CustomCupView::factionId, factions, art), cup.faction(),
                faction -> edit.accept(found -> found.withFaction(faction)))));
    }

    /// The count of those picked, and every Character to pick or let go, in the roster's order.
    private static List<Widget> handPicked(CustomCup cup, Roster roster, Texts texts,
                                           Consumer<UnaryOperator<CustomCup>> edit) {
        var code = texts.language().code();
        var buttons = new ArrayList<Widget>();
        for (var character : roster.all()) {
            boolean on = cup.picked().stream().anyMatch(found -> found.id().equals(character.id()));
            buttons.add(new Button(texts.get(Msg.CUSTOM_PICK, character.name().in(code), character.tier().number()),
                    () -> edit.accept(found -> found.toggle(character))).disabled(!on && cup.full())
                    .withAttributes(Attributes.NONE.id(pickId(character.id())).classes(on ? "primary" : "outlined")));
        }
        return List.of(
                new Text(texts.get(Msg.CUSTOM_PICKED, cup.picked().size(), cup.field() - 1),
                        Attributes.NONE.id(PICKED).classes(cup.full() ? "home-label" : "home-warning")),
                new Scroll(List.of(new Row(buttons, Attributes.NONE.classes("home-leaders"))), ScrollAxis.VERTICAL,
                        Attributes.NONE.classes("home-picks")));
    }

    /// A control under its label.
    private static Widget labelled(String label, Widget control, String... classes) {
        var all = new ArrayList<String>(List.of("home-field"));
        all.addAll(List.of(classes));
        return new Column(List.of(new Text(label, Attributes.NONE.classes("home-label")), control),
                Attributes.NONE.classes(all.toArray(String[]::new)));
    }

    private static String word(String name) {
        return name.toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
