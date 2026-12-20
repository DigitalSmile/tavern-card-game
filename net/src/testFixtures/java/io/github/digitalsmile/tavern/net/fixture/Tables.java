package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.net.client.Joining;
import io.github.digitalsmile.tavern.net.protocol.CardFingerprint;
import io.github.digitalsmile.tavern.net.protocol.Identity;
import io.github.digitalsmile.tavern.net.transport.Transport;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.net.InetSocketAddress;
import java.util.List;

/// The game's cards and the two first-release starter decks, loaded once for the module's tests.
public final class Tables {

    public static final CardData DATA = CardData.standard();
    public static final List<CardDef> CARDS = DATA.pool().entries().map(PoolEntry::def).toList();
    /// The cards that may be in a deck: a `run`'s Characters' pools come from them (ADR 0231).
    public static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();
    public static final String FINGERPRINT = CardFingerprint.of(CARDS);
    public static final Deck NORTHERN = StarterDecks.NORTHERN_REALMS.deck(DATA.pool());
    public static final Deck NILFGAARD = StarterDecks.NILFGAARD.deck(DATA.pool());
    /// Long enough for a whole match on a busy machine.
    public static final int SECONDS = 120;

    private Tables() {
    }

    public static Engine engine() {
        return new Engine(ScriptRegistry.standard(), DATA.pool());
    }

    /// The Northern Realms starter against `theirs`.
    public static MatchSetup setup(long seed, Deck theirs) {
        return new MatchSetup(RuleSet.STANDARD, seed, NORTHERN, theirs);
    }

    public static MatchSetup setup(long seed) {
        return setup(seed, NILFGAARD);
    }

    /// Joining `address` over plain TCP as `identity`.
    public static Joining joining(InetSocketAddress address, Identity identity) {
        return joining(Transport.PLAIN, address, identity);
    }

    public static Joining joining(Transport transport, InetSocketAddress address, Identity identity) {
        return Joining.of(transport, address, identity, CARDS);
    }
}
