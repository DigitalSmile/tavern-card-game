package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;

import java.util.Locale;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/// The deck pairs the console and the batch runner can use: player 0 Northern Realms, player 1
/// Nilfgaard. Each set carries its two decks, built when asked for; a set whose leader abilities or decks
/// rotate builds them from the match seed.
public enum DeckSet {
    /// Synthetic vanilla units only.
    VANILLA(DemoDecks::northernRealms, DemoDecks::nilfgaard),
    /// Scripted cards, values from the dump.
    SCRIPTED(ScriptedDecks::northernRealms, ScriptedDecks::nilfgaard),
    /// The keyword cards (Poison, Seize, Deathblow, Grace, Crew, …).
    KEYWORDS(KeywordDecks::northernRealms, KeywordDecks::nilfgaard),
    /// Plain-ability cards, row choices and Create.
    STANDARD(StandardDecks::northernRealms, StandardDecks::nilfgaard),
    /// Artifacts, cooldowns, plays from other zones, Transform.
    UTILITY(UtilityDecks::northernRealms, UtilityDecks::nilfgaard),
    /// The frozen starter decks (`cards.starter.StarterDecks`, ADR 0013).
    STARTER(() -> StarterDecks.NORTHERN_REALMS.deck(ScriptedDecks.catalog()),
            () -> StarterDecks.NILFGAARD.deck(ScriptedDecks.catalog())),
    /// Patience, Counters, evolve and Scenarios (ADR 0018).
    PROGRESS(ProgressDecks::northernRealms, ProgressDecks::nilfgaard),
    /// Infused (ADR 0019).
    INFUSED(InfusedDecks::northernRealms, InfusedDecks::nilfgaard),
    /// Leader abilities, Renfri, the Merchants of Ofir stratagems (ADR 0020); the leader
    /// abilities and stratagems rotate with the match seed ([#deck0(long)]).
    LEADERS(seed -> LeaderDecks.northernRealms(seed), seed -> LeaderDecks.nilfgaard(seed)),
    /// The Neutral base set (ADR 0021).
    BASE_SET(BaseSetDecks::northernRealms, BaseSetDecks::nilfgaard),
    /// Singleton decks with Shupe's Day Off (ADR 0022).
    SHUPE(ShupeDecks::northernRealms, ShupeDecks::nilfgaard),
    /// The Northern Realms and Nilfgaard base sets (ADR 0023).
    FACTION_BASE(FactionBaseSetDecks::northernRealms, FactionBaseSetDecks::nilfgaard),
    /// The Crimson Curse set and the start placements (ADR 0024).
    CRIMSON_CURSE(CrimsonCurseDecks::northernRealms, CrimsonCurseDecks::nilfgaard),
    /// The Way of the Witcher set (ADR 0027).
    WAY_OF_THE_WITCHER(WayOfTheWitcherDecks::northernRealms, WayOfTheWitcherDecks::nilfgaard),
    /// The Iron Judgment set (ADR 0028).
    IRON_JUDGMENT(IronJudgmentDecks::northernRealms, IronJudgmentDecks::nilfgaard),
    /// The Price of Power set (ADR 0029).
    PRICE_OF_POWER(PriceOfPowerDecks::northernRealms, PriceOfPowerDecks::nilfgaard),
    /// The Uroboros set (ADR 0030).
    UROBOROS(UroborosDecks::northernRealms, UroborosDecks::nilfgaard),
    /// The Cursed Toad set (ADR 0031).
    CURSED_TOAD(CursedToadDecks::northernRealms, CursedToadDecks::nilfgaard),
    /// The Thronebreaker set (ADR 0032).
    THRONEBREAKER(ThronebreakerDecks::northernRealms, ThronebreakerDecks::nilfgaard),
    /// The Master Mirror and Merchants of Ofir sets (ADR 0033).
    MIRROR_AND_OFIR(MirrorAndOfirDecks::northernRealms, MirrorAndOfirDecks::nilfgaard),
    /// The last Neutral, Northern Realms and Nilfgaard cards scripted (ADR 0034).
    LAST_CARDS(LastCardsDecks::northernRealms, LastCardsDecks::nilfgaard),
    /// Game-flow's deck pool (ADR 0098), a Northern Realms deck against a Nilfgaard one, the pair
    /// rotating with the match seed ([#deck0(long)]): player 1's changes every eighth seed.
    ROSTER(seed -> roster(Faction.NORTHERN_REALMS, seed), seed -> roster(Faction.NILFGAARD, seed / 8)),
    /// The five factions' starter decks (ADR 0013, ADR 0109), each against each other, the ordered
    /// pair rotating with the match seed ([#deck0(long)]).
    STARTERS(seed -> starter(seed, true), seed -> starter(seed, false));

    /// Player 0's and player 1's deck for a match seed.
    private final LongFunction<Deck> deck0;
    private final LongFunction<Deck> deck1;

    /// A set whose decks rotate with the match seed; its fixed decks are those of seed 0.
    DeckSet(LongFunction<Deck> deck0, LongFunction<Deck> deck1) {
        this.deck0 = deck0;
        this.deck1 = deck1;
    }

    /// A set of two fixed decks.
    DeckSet(Supplier<Deck> deck0, Supplier<Deck> deck1) {
        this(_ -> deck0.get(), _ -> deck1.get());
    }

    /// Player 0's deck: the one of match seed 0 for a set whose decks rotate.
    public Deck deck0() {
        return deck0(0);
    }

    /// Player 0's deck for the match with `matchSeed`: [#deck0()], except for a set whose leader
    /// abilities or decks rotate.
    public Deck deck0(long matchSeed) {
        requireCardData();
        return deck0.apply(matchSeed);
    }

    /// Player 1's deck for the match with `matchSeed` (see [#deck0(long)]).
    public Deck deck1(long matchSeed) {
        requireCardData();
        return deck1.apply(matchSeed);
    }

    /// Player 1's deck: the one of match seed 0 for a set whose decks rotate.
    public Deck deck1() {
        return deck1(0);
    }

    /// The starter deck `seed` picks for player 0 (`first`) or player 1: the ordered pairs of distinct
    /// starters, in turn.
    private static Deck starter(long seed, boolean first) {
        var starters = StarterDecks.all();
        int others = starters.size() - 1;
        int pair = Math.floorMod(seed, starters.size() * others);
        int mine = pair / others;
        int theirs = pair % others;
        if (theirs >= mine) {
            theirs++;
        }
        return starters.get(first ? mine : theirs).deck(ScriptedDecks.catalog());
    }

    /// The pool's deck of `faction` that `seed` picks.
    private static Deck roster(Faction faction, long seed) {
        var decks = DeckPool.standard().of(faction);
        return decks.get(Math.floorMod(seed, decks.size())).deck(ScriptedDecks.catalog());
    }

    public CardCatalog catalog() {
        requireCardData();
        return this == VANILLA ? DemoDecks.catalog() : ScriptedDecks.catalog();
    }

    /// An engine that knows this set's scripts.
    public Engine engine() {
        requireCardData();
        return this == VANILLA ? new Engine() : new Engine(ScriptedDecks.registry(), catalog());
    }

    public String name(int cardId) {
        requireCardData();
        return this == VANILLA ? DemoDecks.name(cardId) : ScriptedDecks.name(cardId);
    }

    /// Every set but the synthetic vanilla one is made of real cards, whose values come from the
    /// dump (ADR 0017). Loading it here first makes a missing dump fail with its own message,
    /// not inside the deck classes' initialisers.
    ///
    /// @throws io.github.digitalsmile.tavern.cards.data.MissingCardDataException if there is no dump
    private void requireCardData() {
        if (this != VANILLA) {
            CardData.standard();
        }
    }

    /// `vanilla`, `scripted`, `keywords`, `standard`, `utility`, `starter`, `progress`, `infused`,
    /// `leaders`, `base-set`, `shupe`, `faction-base`, `crimson-curse`, `way-of-the-witcher`, `iron-judgment`,
    /// `price-of-power`, `uroboros`, `cursed-toad`, `thronebreaker`, `mirror-and-ofir`, `last-cards`, `roster` or
    /// `starters`, case-insensitive.
    public static DeckSet parse(String text) {
        return valueOf(text.strip().toUpperCase(Locale.ROOT).replace('-', '_'));
    }
}
