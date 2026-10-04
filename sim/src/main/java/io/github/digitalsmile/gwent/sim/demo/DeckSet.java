package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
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
    INFUSED;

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
        };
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

    /// `vanilla`, `scripted`, `keywords`, `standard`, `utility`, `starter`, `progress` or `infused`, case-insensitive.
    public static DeckSet parse(String text) {
        return valueOf(text.strip().toUpperCase(Locale.ROOT));
    }
}
