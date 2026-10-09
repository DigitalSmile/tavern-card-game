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
import io.github.digitalsmile.gwent.profile.record.Mode;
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
/// and Flaws, the player's deck by faction and name (adjust), Reroll and Play.
public final class RandomGameView {

    public static final String MODE_CLASSIC = "random-mode-classic";
    public static final String MODE_MODERN = "random-mode-modern";
    public static final String RATING = "random-rating";
    public static final String OPPONENT = "random-opponent";
    /// The rolled Character's avatar beside its lines (ADR 0136).
    public static final String AVATAR = "random-avatar";
    public static final String NONE = "random-none";
    public static final String REROLL = "random-reroll";
    public static final String PLAY = "random-play";

    /// What the page's controls do; the screen wraps each in its state change.
    ///
    /// @param tier    a Tier filter, or none
    /// @param faction a faction filter, or none
    /// @param deck    the player's deck chosen
    /// @param reroll  rolls anew
    /// @param play    starts the game
    public record Actions(Consumer<Optional<StrengthTier>> tier, Consumer<Optional<Faction>> faction,
                          Consumer<PredefinedDeck> deck, Runnable reroll, Runnable play) {

        public Actions {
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
    /// @param factions the factions' names
    /// @param avatars  the Characters' avatars: the rolled one's stands beside its lines
    public static List<Widget> of(RandomGameSetup setup, Roster roster, DeckPool decks, Texts texts,
                                  Function<Faction, String> factions, AvatarSet avatars, Actions actions) {
        var code = texts.language().code();
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.RANDOM_TITLE), Attributes.NONE.classes("home-title")));
        lines.add(new Row(List.of(
                new Button(texts.get(Msg.RANDOM_CLASSIC), () -> {
                }).disabled(true).withAttributes(Attributes.NONE.id(MODE_CLASSIC).classes("primary")),
                new Button(texts.get(Msg.NEW_GAME_LOCKED, texts.get(Msg.RANDOM_MODERN)), () -> {
                }).disabled(true).withAttributes(Attributes.NONE.id(MODE_MODERN).classes("outlined"))),
                Attributes.NONE.classes("home-row")));
        var rating = setup.record().ladders().rating(Mode.CLASSIC);
        lines.add(new Text(texts.get(Msg.RANDOM_RATING, rating.elo(), rating.band().number()),
                Attributes.NONE.id(RATING).classes("home-label")));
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
        lines.add(new Row(tiers, Attributes.NONE.classes("home-row")));
        var sides = new ArrayList<Widget>();
        sides.add(new Text(texts.get(Msg.RANDOM_FACTION), Attributes.NONE.classes("home-label")));
        sides.add(choice(texts.get(Msg.RANDOM_ANY), factionId(Optional.empty()), filters.faction().isEmpty(),
                () -> actions.faction().accept(Optional.empty())));
        for (var faction : roster.factions()) {
            sides.add(choice(factions.apply(faction), factionId(Optional.of(faction)),
                    filters.faction().equals(Optional.of(faction)), () -> actions.faction().accept(Optional.of(faction))));
        }
        lines.add(new Row(sides, Attributes.NONE.classes("home-row")));
        if (setup.roll().isEmpty()) {
            lines.add(new Text(texts.get(Msg.RANDOM_NONE), Attributes.NONE.id(NONE).classes("home-warning")));
            return lines;
        }
        var roll = setup.roll().get();
        var opponent = roll.opponent();
        lines.add(new Text(texts.get(Msg.RANDOM_OPPONENT), Attributes.NONE.classes("home-label")));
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
        var avatar = avatars.of(opponent);
        if (avatar.isEmpty()) {
            lines.addAll(who);
        } else {
            lines.add(new Row(List.of(AvatarView.of(avatar.get(), opponent.name().in(code), AVATAR, "home-avatar"),
                    new Column(who, Attributes.NONE.classes("home-character"))), Attributes.NONE.classes("home-row")));
        }
        lines.add(new Text(texts.get(Msg.RANDOM_YOUR_DECK), Attributes.NONE.classes("home-label")));
        var mine = roll.deck();
        var factionRow = new ArrayList<Widget>();
        for (var faction : decks.factions()) {
            factionRow.add(choice(factions.apply(faction), deckFactionId(faction), mine.faction() == faction,
                    () -> actions.deck().accept(decks.of(faction).getFirst())));
        }
        lines.add(new Row(factionRow, Attributes.NONE.classes("home-row")));
        var deckRow = new ArrayList<Widget>();
        for (var deck : decks.of(mine.faction())) {
            deckRow.add(choice(deck.name(code), deckId(deck.id()), deck.id().equals(mine.id()),
                    () -> actions.deck().accept(deck)));
        }
        lines.add(new Row(deckRow, Attributes.NONE.classes("home-leaders")));
        lines.add(new Row(List.of(
                new Button(texts.get(Msg.RANDOM_REROLL), actions.reroll())
                        .withAttributes(Attributes.NONE.id(REROLL).classes("outlined")),
                new Button(texts.get(Msg.RANDOM_PLAY), actions.play())
                        .withAttributes(Attributes.NONE.id(PLAY).classes("primary", "home-wide"))),
                Attributes.NONE.classes("home-row")));
        return lines;
    }

    private static Widget choice(String label, String id, boolean on, Runnable press) {
        return new Button(label, press).disabled(on).withAttributes(Attributes.NONE.id(id)
                .classes(on ? "primary" : "outlined"));
    }

    private static String word(Faction faction) {
        return faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
