package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.ModernDecks;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.DeckCheck;
import io.github.digitalsmile.tavern.tournament.collection.DeckProblem;
import io.github.digitalsmile.tavern.tournament.collection.Holding;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeChoices;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/// Where the player's Modern decks come from on the Tournament's setup (game-flow 7.3, ADR 0184): the Starter
/// pool under the starting allowance for a Run's first Cup, the player's Collection under their allowance for
/// a later one. It suggests a deck around a Predefined deck's leader ability, as the Deck builder would build
/// it, and checks a deck against the cards and the allowance. It says which Unbound cards the player may pay
/// into a Pot (ADR 0186): those of the Collection the places' decks make for a new Run, the Collection's later.
///
/// @param decks     the Deck builder
/// @param stock     the cards the decks may hold
/// @param allowance the player's Provision allowance
/// @param check     the deck check
/// @param starter   the Starter pool, for a new Run whose Collection its decks make
/// @param unbound   the Collection's Unbound cards, for a later Cup
public record ModernSource(ModernDecks decks, CardStock stock, int allowance, DeckCheck check,
                           Optional<StarterPool> starter, CardStock unbound) {

    public ModernSource {
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(stock, "stock");
        Objects.requireNonNull(check, "check");
        Objects.requireNonNull(starter, "starter");
        Objects.requireNonNull(unbound, "unbound");
    }

    /// The Unbound cards the player holds when entering with `decks`: a new Run's Collection is its decks.
    public CardStock unbound(List<PredefinedDeck> decks) {
        var catalog = this.decks.decks().catalog();
        return starter.map(pool -> CardCollection.person(decks.stream().map(deck -> deck.deck(catalog)).toList(), pool)
                .unbound()).orElse(unbound);
    }

    /// The payments the player may choose among for a Pot of `band` when entering with `decks`.
    public List<Stake> potOptions(List<PredefinedDeck> decks, Band band) {
        return new StakeChoices(this.decks.decks()).options(band, unbound(decks));
    }

    /// The deck rules under `offFaction`.
    public DeckRules rules(OffFaction offFaction) {
        return new DeckRules(offFaction, allowance);
    }

    /// The deck the Deck builder suggests around `archetype` under `offFaction`, as that deck holding it; empty
    /// when the cards make none.
    public Optional<PredefinedDeck> suggest(PredefinedDeck archetype, OffFaction offFaction) {
        return decks.player(archetype, stock, rules(offFaction)).map(built -> archetype.withList(DeckList.of(built)));
    }

    /// The provisions `deck` spends under `offFaction`: its stratagem's and cards', and under `limited` one more
    /// for each Off-faction card.
    public int provisions(Deck deck, OffFaction offFaction) {
        var home = deck.leader().faction();
        int spent = 0;
        for (var card : Stream.concat(Stream.of(deck.stratagem()), deck.cards().stream()).toList()) {
            boolean off = card.faction() != home && card.faction() != Faction.NEUTRAL;
            spent += card.provision() + (off && offFaction == OffFaction.LIMITED ? OffFaction.COST : 0);
        }
        return spent;
    }

    /// What keeps `deck` out under `offFaction`; empty when nothing does.
    public List<DeckProblem> problems(PredefinedDeck deck, OffFaction offFaction) {
        var holding = new Holding(new CardCollection(CardStock.EMPTY, stock), allowance);
        return check.problems(deck.deck(decks.decks().catalog()), holding, offFaction);
    }
}
