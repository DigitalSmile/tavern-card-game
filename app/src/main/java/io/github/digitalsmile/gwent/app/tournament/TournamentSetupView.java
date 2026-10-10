package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.deck.DeckTexts;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.tournament.collection.DeckProblem;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup;
import io.github.digitalsmile.gwent.tournament.run.Run;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

/// New game → Tournament (game-flow 7.3, ADR 0169): a Run under way to continue or give up; else the Mode of a
/// new Run (ADR 0184), the Cup, a preset or a custom one ([CustomCupView], ADR 0177), a Modern Cup's
/// `off-faction` value, the player's Lineup (a faction and a Predefined deck for every place, with the decks'
/// strengths; in Modern the deck built around its leader ability, with its provisions, its problems and Edit),
/// the seed, and Enter.
public final class TournamentSetupView {

    public static final String UNDER_WAY = "tournament-under-way";
    public static final String CONTINUE = "tournament-continue";
    public static final String GIVE_UP = "tournament-give-up";
    public static final String RULES = "tournament-rules";
    public static final String SEED = "tournament-seed";
    public static final String ENTER = "tournament-enter";
    /// A Modern Run's note: where its decks come from (ADR 0184).
    public static final String MODERN_NOTE = "tournament-modern-note";

    private TournamentSetupView() {
    }

    /// What the page's buttons do.
    ///
    /// @param preset    chooses a Cup preset
    /// @param customise chooses the custom Cup
    /// @param edit      changes the custom Cup
    /// @param faction   puts a faction's first deck in a place
    /// @param deck      puts a deck in a place
    /// @param enter     enters the Cup
    /// @param mode      chooses a new Run's Mode
    /// @param offFaction chooses a Modern Cup's `off-faction` value
    /// @param build     opens a place's Modern deck in the deck builder
    public record Actions(Consumer<CupPreset> preset, Runnable customise, Consumer<UnaryOperator<CustomCup>> edit,
                          BiConsumer<Integer, Faction> faction, BiConsumer<Integer, PredefinedDeck> deck,
                          Runnable enter, Consumer<Mode> mode, Consumer<OffFaction> offFaction, IntConsumer build) {
    }

    /// The id of the Mode's button.
    public static String modeId(Mode mode) {
        return "tournament-mode-" + mode.name().toLowerCase(Locale.ROOT);
    }

    /// The id of the `off-faction` value's button.
    public static String offFactionId(OffFaction value) {
        return "tournament-off-faction-" + value.word();
    }

    /// The id of place `place`'s Modern deck line.
    public static String builtId(int place) {
        return "tournament-place-" + place + "-built";
    }

    /// The id of the button that opens place `place`'s Modern deck in the builder.
    public static String buildId(int place) {
        return "tournament-place-" + place + "-edit";
    }

    /// The id of the custom Cup's button (ADR 0177).
    public static final String CUSTOM = "tournament-custom";

    /// The id of the preset's button.
    public static String presetId(CupPreset preset) {
        return "tournament-preset-" + preset.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The id of the button that puts `faction` in place `place`.
    public static String factionId(int place, Faction faction) {
        return "tournament-place-" + place + "-" + faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The id of the button that puts the deck `id` in place `place`.
    public static String deckId(int place, String id) {
        return "tournament-place-" + place + "-deck-" + id;
    }

    /// A Run under way, between Cups or in one: continue it, or give it up.
    public static List<Widget> underWay(Run run, Texts texts, Runnable resume, Runnable giveUp) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.TOURNAMENT_TITLE), Attributes.NONE.classes("home-title")));
        lines.add(new Text(texts.get(Msg.TOURNAMENT_UNDER_WAY, run.finished().size(), run.score()),
                Attributes.NONE.id(UNDER_WAY).classes("home-note")));
        lines.add(new Row(List.of(
                new Button(texts.get(Msg.TOURNAMENT_CONTINUE), resume)
                        .withAttributes(Attributes.NONE.id(CONTINUE).classes("primary")),
                new Button(texts.get(Msg.TOURNAMENT_GIVE_UP), giveUp)
                        .withAttributes(Attributes.NONE.id(GIVE_UP).classes("outlined"))),
                Attributes.NONE.classes("home-row")));
        return lines;
    }

    /// The setup of `setup`, the Run's `cup`th Cup (from 1).
    ///
    /// @param factions the factions' names
    /// @param names    the cards' names
    public static List<Widget> of(TournamentSetup setup, int cup, DeckPool decks, Roster roster,
                                  Calibration calibration, Texts texts, Function<Faction, String> factions,
                                  IntFunction<String> names, Actions actions) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.TOURNAMENT_TITLE), Attributes.NONE.classes("home-title")));
        if (cup > 1) {
            lines.add(new Text(texts.get(Msg.TOURNAMENT_NEXT_CUP, cup), Attributes.NONE.classes("home-label")));
        }
        boolean modern = setup.mode() == Mode.MODERN;
        if (!setup.modeFixed()) {
            lines.add(new Row(List.of(
                    new Text(texts.get(Msg.TOURNAMENT_MODE), Attributes.NONE.classes("home-label")),
                    choice(texts.get(Msg.RANDOM_CLASSIC), modeId(Mode.CLASSIC), !modern,
                            () -> actions.mode().accept(Mode.CLASSIC)),
                    choice(texts.get(Msg.RANDOM_MODERN), modeId(Mode.MODERN), modern,
                            () -> actions.mode().accept(Mode.MODERN))),
                    Attributes.NONE.classes("home-row")));
        }
        lines.add(new Text(texts.get(Msg.TOURNAMENT_CUP), Attributes.NONE.classes("home-label")));
        var presets = new ArrayList<Widget>();
        for (var preset : CupPreset.values()) {
            presets.add(choice(TournamentTexts.name(preset, texts), presetId(preset),
                    setup.preset().equals(Optional.of(preset)), () -> actions.preset().accept(preset)));
        }
        presets.add(choice(texts.get(Msg.CUP_CUSTOM), CUSTOM, setup.customised(), actions.customise()));
        lines.add(new Row(presets, Attributes.NONE.classes("home-row")));
        if (setup.customised()) {
            lines.addAll(CustomCupView.of(setup.custom(), roster, texts, actions.edit()));
        }
        var custom = setup.custom();
        var rules = setup.preset().map(found -> TournamentTexts.rules(found.rules(), texts))
                .orElseGet(() -> TournamentTexts.rules(custom.field(), custom.rule(), custom.bracket(), custom.format(),
                        texts));
        lines.add(new Text(rules, Attributes.NONE.id(RULES).classes("home-note")));
        if (modern) {
            lines.add(offFaction(setup, texts, actions));
            var source = setup.source();
            lines.add(new Text(cup == 1 ? texts.get(Msg.TOURNAMENT_MODERN_START, source.stock().copies().size(),
                    source.allowance()) : texts.get(Msg.TOURNAMENT_MODERN_NEXT, source.stock().size(),
                    source.allowance()), Attributes.NONE.id(MODERN_NOTE).classes("home-note")));
        }
        lines.add(new Text(texts.get(Msg.TOURNAMENT_LINEUP), Attributes.NONE.classes("home-label")));
        for (int place = 0; place < setup.places().size(); place++) {
            int at = place;
            var chosen = setup.places().get(place);
            var row = new ArrayList<Widget>();
            row.add(new Text(texts.get(Msg.TOURNAMENT_SLOT, place + 1), Attributes.NONE.classes("home-label")));
            for (var faction : setup.free(place)) {
                row.add(choice(factions.apply(faction), factionId(place, faction), chosen.faction() == faction,
                        () -> actions.faction().accept(at, faction)));
            }
            lines.add(new Row(row, Attributes.NONE.classes("home-row")));
            var deckRow = new ArrayList<Widget>();
            for (var deck : setup.choices(chosen.faction())) {
                var label = modern ? deck.name(texts.language().code()) : RandomGameView.deckLabel(deck, calibration, texts);
                deckRow.add(choice(label, deckId(place, deck.id()), deck.id().equals(chosen.id()),
                        () -> actions.deck().accept(at, deck)));
            }
            lines.add(new Row(deckRow, Attributes.NONE.classes("home-leaders")));
            if (modern) {
                lines.addAll(built(setup, place, texts, names, actions));
            }
        }
        lines.add(new Text(texts.get(Msg.TOURNAMENT_SEED, setup.seed()), Attributes.NONE.id(SEED).classes("home-note")));
        lines.add(new Button(texts.get(Msg.TOURNAMENT_ENTER), actions.enter()).disabled(!setup.ready(roster))
                .withAttributes(Attributes.NONE.id(ENTER).classes("primary", "home-wide")));
        return lines;
    }

    /// The Modern Cup's `off-faction` buttons.
    private static Widget offFaction(TournamentSetup setup, Texts texts, Actions actions) {
        var row = new ArrayList<Widget>();
        row.add(new Text(texts.get(Msg.TOURNAMENT_OFF_FACTION), Attributes.NONE.classes("home-label")));
        for (var value : OffFaction.values()) {
            var label = switch (value) {
                case FREE -> texts.get(Msg.OFF_FACTION_FREE);
                case LIMITED -> texts.get(Msg.OFF_FACTION_LIMITED, OffFaction.LIMIT, OffFaction.COST);
                case NONE -> texts.get(Msg.OFF_FACTION_NONE);
            };
            row.add(choice(label, offFactionId(value), setup.offFaction() == value,
                    () -> actions.offFaction().accept(value)));
        }
        return new Row(row, Attributes.NONE.classes("home-row"));
    }

    /// Place `place`'s Modern deck: its cards and provisions, or why it cannot be entered, and Edit.
    private static List<Widget> built(TournamentSetup setup, int place, Texts texts, IntFunction<String> names,
                                      Actions actions) {
        var deck = setup.places().get(place);
        var problems = setup.problems(place);
        var source = setup.source();
        var resolved = deck.deck(source.decks().decks().catalog());
        String line;
        if (problems.isEmpty()) {
            int provisions = source.provisions(resolved, setup.offFaction());
            line = texts.get(Msg.TOURNAMENT_DECK_BUILT, resolved.cards().size(), provisions,
                    source.allowance() + resolved.leader().provision());
        } else {
            line = setup.unbuilt(place) ? texts.get(Msg.TOURNAMENT_NO_DECK) : problem(problems.getFirst(), texts, names);
        }
        return List.of(new Row(List.of(
                new Text(line, Attributes.NONE.id(builtId(place)).classes(problems.isEmpty() ? "home-note" : "home-warning")),
                new Button(texts.get(Msg.TOURNAMENT_EDIT_DECK), () -> actions.build().accept(place))
                        .withAttributes(Attributes.NONE.id(buildId(place)).classes("outlined"))),
                Attributes.NONE.classes("home-row")));
    }

    /// `problem` in words.
    static String problem(DeckProblem problem, Texts texts, IntFunction<String> names) {
        return switch (problem) {
            case DeckProblem.Illegal(var violation) -> DeckTexts.violation(violation, texts, names);
            case DeckProblem.NotOwned(int card, int wanted, int held) ->
                    texts.get(Msg.TOURNAMENT_NOT_OWNED, names.apply(card), wanted, held);
        };
    }

    static Widget choice(String label, String id, boolean on, Runnable press) {
        return new Button(label, press).disabled(on).withAttributes(Attributes.NONE.id(id)
                .classes(on ? "primary" : "outlined"));
    }
}
