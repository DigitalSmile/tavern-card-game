package io.github.digitalsmile.gwent.app.tournament;

import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.CustomCup;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/// The Tournament's setup page as the player fills it in (game-flow 7.3, ADR 0169): the Cup, a preset or a
/// custom one (ADR 0177), a deck for each place of its Lineup, each of another faction, and the Run's seed.
/// The places start on the first decks of the first factions, so a preset Cup can be entered at once. The
/// custom Cup is kept while a preset is chosen, so going back to it finds it as it was.
public final class TournamentSetup {

    private final DeckPool decks;
    private final long seed;
    private Optional<CupPreset> preset = Optional.of(CupPreset.TAVERN_CUP);
    private CustomCup custom = CustomCup.DEFAULT;
    private final List<PredefinedDeck> lineup = new ArrayList<>();

    /// @param decks the deck pool
    /// @param seed  the Run's seed, or the next Cup's
    public TournamentSetup(DeckPool decks, long seed) {
        this.decks = Objects.requireNonNull(decks, "decks");
        this.seed = seed;
        fill();
    }

    /// The preset chosen; empty when the Cup is custom.
    public Optional<CupPreset> preset() {
        return preset;
    }

    /// The custom Cup as edited so far.
    public CustomCup custom() {
        return custom;
    }

    /// Whether the Cup is the custom one.
    public boolean customised() {
        return preset.isEmpty();
    }

    public long seed() {
        return seed;
    }

    /// The Cup's rules.
    ///
    /// @throws IllegalArgumentException when the custom Cup's hand-picked field is not full
    public CupRules rules() {
        return preset.map(CupPreset::rules).orElseGet(custom::rules);
    }

    /// Every Series of the Cup.
    public SeriesFormat format() {
        return preset.map(found -> found.rules().format()).orElseGet(custom::format);
    }

    /// Whether the Cup can be entered: a preset, or a custom Cup `roster` can fill.
    public boolean ready(Roster roster) {
        return preset.isPresent() || custom.ready(roster);
    }

    /// The decks in the Lineup's places, in order.
    public List<PredefinedDeck> places() {
        return List.copyOf(lineup);
    }

    /// Chooses `value`, keeping as many of the chosen decks as its Lineup holds.
    public void choose(CupPreset value) {
        preset = Optional.of(value);
        fill();
    }

    /// Chooses the custom Cup.
    public void customise() {
        preset = Optional.empty();
        fill();
    }

    /// Changes the custom Cup by `change`, which chooses it.
    public void edit(UnaryOperator<CustomCup> change) {
        custom = Objects.requireNonNull(change.apply(custom), "change");
        customise();
    }

    /// Puts `faction`'s first deck in place `place`; a faction another place holds swaps with it.
    public void faction(int place, Faction faction) {
        deck(place, decks.of(faction).getFirst());
    }

    /// Puts `deck` in place `place`; a place holding its faction takes this place's deck.
    public void deck(int place, PredefinedDeck deck) {
        var before = lineup.get(place);
        for (int other = 0; other < lineup.size(); other++) {
            if (other != place && lineup.get(other).faction() == deck.faction()) {
                lineup.set(other, before);
            }
        }
        lineup.set(place, deck);
    }

    /// The factions no other place than `place` holds.
    public List<Faction> free(int place) {
        return decks.factions().stream().filter(faction -> faction == lineup.get(place).faction()
                || lineup.stream().noneMatch(deck -> deck.faction() == faction)).toList();
    }

    /// The Lineup the places make.
    public Lineup lineup() {
        return new Lineup(lineup);
    }

    /// The deck in place `place`.
    public Optional<PredefinedDeck> at(int place) {
        return place < lineup.size() ? Optional.of(lineup.get(place)) : Optional.empty();
    }

    private void fill() {
        int size = format().lineup();
        while (lineup.size() > size) {
            lineup.removeLast();
        }
        for (var faction : decks.factions()) {
            if (lineup.size() == size) {
                break;
            }
            if (lineup.stream().noneMatch(deck -> deck.faction() == faction)) {
                lineup.add(decks.of(faction).getFirst());
            }
        }
    }
}
