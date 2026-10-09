package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.Engine;

import java.util.Locale;

/// The deck pairs the console and the batch runner can use: player 0 Northern Realms, player 1
/// Nilfgaard.
public enum DeckSet {
    /// M1: synthetic vanilla units only.
    VANILLA,
    /// M2: scripted cards, values from the dump.
    SCRIPTED,
    /// M2 batch 4: the keyword cards (Poison, Seize, Deathblow, Grace, Crew, …).
    KEYWORDS,
    /// M2 batch 5: plain-ability cards, row choices and Create.
    STANDARD,
    /// M2 batch 6: artifacts, cooldowns, plays from other zones, Transform.
    UTILITY,
    /// The frozen starter decks (`cards.starter.StarterDecks`, ADR 0013).
    STARTER,
    /// M2 slice 8: Patience, Counters, evolve and Scenarios (ADR 0018).
    PROGRESS,
    /// M2 slice 9: Infused (ADR 0019).
    INFUSED,
    /// M2 slice 10: leader abilities, Renfri, the Merchants of Ofir stratagems (ADR 0020); the leader
    /// abilities and stratagems rotate with the match seed ([#deck0(long)]).
    LEADERS,
    /// M2 slice 11: the Neutral base set (ADR 0021).
    BASE_SET,
    /// M2 slice 12: singleton decks with Shupe's Day Off (ADR 0022).
    SHUPE,
    /// M2 slice 13: the Northern Realms and Nilfgaard base sets (ADR 0023).
    FACTION_BASE,
    /// M2 slice 14: the Crimson Curse set and the start placements (ADR 0024).
    CRIMSON_CURSE,
    /// M2 slice 15: the Way of the Witcher set (ADR 0027).
    WAY_OF_THE_WITCHER,
    /// M2 slice 16: the Iron Judgment set (ADR 0028).
    IRON_JUDGMENT,
    /// M2 slice 17: the Price of Power set (ADR 0029).
    PRICE_OF_POWER,
    /// M2 slice 18: the Uroboros set (ADR 0030).
    UROBOROS,
    /// M2 slice 19: the Cursed Toad set (ADR 0031).
    CURSED_TOAD,
    /// M2 slice 20: the Thronebreaker set (ADR 0032).
    THRONEBREAKER,
    /// M2 slice 21: the Master Mirror and Merchants of Ofir sets (ADR 0033).
    MIRROR_AND_OFIR,
    /// M2 slice 22: the last in-scope cards (ADR 0034).
    LAST_CARDS,
    /// M9: game-flow's deck pool (ADR 0098), a Northern Realms deck against a Nilfgaard one, the pair
    /// rotating with the match seed ([#deck0(long)]).
    ROSTER,
    /// The five factions' starter decks (ADR 0013, ADR 0109), each against each other, the ordered
    /// pair rotating with the match seed ([#deck0(long)]).
    STARTERS;

    public Deck deck0() {
        requireCardData();
        return switch (this) {
            case VANILLA -> DemoDecks.northernRealms();
            case SCRIPTED -> ScriptedDecks.northernRealms();
            case KEYWORDS -> KeywordDecks.northernRealms();
            case STANDARD -> StandardDecks.northernRealms();
            case UTILITY -> UtilityDecks.northernRealms();
            case STARTER -> StarterDecks.NORTHERN_REALMS.deck(ScriptedDecks.catalog());
            case PROGRESS -> ProgressDecks.northernRealms();
            case INFUSED -> InfusedDecks.northernRealms();
            case LEADERS -> LeaderDecks.northernRealms();
            case BASE_SET -> BaseSetDecks.northernRealms();
            case SHUPE -> ShupeDecks.northernRealms();
            case FACTION_BASE -> FactionBaseSetDecks.northernRealms();
            case CRIMSON_CURSE -> CrimsonCurseDecks.northernRealms();
            case WAY_OF_THE_WITCHER -> WayOfTheWitcherDecks.northernRealms();
            case IRON_JUDGMENT -> IronJudgmentDecks.northernRealms();
            case PRICE_OF_POWER -> PriceOfPowerDecks.northernRealms();
            case UROBOROS -> UroborosDecks.northernRealms();
            case CURSED_TOAD -> CursedToadDecks.northernRealms();
            case THRONEBREAKER -> ThronebreakerDecks.northernRealms();
            case MIRROR_AND_OFIR -> MirrorAndOfirDecks.northernRealms();
            case LAST_CARDS -> LastCardsDecks.northernRealms();
            case ROSTER -> roster(Faction.NORTHERN_REALMS, 0);
            case STARTERS -> starter(0, true);
        };
    }

    /// Player 0's deck for the match with `matchSeed`: [#deck0()], except for a set whose leader
    /// abilities or decks rotate.
    public Deck deck0(long matchSeed) {
        return switch (this) {
            case LEADERS -> LeaderDecks.northernRealms(matchSeed);
            case ROSTER -> roster(Faction.NORTHERN_REALMS, matchSeed);
            case STARTERS -> starter(matchSeed, true);
            default -> deck0();
        };
    }

    /// Player 1's deck for the match with `matchSeed` (see [#deck0(long)]).
    public Deck deck1(long matchSeed) {
        return switch (this) {
            case LEADERS -> LeaderDecks.nilfgaard(matchSeed);
            case ROSTER -> roster(Faction.NILFGAARD, matchSeed / 8);
            case STARTERS -> starter(matchSeed, false);
            default -> deck1();
        };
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

    public Deck deck1() {
        requireCardData();
        return switch (this) {
            case VANILLA -> DemoDecks.nilfgaard();
            case SCRIPTED -> ScriptedDecks.nilfgaard();
            case KEYWORDS -> KeywordDecks.nilfgaard();
            case STANDARD -> StandardDecks.nilfgaard();
            case UTILITY -> UtilityDecks.nilfgaard();
            case STARTER -> StarterDecks.NILFGAARD.deck(ScriptedDecks.catalog());
            case PROGRESS -> ProgressDecks.nilfgaard();
            case INFUSED -> InfusedDecks.nilfgaard();
            case LEADERS -> LeaderDecks.nilfgaard();
            case BASE_SET -> BaseSetDecks.nilfgaard();
            case SHUPE -> ShupeDecks.nilfgaard();
            case FACTION_BASE -> FactionBaseSetDecks.nilfgaard();
            case CRIMSON_CURSE -> CrimsonCurseDecks.nilfgaard();
            case WAY_OF_THE_WITCHER -> WayOfTheWitcherDecks.nilfgaard();
            case IRON_JUDGMENT -> IronJudgmentDecks.nilfgaard();
            case PRICE_OF_POWER -> PriceOfPowerDecks.nilfgaard();
            case UROBOROS -> UroborosDecks.nilfgaard();
            case CURSED_TOAD -> CursedToadDecks.nilfgaard();
            case THRONEBREAKER -> ThronebreakerDecks.nilfgaard();
            case MIRROR_AND_OFIR -> MirrorAndOfirDecks.nilfgaard();
            case LAST_CARDS -> LastCardsDecks.nilfgaard();
            case ROSTER -> roster(Faction.NILFGAARD, 0);
            case STARTERS -> starter(0, false);
        };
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
    /// @throws io.github.digitalsmile.gwent.cards.data.MissingCardDataException if there is no dump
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
