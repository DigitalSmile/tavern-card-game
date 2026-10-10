package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.pool.PoolEntry;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.util.List;

/// The headless table the Run tests play the player's Matches on: a Character stands in for the player in
/// the first Seat, at a fiftieth of its Budget like the Characters across.
final class RunFixtures {

    static final CardData DATA = CardData.standard();
    static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    static final double EFFORT = 0.02;
    static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();

    private RunFixtures() {
    }

    static CharacterProfile character(String id) {
        return Roster.standard().find(id).orElseThrow();
    }

    /// A Match of `plan` with `standIn` in the player's Seat, from its saved start when it has one, played
    /// for at most `actions` actions.
    static MatchHost host(MatchPlan plan, CharacterProfile standIn) {
        var catalog = ENGINE.catalog();
        var setup = new MatchSetup(RuleSet.STANDARD, plan.seed(), plan.playerDeck().deck(catalog),
                plan.opponentDeck().deck(catalog));
        return MatchHost.builder(ENGINE, setup)
                .seat(Seat.FIRST, new CharacterOccupant(standIn.withDeck(plan.playerDeck()).agent(ENGINE, plan.seed() + 1,
                        Dossier.EMPTY, EFFORT, null)))
                .seat(Seat.SECOND, new CharacterOccupant(plan.opponent().agent(ENGINE, plan.seed() + 2, Dossier.EMPTY,
                        EFFORT, null)))
                .resume(plan.resume().map(saved -> saved.replay().actions()).orElse(List.of()))
                .start();
    }

    static DeckPool decks() {
        return DeckPool.standard();
    }
}
