package io.github.digitalsmile.gwent.app.tournament;

import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.ModernDecks;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.tournament.collection.CardCollection;
import io.github.digitalsmile.gwent.tournament.collection.DeckCheck;
import io.github.digitalsmile.gwent.tournament.collection.DeckProblem;
import io.github.digitalsmile.gwent.tournament.collection.Holding;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/// Where the player's Modern decks come from on the Tournament's setup (game-flow 7.3, ADR 0184): the Starter
/// pool under the starting allowance for a Run's first Cup, the player's Collection under their allowance for
/// a later one. It suggests a deck around a Predefined deck's leader ability, as the Deck builder would build
/// it, and checks a deck against the cards and the allowance.
///
/// @param decks     the Deck builder
/// @param stock     the cards the decks may hold
/// @param allowance the player's Provision allowance
/// @param check     the deck check
public record ModernSource(ModernDecks decks, CardStock stock, int allowance, DeckCheck check) {

    public ModernSource {
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(stock, "stock");
        Objects.requireNonNull(check, "check");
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
