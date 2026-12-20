package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.roster.build.CardRatings;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.ModernDecks;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.roster.build.search.DeckSearch;
import io.github.digitalsmile.tavern.roster.build.search.SearchSettings;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.AllowanceRules;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.DeckCheck;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.collection.Repair;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.lineup.DossierDecks;
import io.github.digitalsmile.tavern.tournament.play.SeatAgents;
import io.github.digitalsmile.tavern.tournament.play.SeriesPlayer;
import io.github.digitalsmile.tavern.tournament.run.store.RunStore;
import io.github.digitalsmile.tavern.tournament.score.SeriesPoints;
import io.github.digitalsmile.tavern.tournament.stake.ModernSeries;
import io.github.digitalsmile.tavern.tournament.stake.StakeChoices;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// What a [RunSession] works with (ADR 0168).
///
/// @param engine      the rules and the cards
/// @param roster      the Characters
/// @param decks       the deck pool
/// @param calibration the Characters' and decks' strengths
/// @param agents      who plays the Characters' Seats in the Cup's other Series: in the game the Characters
///                    themselves ([SeatAgents#characters])
/// @param profiles    the player's profile, whose Record each Match moves
/// @param runs        where the Run is kept
/// @param collectible the cards that may be in a deck: the Characters' Unbound pools come from them (ADR 0183)
/// @param search      how hard the Characters' Deck builder tests its swaps in a Modern Run (ADR 0187)
public record RunServices(Engine engine, Roster roster, DeckPool decks, Calibration calibration, SeatAgents agents,
                          ProfileStore profiles, RunStore runs, List<CardDef> collectible, SearchSettings search) {

    public RunServices {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(roster, "roster");
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(calibration, "calibration");
        Objects.requireNonNull(agents, "agents");
        Objects.requireNonNull(profiles, "profiles");
        Objects.requireNonNull(runs, "runs");
        collectible = List.copyOf(collectible);
        Objects.requireNonNull(search, "search");
    }

    /// The game's: the Characters play their Seats themselves, their iterations times `effort` (1 in the game),
    /// by their Budgets alone, without a clock, so a Cup replays exactly from its seed (ADR 0167).
    public RunServices(Engine engine, Roster roster, DeckPool decks, Calibration calibration, double effort,
                       ProfileStore profiles, RunStore runs, List<CardDef> collectible, SearchSettings search) {
        this(engine, roster, decks, calibration, SeatAgents.characters(engine, effort, null), profiles, runs,
                collectible, search);
    }

    /// How Characters build in a Modern Run, rated by the calibration's cards (ADR 0181).
    public CharacterDecks characterDecks() {
        return new CharacterDecks(engine.catalog(), RuleSet.STANDARD, CardRatings.of(calibration));
    }

    /// The decks built for the player: the starting deck a Modern Run suggests (ADR 0183).
    public ModernDecks modernDecks() {
        return new ModernDecks(characterDecks(), collectible);
    }

    /// The Starter pool of the deck pool's starter decks (ADR 0183).
    public StarterPool starterPool() {
        return StarterPool.of(decks, engine.catalog());
    }

    /// Checks the player's decks against their Collection and the Cup's rules (ADR 0183).
    public DeckCheck deckCheck() {
        return new DeckCheck(RuleSet.STANDARD);
    }

    /// How Characters stake and pay into a Pot (ADR 0185).
    public StakeChoices stakeChoices() {
        return new StakeChoices(characterDecks());
    }

    /// The Series of a Modern Cup under `offFaction` with `stakes` (ADR 0185), its Characters building by the
    /// greedy pass alone.
    public ModernSeries modernSeries(OffFaction offFaction, StakeRules stakes) {
        return modernSeries(offFaction, stakes, Optional.empty());
    }

    /// The Series of a Modern Cup under `offFaction` with `stakes`, its Characters' decks built by `search`
    /// (ADR 0187).
    public ModernSeries modernSeries(OffFaction offFaction, StakeRules stakes, Optional<DeckSearch> search) {
        return new ModernSeries(lineups(), characterDecks(), offFaction, stakes, search);
    }

    /// The Deck builder in full for a Modern Run seeded `seed`, its Matches on threads of its own (ADR 0187); none
    /// when the settings search nothing.
    public Optional<DeckSearch> deckSearch(long seed) {
        return search.on() ? Optional.of(new DeckSearch(engine, roster, decks, characterDecks(), search, seed,
                DeckSearch.background())) : Optional.empty();
    }

    /// The repair of the player's decks that lost cards (ADR 0185).
    public Repair repair() {
        return new Repair(engine.catalog(), RuleSet.STANDARD, starterPool());
    }

    /// The allowance numbers of a new Modern Run: game-flow 4.4's (ADR 0183).
    public AllowanceRules allowances() {
        return AllowanceRules.standard(RuleSet.STANDARD);
    }

    /// A new Modern Run of `seed` whose player starts with `decks`, built from the Starter pool (ADR 0184): their
    /// cards are the player's Collection, at a person's starting allowance.
    public Run modernRun(long seed, List<PredefinedDeck> decks) {
        var catalog = engine.catalog();
        return Run.modern(seed, Holdings.start(allowances(), CardCollection.person(decks.stream()
                .map(deck -> deck.deck(catalog)).toList(), starterPool())));
    }

    /// `character`'s Collection when it first enters a Cup of a Modern Run: its Predefined deck and its Unbound
    /// pool (game-flow 4.3, ADR 0181).
    public CardCollection collection(CharacterProfile character) {
        return CardCollection.character(character.deck().list(), characterDecks().pool(character, collectible));
    }

    CharacterLineups lineups() {
        return new CharacterLineups(decks, new DeckStrengths(calibration));
    }

    CharacterChoices choices() {
        return new CharacterChoices(new DeckStrengths(calibration));
    }

    /// The Dossiers' decks read as the pool's (ADR 0178).
    public DossierDecks dossierDecks() {
        return new DossierDecks(engine.catalog(), decks);
    }

    /// The background Series, their Seats played by `agents`.
    SeriesPlayer seriesPlayer() {
        return new SeriesPlayer(engine, lineups(), choices(), agents);
    }

    MatchReader reader() {
        return new MatchReader(engine, engine.catalog());
    }

    SeriesPoints points() {
        return new SeriesPoints(reader());
    }
}
