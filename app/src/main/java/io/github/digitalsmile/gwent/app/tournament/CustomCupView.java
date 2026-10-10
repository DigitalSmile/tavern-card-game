package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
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
import java.util.function.UnaryOperator;

/// The custom Cup on the Tournament's setup page (game-flow 7.3, ADR 0177): the field, the bracket, the
/// Series and its Bans, and the opponents: by Tier range and faction, anyone, or hand-picked one by one.
/// A choice that does not fit what is chosen (a league of sixteen) cannot be pressed; a field the roster
/// cannot fill says so.
public final class CustomCupView {

    /// The line counting the Characters picked.
    public static final String PICKED = "custom-picked";
    /// The warning when too few Characters fit.
    public static final String TOO_FEW = "custom-too-few";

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
    public static List<Widget> of(CustomCup cup, Roster roster, Texts texts, Consumer<UnaryOperator<CustomCup>> edit) {
        var lines = new ArrayList<Widget>();
        var fields = new ArrayList<Widget>();
        for (int field : List.of(4, 8, 16)) {
            boolean fits = cup.bracket() != BracketKind.LEAGUE || field <= CupRules.MAX_LEAGUE;
            fields.add(choice(Integer.toString(field), fieldId(field), cup.field() == field, fits,
                    () -> edit.accept(found -> found.withField(field))));
        }
        lines.add(labelled(texts.get(Msg.CUSTOM_FIELD), fields));
        var brackets = new ArrayList<Widget>();
        for (var bracket : BracketKind.values()) {
            boolean fits = bracket != BracketKind.LEAGUE || cup.field() <= CupRules.MAX_LEAGUE;
            brackets.add(choice(texts.get(bracket == BracketKind.KNOCKOUT ? Msg.BRACKET_KNOCKOUT : Msg.BRACKET_LEAGUE),
                    bracketId(bracket), cup.bracket() == bracket, fits, () -> edit.accept(found -> found.withBracket(bracket))));
        }
        lines.add(labelled(texts.get(Msg.CUSTOM_BRACKET), brackets));
        var lengths = new ArrayList<Widget>();
        for (int length : List.of(1, 3, 5)) {
            lengths.add(choice(texts.get(Msg.CUSTOM_LENGTH, length), lengthId(length), cup.length() == length, true,
                    () -> edit.accept(found -> found.withLength(length))));
        }
        lines.add(labelled(texts.get(Msg.CUSTOM_SERIES), lengths));
        var bans = new ArrayList<Widget>();
        for (int count = 0; count <= CustomCup.maxBans(cup.length()); count++) {
            int chosen = count;
            bans.add(choice(Integer.toString(count), bansId(count), cup.bans() == count, true,
                    () -> edit.accept(found -> found.withBans(chosen))));
        }
        lines.add(labelled(texts.get(Msg.CUSTOM_BANS), bans));
        var kinds = new ArrayList<Widget>();
        for (var opponents : Opponents.values()) {
            kinds.add(choice(texts.get(switch (opponents) {
                case BY_TIER -> Msg.CUSTOM_BY_TIER;
                case ANYONE -> Msg.CUSTOM_ANYONE;
                case HAND_PICKED -> Msg.CUSTOM_HAND_PICKED;
            }), opponentsId(opponents), cup.opponents() == opponents, true,
                    () -> edit.accept(found -> found.withOpponents(opponents))));
        }
        lines.add(labelled(texts.get(Msg.CUSTOM_OPPONENTS), kinds));
        switch (cup.opponents()) {
            case BY_TIER -> lines.addAll(byTier(cup, roster, texts, edit));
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
    private static List<Widget> byTier(CustomCup cup, Roster roster, Texts texts, Consumer<UnaryOperator<CustomCup>> edit) {
        var tiers = roster.all().stream().map(CharacterProfile::tier).distinct().sorted().toList();
        var range = new ArrayList<Widget>();
        range.add(new Text(texts.get(Msg.CUSTOM_FROM), Attributes.NONE.classes("home-label")));
        for (var tier : tiers) {
            range.add(choice("T" + tier.number(), fromId(tier), cup.tiers().low() == tier, true,
                    () -> edit.accept(found -> found.withLowest(tier))));
        }
        range.add(new Text(texts.get(Msg.CUSTOM_TO), Attributes.NONE.classes("home-label")));
        for (var tier : tiers) {
            range.add(choice("T" + tier.number(), toId(tier), cup.tiers().high() == tier, true,
                    () -> edit.accept(found -> found.withHighest(tier))));
        }
        var factions = new ArrayList<Widget>();
        factions.add(choice(texts.get(Msg.CUSTOM_ANY_FACTION), factionId(Optional.empty()), cup.faction().isEmpty(), true,
                () -> edit.accept(found -> found.withFaction(Optional.empty()))));
        roster.all().stream().map(CharacterProfile::faction).distinct().sorted().forEach(faction ->
                factions.add(choice(texts.get(Texts.faction(faction)), factionId(Optional.of(faction)),
                        cup.faction().equals(Optional.of(faction)), true,
                        () -> edit.accept(found -> found.withFaction(Optional.of(faction))))));
        return List.of(new Row(range, Attributes.NONE.classes("home-row")),
                labelled(texts.get(Msg.CUSTOM_FACTION), factions));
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

    private static Widget labelled(String label, List<Widget> choices) {
        var row = new ArrayList<Widget>();
        row.add(new Text(label, Attributes.NONE.classes("home-label")));
        row.addAll(choices);
        return new Row(row, Attributes.NONE.classes("home-row"));
    }

    /// A choice: pressed when chosen; a choice that does not fit cannot be pressed either.
    private static Widget choice(String label, String id, boolean on, boolean fits, Runnable press) {
        return new Button(label, press).disabled(on || !fits).withAttributes(Attributes.NONE.id(id)
                .classes(on ? "primary" : "outlined"));
    }

    private static String word(String name) {
        return name.toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
