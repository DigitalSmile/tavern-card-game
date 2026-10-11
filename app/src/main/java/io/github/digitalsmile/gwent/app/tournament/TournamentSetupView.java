package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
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
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.Payout;
import io.github.digitalsmile.gwent.tournament.stake.StakeRules;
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
    /// The setup's two sides (flow.css, ADR 0186): the Cup and its rules, and the Lineup.
    static final String SETUP = "tournament-setup";
    static final String CUP_SIDE = "tournament-cup-side";
    static final String LINEUP_SIDE = "tournament-lineup-side";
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
    /// @param stakes    sets a Modern Cup's Stakes (ADR 0186)
    /// @param potStep   steps the card paid into the Pot
    public record Actions(Consumer<CupPreset> preset, Runnable customise, Consumer<UnaryOperator<CustomCup>> edit,
                          BiConsumer<Integer, Faction> faction, BiConsumer<Integer, PredefinedDeck> deck,
                          Runnable enter, Consumer<Mode> mode, Consumer<OffFaction> offFaction, IntConsumer build,
                          Consumer<StakeRules> stakes, IntConsumer potStep) {
    }

    /// The id of the Stakes' on or off button.
    public static String stakesId(boolean on) {
        return "tournament-stakes-" + (on ? "on" : "off");
    }

    /// The id of the Pot band's button.
    public static String potBandId(Band band) {
        return "tournament-pot-" + band.name().toLowerCase(Locale.ROOT);
    }

    /// The id of the payout's button.
    public static String payoutId(Payout payout) {
        return "tournament-payout-" + payout.word();
    }

    /// The Pot's payment line.
    public static final String POT = "tournament-pot";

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
        var side = new ArrayList<Widget>();
        boolean modern = setup.mode() == Mode.MODERN;
        if (!setup.modeFixed()) {
            side.add(new Row(List.of(
                    new Text(texts.get(Msg.TOURNAMENT_MODE), Attributes.NONE.classes("home-label")),
                    choice(texts.get(Msg.RANDOM_CLASSIC), modeId(Mode.CLASSIC), !modern,
                            () -> actions.mode().accept(Mode.CLASSIC)),
                    choice(texts.get(Msg.RANDOM_MODERN), modeId(Mode.MODERN), modern,
                            () -> actions.mode().accept(Mode.MODERN))),
                    Attributes.NONE.classes("home-row")));
        }
        side.add(new Text(texts.get(Msg.TOURNAMENT_CUP), Attributes.NONE.classes("home-label")));
        var presets = new ArrayList<Widget>();
        for (var preset : CupPreset.values()) {
            presets.add(choice(TournamentTexts.name(preset, texts), presetId(preset),
                    setup.preset().equals(Optional.of(preset)), () -> actions.preset().accept(preset)));
        }
        presets.add(choice(texts.get(Msg.CUP_CUSTOM), CUSTOM, setup.customised(), actions.customise()));
        side.add(new Row(presets, Attributes.NONE.classes("home-row")));
        if (setup.customised()) {
            side.addAll(CustomCupView.of(setup.custom(), roster, texts, actions.edit()));
        }
        var custom = setup.custom();
        var rules = setup.preset().map(found -> TournamentTexts.rules(found.rules(), texts))
                .orElseGet(() -> TournamentTexts.rules(custom.field(), custom.rule(), custom.bracket(), custom.format(),
                        texts));
        side.add(new Text(rules, Attributes.NONE.id(RULES).classes("home-note")));
        if (modern) {
            side.add(offFaction(setup, texts, actions));
            side.addAll(stakes(setup, texts, actions));
            var source = setup.source();
            side.add(new Text(cup == 1 ? texts.get(Msg.TOURNAMENT_MODERN_START, source.stock().copies().size(),
                    source.allowance()) : texts.get(Msg.TOURNAMENT_MODERN_NEXT, source.stock().size(),
                    source.allowance()), Attributes.NONE.id(MODERN_NOTE).classes("home-note")));
        }
        var lineup = new ArrayList<Widget>();
        lineup.add(new Text(texts.get(Msg.TOURNAMENT_LINEUP), Attributes.NONE.classes("home-label")));
        for (int place = 0; place < setup.places().size(); place++) {
            int at = place;
            var chosen = setup.places().get(place);
            var row = new ArrayList<Widget>();
            row.add(new Text(texts.get(Msg.TOURNAMENT_SLOT, place + 1), Attributes.NONE.classes("home-label")));
            for (var faction : setup.free(place)) {
                row.add(choice(factions.apply(faction), factionId(place, faction), chosen.faction() == faction,
                        () -> actions.faction().accept(at, faction)));
            }
            lineup.add(new Row(row, Attributes.NONE.classes("home-row")));
            var deckRow = new ArrayList<Widget>();
            for (var deck : setup.choices(chosen.faction())) {
                var label = modern ? deck.name(texts.language().code()) : RandomGameView.deckLabel(deck, calibration, texts);
                deckRow.add(choice(label, deckId(place, deck.id()), deck.id().equals(chosen.id()),
                        () -> actions.deck().accept(at, deck)));
            }
            lineup.add(new Row(deckRow, Attributes.NONE.classes("home-leaders")));
            if (modern) {
                lineup.addAll(built(setup, place, texts, names, actions));
            }
        }
        if (modern && setup.stakes().on()) {
            side.add(pot(setup, texts, names, actions));
        }
        side.add(new Text(texts.get(Msg.TOURNAMENT_SEED, setup.seed()), Attributes.NONE.id(SEED).classes("home-note")));
        // the Cup and its rules at the left, the Lineup at the right (ADR 0186): one column overran the window
        lines.add(new Row(List.of(new Column(side, Attributes.NONE.classes(CUP_SIDE)),
                new Column(lineup, Attributes.NONE.classes(LINEUP_SIDE))), Attributes.NONE.classes(SETUP)));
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

    /// The Modern Cup's Stakes: on or off, and with them on the Pot's band and the payout.
    private static List<Widget> stakes(TournamentSetup setup, Texts texts, Actions actions) {
        var rules = setup.stakes();
        var lines = new ArrayList<Widget>();
        var row = new ArrayList<Widget>();
        row.add(new Text(texts.get(Msg.TOURNAMENT_STAKES), Attributes.NONE.classes("home-label")));
        row.add(choice(texts.get(Msg.STAKES_ON), stakesId(true), rules.on(), () -> actions.stakes().accept(rules.withOn(true))));
        row.add(choice(texts.get(Msg.STAKES_OFF), stakesId(false), !rules.on(),
                () -> actions.stakes().accept(rules.withOn(false))));
        if (rules.on()) {
            row.add(new Text(texts.get(Msg.TOURNAMENT_POT_BAND), Attributes.NONE.classes("home-label")));
            for (var band : Band.values()) {
                row.add(choice(band.name(), potBandId(band), rules.pot() == band,
                        () -> actions.stakes().accept(rules.withPot(band))));
            }
        }
        lines.add(new Row(row, Attributes.NONE.classes("home-row")));
        if (rules.on()) {
            var payout = new ArrayList<Widget>();
            payout.add(new Text(texts.get(Msg.TOURNAMENT_PAYOUT), Attributes.NONE.classes("home-label")));
            for (var value : Payout.values()) {
                payout.add(choice(texts.get(value == Payout.SPLIT ? Msg.PAYOUT_SPLIT : Msg.PAYOUT_WINNER_TAKES_ALL),
                        payoutId(value), rules.payout() == value, () -> actions.stakes().accept(rules.withPayout(value))));
            }
            lines.add(new Row(payout, Attributes.NONE.classes("home-row")));
        }
        return lines;
    }

    /// The card the player pays into the Pot, stepped through with ◀ ▶; or that they have none to pay.
    private static Widget pot(TournamentSetup setup, Texts texts, IntFunction<String> names, Actions actions) {
        var paid = setup.pot();
        if (paid.isEmpty()) {
            return new Text(texts.get(Msg.TOURNAMENT_POT_NONE, setup.stakes().pot().name()),
                    Attributes.NONE.id(POT).classes("home-warning"));
        }
        var line = new Text(texts.get(Msg.TOURNAMENT_POT_PAY, TournamentTexts.stake(paid.get(), names)),
                Attributes.NONE.id(POT).classes("home-note"));
        if (setup.potOptions().size() < 2) {
            return line;
        }
        return new Row(List.of(
                new Button("◀", () -> actions.potStep().accept(-1)).withAttributes(Attributes.NONE.id(POT + "-previous")),
                line,
                new Button("▶", () -> actions.potStep().accept(1)).withAttributes(Attributes.NONE.id(POT + "-next"))),
                Attributes.NONE.classes("home-row"));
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
