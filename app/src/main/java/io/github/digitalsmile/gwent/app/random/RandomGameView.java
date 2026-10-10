package io.github.digitalsmile.gwent.app.random;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.panel.Versus;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/// The Random game page (game-flow 7.4, ADR 0101): Classic (Modern to come), the player's rating, the
/// Tier and faction filters, the rolled opponent beside its avatar (ADR 0136) with its Signature rules
/// and Flaws, the player's deck by faction and name (adjust), Reroll and Play. The player's rating and
/// deck and the opponent's filters, Character and Reroll stand on two sides (ADR 0137).
public final class RandomGameView {

    public static final String MODE_CLASSIC = "random-mode-classic";
    public static final String MODE_MODERN = "random-mode-modern";
    public static final String RATING = "random-rating";
    public static final String OPPONENT = "random-opponent";
    /// The player's side and the opponent's (ADR 0137).
    public static final String YOURS = "random-side-yours";
    public static final String THEIRS = "random-side-theirs";
    /// The rolled Character's avatar beside its lines (ADR 0136).
    public static final String AVATAR = "random-avatar";
    public static final String NONE = "random-none";
    public static final String REROLL = "random-reroll";
    public static final String PLAY = "random-play";
    /// The line that says what the decks' numbers are.
    public static final String STRENGTH = "random-deck-strength";
    /// In Modern, the line that says how the player's deck is made (ADR 0182).
    public static final String MODERN_DECK = "random-modern-deck";
    /// The average deck's strength: the decks' round-robin rates them around it.
    static final int AVERAGE_DECK = 1500;

    /// What the page's controls do; the screen wraps each in its state change.
    ///
    /// @param mode    the Mode chosen (ADR 0182)
    /// @param tier    a Tier filter, or none
    /// @param faction a faction filter, or none
    /// @param deck    the player's deck chosen; in Modern the archetype the deck is built around
    /// @param reroll  rolls anew
    /// @param play    starts the game
    public record Actions(Consumer<Mode> mode, Consumer<Optional<StrengthTier>> tier, Consumer<Optional<Faction>> faction,
                          Consumer<PredefinedDeck> deck, Runnable reroll, Runnable play) {

        public Actions {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(tier, "tier");
            Objects.requireNonNull(faction, "faction");
            Objects.requireNonNull(deck, "deck");
            Objects.requireNonNull(reroll, "reroll");
            Objects.requireNonNull(play, "play");
        }
    }

    private RandomGameView() {
    }

    /// The id of the Tier filter's button for `tier`, `any` for none.
    public static String tierId(Optional<StrengthTier> tier) {
        return "random-tier-" + tier.map(found -> found.name().toLowerCase(Locale.ROOT)).orElse("any");
    }

    /// The id of the faction filter's button for `faction`, `any` for none.
    public static String factionId(Optional<Faction> faction) {
        return "random-faction-" + faction.map(RandomGameView::word).orElse("any");
    }

    /// The id of the button that gives the player the faction's first deck.
    public static String deckFactionId(Faction faction) {
        return "random-deck-faction-" + word(faction);
    }

    /// The id of the button that gives the player the Predefined deck `id`.
    public static String deckId(String id) {
        return "random-deck-" + id;
    }

    /// The opponent's Signature rule `index`, and with `flaw-` its Flaws.
    public static String traitId(String kind, int index) {
        return "random-" + kind + "-" + index;
    }

    /// The page's lines.
    ///
    /// @param factions    the factions' names
    /// @param avatars     the Characters' avatars: the rolled one's stands beside its lines
    /// @param calibration the decks' strengths, shown on their buttons (ADR 0165)
    public static List<Widget> of(RandomGameSetup setup, Roster roster, DeckPool decks, Calibration calibration,
                                  Texts texts, Function<Faction, String> factions, AvatarSet avatars, Actions actions) {
        var code = texts.language().code();
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.RANDOM_TITLE), Attributes.NONE.classes("home-title")));
        var mode = setup.mode();
        lines.add(new Row(List.of(
                choice(texts.get(Msg.RANDOM_CLASSIC), MODE_CLASSIC, mode == Mode.CLASSIC,
                        () -> actions.mode().accept(Mode.CLASSIC)),
                choice(texts.get(Msg.RANDOM_MODERN), MODE_MODERN, mode == Mode.MODERN,
                        () -> actions.mode().accept(Mode.MODERN))),
                Attributes.NONE.classes("home-row")));
        // The two sides apart (ADR 0137): the player's rating and deck at the left in blue, the
        // opponent's filters, the rolled Character and Reroll at the right in red.
        var yours = new ArrayList<Widget>();
        var rating = setup.record().ladders().rating(mode);
        yours.add(new Text(texts.get(mode == Mode.CLASSIC ? Msg.RANDOM_RATING : Msg.RANDOM_RATING_MODERN, rating.elo(),
                rating.band().number()),
                Attributes.NONE.id(RATING).classes("home-label")));
        var theirs = new ArrayList<Widget>();
        var filters = setup.filters();
        var tiers = new ArrayList<Widget>();
        tiers.add(new Text(texts.get(Msg.RANDOM_TIER), Attributes.NONE.classes("home-label")));
        var present = roster.all().stream().map(character -> character.tier()).distinct().sorted().toList();
        tiers.add(choice(texts.get(Msg.RANDOM_ANY), tierId(Optional.empty()), filters.tier().isEmpty(),
                () -> actions.tier().accept(Optional.empty())));
        for (var tier : present) {
            tiers.add(choice(tier.name(), tierId(Optional.of(tier)), filters.tier().equals(Optional.of(tier)),
                    () -> actions.tier().accept(Optional.of(tier))));
        }
        theirs.add(new Row(tiers, Attributes.NONE.classes("home-row")));
        theirs.add(new Text(texts.get(Msg.RANDOM_FACTION), Attributes.NONE.classes("home-label")));
        var sides = new ArrayList<Widget>();
        sides.add(choice(texts.get(Msg.RANDOM_ANY), factionId(Optional.empty()), filters.faction().isEmpty(),
                () -> actions.faction().accept(Optional.empty())));
        for (var faction : roster.factions()) {
            sides.add(choice(factions.apply(faction), factionId(Optional.of(faction)),
                    filters.faction().equals(Optional.of(faction)), () -> actions.faction().accept(Optional.of(faction))));
        }
        theirs.add(new Row(sides, Attributes.NONE.classes("home-row")));
        if (setup.roll().isEmpty()) {
            theirs.add(new Text(texts.get(Msg.RANDOM_NONE), Attributes.NONE.id(NONE).classes("home-warning")));
            lines.add(Versus.of(Versus.side(Versus.Side.YOURS, YOURS, texts, yours),
                    Versus.side(Versus.Side.THEIRS, THEIRS, texts, theirs), texts));
            return lines;
        }
        var roll = setup.roll().get();
        var opponent = roll.opponent();
        var who = new ArrayList<Widget>();
        who.add(new Text(texts.get(Msg.FREE_CHARACTER_NOTE, opponent.name().in(code), opponent.title().in(code),
                opponent.tier().number(), opponent.deck().name(code)),
                Attributes.NONE.id(OPPONENT).classes("home-deck-name")));
        for (int i = 0; i < opponent.signature().size(); i++) {
            who.add(new Text(texts.get(Msg.RANDOM_SIGNATURE, opponent.signature().get(i).text().in(code)),
                    Attributes.NONE.id(traitId("signature", i)).classes("home-note")));
        }
        for (int i = 0; i < opponent.flaws().size(); i++) {
            who.add(new Text(texts.get(Msg.RANDOM_FLAW, opponent.flaws().get(i).text().in(code)),
                    Attributes.NONE.id(traitId("flaw", i)).classes("home-note")));
        }
        who.add(new Button(texts.get(Msg.RANDOM_REROLL), actions.reroll())
                .withAttributes(Attributes.NONE.id(REROLL).classes("outlined")));
        var avatar = avatars.of(opponent);
        if (avatar.isEmpty()) {
            theirs.addAll(who);
        } else {
            theirs.add(new Row(List.of(AvatarView.of(avatar.get(), opponent.name().in(code), AVATAR, "home-avatar"),
                    new Column(who, Attributes.NONE.classes("home-character"))), Attributes.NONE.classes("home-avatar-row")));
        }
        yours.add(new Text(texts.get(Msg.RANDOM_YOUR_DECK), Attributes.NONE.classes("home-label")));
        var mine = roll.deck();
        var factionRow = new ArrayList<Widget>();
        for (var faction : decks.factions()) {
            factionRow.add(choice(factions.apply(faction), deckFactionId(faction), mine.faction() == faction,
                    () -> actions.deck().accept(decks.of(faction).getFirst())));
        }
        yours.add(new Row(factionRow, Attributes.NONE.classes("home-row")));
        var deckRow = new ArrayList<Widget>();
        for (var deck : decks.of(mine.faction())) {
            deckRow.add(choice(deckLabel(deck, calibration, texts), deckId(deck.id()), deck.id().equals(mine.id()),
                    () -> actions.deck().accept(deck)));
        }
        yours.add(new Row(deckRow, Attributes.NONE.classes("home-leaders")));
        if (mode == Mode.MODERN) {
            yours.add(new Text(texts.get(Msg.RANDOM_MODERN_DECK, mine.name(code)), Attributes.NONE.id(MODERN_DECK)
                    .classes("home-note")));
        }
        if (decks.of(mine.faction()).stream().anyMatch(deck -> calibration.deck(deck.id()).isPresent())) {
            yours.add(new Text(texts.get(Msg.RANDOM_DECK_STRENGTH, AVERAGE_DECK),
                    Attributes.NONE.id(STRENGTH).classes("home-note")));
        }
        lines.add(Versus.of(Versus.side(Versus.Side.YOURS, YOURS, texts, yours),
                Versus.side(Versus.Side.THEIRS, THEIRS, texts, theirs), texts));
        lines.add(new Button(texts.get(Msg.RANDOM_PLAY), actions.play())
                .withAttributes(Attributes.NONE.id(PLAY).classes("primary", "home-wide")));
        return lines;
    }

    /// The button's words for `deck`: its name, and its strength when the calibration measured it.
    public static String deckLabel(PredefinedDeck deck, Calibration calibration, Texts texts) {
        var name = deck.name(texts.language().code());
        var strength = calibration.deck(deck.id());
        return strength.isPresent() ? texts.get(Msg.RANDOM_DECK, name, strength.getAsInt()) : name;
    }

    private static Widget choice(String label, String id, boolean on, Runnable press) {
        return new Button(label, press).disabled(on).withAttributes(Attributes.NONE.id(id)
                .classes(on ? "primary" : "outlined"));
    }

    private static String word(Faction faction) {
        return faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
