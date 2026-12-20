package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.collection.DeckProblem;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/// The Tournament's setup page as the player fills it in (game-flow 7.3, ADR 0169): the Cup, a preset or a
/// custom one (ADR 0177), a deck for each place of its Lineup, each of another faction, and the Run's seed.
/// The places start on the first decks of the first factions, so a preset Cup can be entered at once. The
/// custom Cup is kept while a preset is chosen, so going back to it finds it as it was.
///
/// In Modern (ADR 0184) the Mode is chosen for a Run's first Cup and kept for the next ones, and each Cup has its
/// `off-faction` value. A place's faction and deck then choose the leader ability the deck is built around:
/// the place holds the deck the [ModernSource] suggests around it, which the player may edit in the deck
/// builder. Changing a place, the Mode or the `off-faction` value suggests its decks anew.
///
/// A Modern Cup has its Stakes (ADR 0186): on or off, the Pot's band (the preset's, until the player picks
/// another) and the payout; and the player chooses the card they pay into the Pot among their Unbound cards of
/// its band.
public final class TournamentSetup {

    private final DeckPool decks;
    private final long seed;
    private final boolean modeFixed;
    private final ModernSource source;
    private Mode mode;
    private OffFaction offFaction = OffFaction.FREE;
    private StakeRules stakes = StakeRules.standard(CupPreset.TAVERN_CUP.rules());
    private int potChoice;
    private Optional<CupPreset> preset = Optional.of(CupPreset.TAVERN_CUP);
    private CustomCup custom = CustomCup.DEFAULT;
    private final List<PredefinedDeck> lineup = new ArrayList<>();

    /// A Classic setup without Modern decks: a Classic Run's next Cup.
    ///
    /// @param decks the deck pool
    /// @param seed  the Run's seed, or the next Cup's
    public TournamentSetup(DeckPool decks, long seed) {
        this(decks, seed, Optional.of(Mode.CLASSIC), Optional.empty());
    }

    /// @param decks  the deck pool
    /// @param seed   the Run's seed, or the next Cup's
    /// @param fixed  the Run's Mode for its next Cup; empty for a new Run, which chooses it
    /// @param source where Modern decks come from; needed unless the Mode is fixed to Classic
    public TournamentSetup(DeckPool decks, long seed, Optional<Mode> fixed, Optional<ModernSource> source) {
        this.decks = Objects.requireNonNull(decks, "decks");
        this.seed = seed;
        this.modeFixed = fixed.isPresent();
        this.mode = fixed.orElse(Mode.CLASSIC);
        if (source.isEmpty() && !fixed.equals(Optional.of(Mode.CLASSIC))) {
            throw new IllegalArgumentException("a setup that may be Modern needs its decks' source");
        }
        this.source = source.orElse(null);
        fill();
    }

    /// Classic or Modern.
    public Mode mode() {
        return mode;
    }

    /// Whether the Mode is the Run's already: only a Run's first Cup chooses it.
    public boolean modeFixed() {
        return modeFixed;
    }

    /// Chooses the Mode of a new Run; the places start again.
    ///
    /// @throws IllegalStateException when the Run's Mode is fixed
    public void mode(Mode value) {
        if (modeFixed && value != mode) {
            throw new IllegalStateException("the Run is " + mode);
        }
        mode = Objects.requireNonNull(value, "value");
        lineup.clear();
        fill();
    }

    /// The Cup's `off-faction` value: `none` in Classic.
    public OffFaction offFaction() {
        return mode == Mode.MODERN ? offFaction : OffFaction.NONE;
    }

    /// Chooses the Modern Cup's `off-faction` value; its decks are suggested anew.
    public void offFaction(OffFaction value) {
        offFaction = Objects.requireNonNull(value, "value");
        for (int place = 0; place < lineup.size(); place++) {
            lineup.set(place, suggested(lineup.get(place)));
        }
    }

    /// The Modern Cup's Stakes; off in Classic.
    public StakeRules stakes() {
        return mode == Mode.MODERN ? stakes : StakeRules.OFF;
    }

    /// Sets the Modern Cup's Stakes.
    public void stakes(StakeRules value) {
        stakes = Objects.requireNonNull(value, "value");
    }

    /// The payments the player may choose among for the Pot; none in Classic or with Stakes off.
    public List<Stake> potOptions() {
        var rules = stakes();
        return rules.on() ? source().potOptions(lineup, rules.pot()) : List.of();
    }

    /// The payment chosen; empty when the player has none to make.
    public Optional<Stake> pot() {
        var options = potOptions();
        return options.isEmpty() ? Optional.empty() : Optional.of(options.get(Math.floorMod(potChoice, options.size())));
    }

    /// Steps the payment chosen by `step`, going round.
    public void potStep(int step) {
        potChoice += step;
    }

    /// Where Modern decks come from.
    ///
    /// @throws IllegalStateException in a Classic Run
    public ModernSource source() {
        if (source == null) {
            throw new IllegalStateException("a Classic Run builds no deck");
        }
        return source;
    }

    /// What keeps the deck of place `place` out of a Modern Cup; empty in Classic or when nothing does.
    public List<DeckProblem> problems(int place) {
        return mode == Mode.MODERN ? source().problems(lineup.get(place), offFaction) : List.of();
    }

    /// Whether place `place` of a Modern Cup holds no deck of the player's: the cards made none around its
    /// leader ability, so it holds the pool's deck, which cannot be entered.
    public boolean unbuilt(int place) {
        var deck = lineup.get(place);
        return mode == Mode.MODERN && decks.find(deck.id()).map(pooled -> pooled.list().equals(deck.list())).orElse(false)
                && !problems(place).isEmpty();
    }

    /// Puts the deck `list`, edited in the deck builder, in place `place`: the deck built around its leader
    /// ability.
    ///
    /// @throws IllegalArgumentException when no deck of the pool has that leader ability, or another place
    ///                                  holds its faction
    public void edited(int place, DeckList list) {
        var archetype = decks.archetype(list.leaderId())
                .orElseThrow(() -> new IllegalArgumentException("no deck around leader " + list.leaderId()));
        for (int other = 0; other < lineup.size(); other++) {
            if (other != place && lineup.get(other).faction() == archetype.faction()) {
                throw new IllegalArgumentException("place " + other + " holds " + archetype.faction());
            }
        }
        lineup.set(place, archetype.withList(list));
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

    /// Whether the Cup can be entered: a preset, or a custom Cup `roster` can fill; in Modern every place's
    /// deck without a problem.
    public boolean ready(Roster roster) {
        boolean decksReady = true;
        for (int place = 0; place < lineup.size(); place++) {
            decksReady &= problems(place).isEmpty();
        }
        return (preset.isPresent() || custom.ready(roster)) && decksReady;
    }

    /// The decks in the Lineup's places, in order.
    public List<PredefinedDeck> places() {
        return List.copyOf(lineup);
    }

    /// Chooses `value`, keeping as many of the chosen decks as its Lineup holds.
    public void choose(CupPreset value) {
        preset = Optional.of(value);
        stakes = stakes.withPot(StakeRules.standard(value.rules()).pot());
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
        deck(place, choices(faction).getFirst());
    }

    /// The decks a place of `faction` chooses from: the faction's Predefined decks in Classic; in Modern its
    /// archetype decks, one for each leader ability (a starter shares its leader with one of them).
    public List<PredefinedDeck> choices(Faction faction) {
        return decks.of(faction).stream().filter(deck -> mode == Mode.CLASSIC || !deck.starter()).toList();
    }

    /// Puts `deck` in place `place`, in Modern the deck suggested around it; a place holding its faction takes
    /// this place's deck.
    public void deck(int place, PredefinedDeck deck) {
        var before = lineup.get(place);
        for (int other = 0; other < lineup.size(); other++) {
            if (other != place && lineup.get(other).faction() == deck.faction()) {
                lineup.set(other, before);
            }
        }
        lineup.set(place, suggested(deck));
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
                lineup.add(suggested(choices(faction).getFirst()));
            }
        }
    }

    /// `deck` as a place holds it: the pool's deck in Classic, in Modern the deck suggested around it, or the
    /// pool's deck when the cards make none (its problems say why).
    private PredefinedDeck suggested(PredefinedDeck deck) {
        var pooled = decks.find(deck.id()).orElse(deck);
        return mode == Mode.MODERN ? source().suggest(pooled, offFaction).orElse(pooled) : pooled;
    }
}
