package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.roster.build.CardRatings;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.ModernDecks;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.ModernLineups;

import java.util.List;
import java.util.Optional;

/// The game's cards, Starter pool and Deck builder for the Modern Run tests (ADR 0183).
public final class ModernFixtures {

    public static final CardData DATA = CardData.standard();
    public static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();
    public static final CharacterDecks DECKS = new CharacterDecks(DATA.pool(), RuleSet.STANDARD, CardRatings.standard());
    public static final ModernDecks MODERN = new ModernDecks(DECKS, COLLECTIBLE);
    public static final StarterPool STARTER = StarterPool.of(DeckPool.standard(), DATA.pool());
    public static final AllowanceRules ALLOWANCE = AllowanceRules.standard(RuleSet.STANDARD);

    private ModernFixtures() {
    }

    /// The starting deck the Deck builder makes around the pool's deck `archetype` from the Starter pool, at a
    /// person's starting allowance under `offFaction`, as that deck holding it.
    public static PredefinedDeck starting(String archetype, OffFaction offFaction) {
        var deck = DeckPool.standard().find(archetype).orElseThrow();
        var built = MODERN.player(deck, STARTER.stock(RuleSet.STANDARD), new DeckRules(offFaction, ALLOWANCE.person()))
                .orElseThrow();
        return deck.withList(DeckList.of(built));
    }

    /// The standard Characters' Lineups out of `holdings` under `offFaction`, built by the greedy pass alone.
    public static ModernLineups lineups(Holdings holdings, OffFaction offFaction) {
        return new ModernLineups(CharacterLineups.standard(), DECKS, holdings, offFaction, Optional.empty());
    }

    /// A Run's start for a player whose starting decks are `decks`.
    public static Holdings start(PredefinedDeck... decks) {
        return Holdings.start(ALLOWANCE, CardCollection.person(List.of(decks).stream()
                .map(deck -> deck.deck(DATA.pool())).toList(), STARTER));
    }
}
