package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.tavern.net.lobby.run.RunSupport;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.Optional;

/// What a multiplayer `run`'s tests build their starting decks with (ADR 0231): the host's run support and Deck
/// validator over the game's cards.
public final class RunCards {

    public static final RunSupport SUPPORT = RunSupport.of(Tables.DATA.pool(), RuleSet.STANDARD, DeckPool.standard(),
            Calibration.standard(), Tables.COLLECTIBLE);

    private RunCards() {
    }

    /// The host's Deck validator of a lobby that plays `run`s.
    public static LineupCheck check() {
        return new LineupCheck(Tables.DATA.pool(), DeckPool.standard(), RuleSet.STANDARD, Optional.of(SUPPORT));
    }

    /// The starting deck the Deck builder suggests around the pool's deck `archetype` for `setup`: from the Starter
    /// pool at a person's starting allowance, under its `off-faction` value.
    public static Built starting(GameSetup setup, String archetype) {
        var deck = DeckPool.standard().find(archetype).orElseThrow();
        var stock = SUPPORT.starting(setup.terms().allowances()).collection().all();
        var built = SUPPORT.modernDecks().player(deck, stock, setup.deckRules(RuleSet.STANDARD)).orElseThrow();
        return new Built(deck.name(PredefinedDeck.ENGLISH), DeckList.of(built));
    }
}
