package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.controls.toggle.Toggle;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.control.ChoiceBar;
import io.github.digitalsmile.gwent.app.control.ChoiceBar.Choice;
import io.github.digitalsmile.gwent.app.control.CrestPicker;
import io.github.digitalsmile.gwent.app.control.FactionCrests;
import io.github.digitalsmile.gwent.app.deck.DeckCarousel;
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
/// the seed, and Enter. Since ADR 0189 the choices are [ChoiceBar]s, the Stakes a switch, a place's factions
/// [CrestPicker]s and its decks a [DeckCarousel].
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

    /// The Stakes' switch (ADR 0189).
    public static final String STAKES = "tournament-stakes";
    /// The bars of the Mode, the Cup, the `off-faction` value, the Pot's band and the payout (ADR 0189).
    public static final String MODE = "tournament-mode";
    public static final String CUPS = "tournament-cups";
    public static final String OFF_FACTION = "tournament-off-faction";
    public static final String POT_BAND = "tournament-pot-band";
    public static final String PAYOUT = "tournament-payout";

    /// The id of place `place`'s carousel of decks (ADR 0189).
    public static String placeId(int place) {
        return "tournament-place-" + place;
    }

    /// The id of the Pot band's segment.
    public static String potBandId(Band band) {
        return "tournament-pot-" + band.name().toLowerCase(Locale.ROOT);
    }

    /// The id of the payout's segment.
    public static String payoutId(Payout payout) {
        return "tournament-payout-" + payout.word();
    }

    /// The Pot's payment line.
    public static final String POT = "tournament-pot";

    /// The id of the Mode's segment.
    public static String modeId(Mode mode) {
        return "tournament-mode-" + mode.name().toLowerCase(Locale.ROOT);
    }

    /// The id of the `off-faction` value's segment.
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

    /// The id of the custom Cup's segment (ADR 0177).
    public static final String CUSTOM = "tournament-custom";

    /// The id of the preset's segment.
    public static String presetId(CupPreset preset) {
        return "tournament-preset-" + preset.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The id of the crest that puts `faction` in place `place`.
    public static String factionId(int place, Faction faction) {
        return "tournament-place-" + place + "-" + faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The id of the slide of the deck `id` in place `place`'s carousel: only the deck shown is built.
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
    /// @param art      the factions' crests and the leaders' art (ADR 0189)
    public static List<Widget> of(TournamentSetup setup, int cup, DeckPool decks, Roster roster,
                                  Calibration calibration, Texts texts, Function<Faction, String> factions,
                                  IntFunction<String> names, MenuArt art, Actions actions) {
        var lines = new ArrayList<Widget>();
        boolean modern = setup.mode() == Mode.MODERN;
        var title = new ArrayList<Widget>();
        title.add(new Text(texts.get(Msg.TOURNAMENT_TITLE), Attributes.NONE.classes("home-title")));
        if (!setup.modeFixed()) {
            title.add(ChoiceBar.of(MODE, List.of(new Choice<>(Mode.CLASSIC, modeId(Mode.CLASSIC),
                            texts.get(Msg.RANDOM_CLASSIC)), new Choice<>(Mode.MODERN, modeId(Mode.MODERN),
                            texts.get(Msg.RANDOM_MODERN))), setup.mode(), actions.mode(), "choice-mode"));
        }
        lines.add(new Row(title, Attributes.NONE.classes("home-title-row")));
        if (cup > 1) {
            lines.add(new Text(texts.get(Msg.TOURNAMENT_NEXT_CUP, cup), Attributes.NONE.classes("home-label")));
        }
        var side = new ArrayList<Widget>();
        var cups = new ArrayList<Choice<Optional<CupPreset>>>();
        for (var preset : CupPreset.values()) {
            cups.add(new Choice<>(Optional.of(preset), presetId(preset), TournamentTexts.name(preset, texts)));
        }
        cups.add(new Choice<>(Optional.empty(), CUSTOM, texts.get(Msg.CUP_CUSTOM)));
        side.add(field(texts.get(Msg.TOURNAMENT_CUP), ChoiceBar.of(CUPS, cups, setup.preset(),
                chosen -> chosen.ifPresentOrElse(actions.preset(), actions.customise()), "choice-small")));
        var custom = setup.custom();
        var rules = setup.preset().map(found -> TournamentTexts.rules(found.rules(), texts))
                .orElseGet(() -> TournamentTexts.rules(custom.field(), custom.rule(), custom.bracket(), custom.format(),
                        texts));
        side.add(new Text(rules, Attributes.NONE.id(RULES).classes("home-plaque")));
        if (setup.customised()) {
            side.addAll(CustomCupView.of(setup.custom(), roster, texts, factions, art, actions.edit()));
        }
        if (modern) {
            side.add(offFaction(setup, texts, actions));
            side.addAll(stakes(setup, texts, actions));
            if (setup.stakes().on()) {
                side.add(pot(setup, texts, names, actions));
            }
            var source = setup.source();
            side.add(new Text(cup == 1 ? texts.get(Msg.TOURNAMENT_MODERN_START, source.stock().copies().size(),
                    source.allowance()) : texts.get(Msg.TOURNAMENT_MODERN_NEXT, source.stock().size(),
                    source.allowance()), Attributes.NONE.id(MODERN_NOTE).classes("home-note")));
        }
        side.add(new Text(texts.get(Msg.TOURNAMENT_SEED, setup.seed()), Attributes.NONE.id(SEED).classes("home-note")));
        var places = new ArrayList<Widget>();
        for (int place = 0; place < setup.places().size(); place++) {
            places.add(place(setup, place, calibration, texts, factions, names, art, actions));
        }
        var lineup = List.<Widget>of(
                new Text(texts.get(Msg.TOURNAMENT_LINEUP), Attributes.NONE.classes("home-label")),
                new Scroll(List.of(new Row(places, Attributes.NONE.classes("tournament-places"))), ScrollAxis.VERTICAL,
                        Attributes.NONE.classes("tournament-places-scroll")));
        // the Cup and its rules at the left, the Lineup at the right (ADR 0186): one column overran the window
        // each side scrolls when it is longer than the window has room for: a custom Modern Cup with Stakes
        lines.add(new Row(List.of(
                new Scroll(List.of(new Column(side, Attributes.NONE.classes(CUP_SIDE))), ScrollAxis.VERTICAL,
                        Attributes.NONE.classes("tournament-side-scroll")),
                new Column(lineup, Attributes.NONE.classes(LINEUP_SIDE))), Attributes.NONE.classes(SETUP)));
        lines.add(new Button(texts.get(Msg.TOURNAMENT_ENTER), actions.enter()).disabled(!setup.ready(roster))
                .withAttributes(Attributes.NONE.id(ENTER).classes("primary", "home-wide")));
        return lines;
    }

    /// Place `place` of the Lineup (ADR 0189): its number, the crests of the factions it may take, and its
    /// faction's decks on a carousel; in Modern the deck built and Edit under them.
    private static Widget place(TournamentSetup setup, int place, Calibration calibration, Texts texts,
                                Function<Faction, String> factions, IntFunction<String> names, MenuArt art,
                                Actions actions) {
        boolean modern = setup.mode() == Mode.MODERN;
        var chosen = setup.places().get(place);
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.TOURNAMENT_SLOT, place + 1), Attributes.NONE.classes("home-label")));
        lines.add(CrestPicker.of(FactionCrests.of(setup.free(place), faction -> factionId(place, faction), factions, art),
                chosen.faction(), faction -> actions.faction().accept(place, faction), false, "crest-picker-small"));
        var shelf = setup.choices(chosen.faction());
        var slides = new ArrayList<DeckCarousel.Slide>();
        int shown = 0;
        for (var deck : shelf) {
            if (deck.id().equals(chosen.id())) {
                shown = slides.size();
            }
            var slide = RandomGameView.slide(deck, deckId(place, deck.id()), calibration, texts, names, art);
            slides.add(modern ? new DeckCarousel.Slide(slide.id(), slide.name(), slide.cover(), slide.leaderName(),
                    Optional.empty(), Optional.empty()) : slide);
        }
        lines.add(DeckCarousel.of(placeId(place), slides, shown, index -> actions.deck().accept(place, shelf.get(index)),
                art));
        if (modern) {
            lines.addAll(built(setup, place, texts, names, actions));
        }
        return new Column(lines, Attributes.NONE.id(placeId(place) + "-card").classes("tournament-place"));
    }

    /// A control under its label.
    private static Widget field(String label, Widget control) {
        return new Column(List.of(new Text(label, Attributes.NONE.classes("home-label")), control),
                Attributes.NONE.classes("home-field"));
    }

    /// The Modern Cup's `off-faction` bar, and under it the limit when the cards are limited.
    private static Widget offFaction(TournamentSetup setup, Texts texts, Actions actions) {
        var choices = new ArrayList<Choice<OffFaction>>();
        for (var value : OffFaction.values()) {
            choices.add(new Choice<>(value, offFactionId(value), texts.get(switch (value) {
                case FREE -> Msg.OFF_FACTION_FREE;
                case LIMITED -> Msg.OFF_FACTION_LIMITED_SHORT;
                case NONE -> Msg.OFF_FACTION_NONE;
            })));
        }
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.TOURNAMENT_OFF_FACTION), Attributes.NONE.classes("home-label")));
        lines.add(ChoiceBar.of(OFF_FACTION, choices, setup.offFaction(), actions.offFaction()));
        if (setup.offFaction() == OffFaction.LIMITED) {
            lines.add(new Text(texts.get(Msg.OFF_FACTION_LIMITED, OffFaction.LIMIT, OffFaction.COST),
                    Attributes.NONE.id(OFF_FACTION + "-limit").classes("home-note")));
        }
        return new Column(lines, Attributes.NONE.classes("home-field"));
    }

    /// The Modern Cup's Stakes: a switch, and with them on the Pot's band and the payout.
    private static List<Widget> stakes(TournamentSetup setup, Texts texts, Actions actions) {
        var rules = setup.stakes();
        var lines = new ArrayList<Widget>();
        var row = new ArrayList<Widget>();
        row.add(new Toggle(texts.get(Msg.TOURNAMENT_STAKES), rules.on(), null,
                on -> actions.stakes().accept(rules.withOn(on)), false, Attributes.NONE.id(STAKES).classes("home-switch")));
        if (rules.on()) {
            row.add(new Text(texts.get(Msg.TOURNAMENT_POT_BAND), Attributes.NONE.classes("home-label")));
            row.add(ChoiceBar.of(POT_BAND, ChoiceBar.choices(List.of(Band.values()), TournamentSetupView::potBandId,
                    Band::name), rules.pot(), band -> actions.stakes().accept(rules.withPot(band)), "choice-bands"));
        }
        lines.add(new Row(row, Attributes.NONE.classes("home-row")));
        if (rules.on()) {
            lines.add(field(texts.get(Msg.TOURNAMENT_PAYOUT), ChoiceBar.of(PAYOUT, ChoiceBar.choices(
                    List.of(Payout.values()), TournamentSetupView::payoutId,
                    value -> texts.get(value == Payout.SPLIT ? Msg.PAYOUT_SPLIT : Msg.PAYOUT_WINNER_TAKES_ALL)),
                    rules.payout(), value -> actions.stakes().accept(rules.withPayout(value)))));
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
                new Button("◀", () -> actions.potStep().accept(-1))
                        .withAttributes(Attributes.NONE.id(POT + "-previous").classes("arrow")),
                line,
                new Button("▶", () -> actions.potStep().accept(1))
                        .withAttributes(Attributes.NONE.id(POT + "-next").classes("arrow"))),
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
}
