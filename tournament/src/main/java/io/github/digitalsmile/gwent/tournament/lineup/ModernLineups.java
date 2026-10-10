package io.github.digitalsmile.gwent.tournament.lineup;

import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.CharacterDecks;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.tournament.collection.Holding;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/// A Character's Lineup in a Modern Run's Cup (game-flow 7.3: "the same decks as Bound cores on loan for the
/// Cup, each rebuilt by the Deck builder with the Character's Unbound cards", ADR 0183). The decks are its
/// Classic Lineup's; each is rebuilt from its own cards and the Character's Unbound cards, around its leader
/// ability and stratagem, with that deck's ratings and taste at the Character's `μ`, under the Cup's
/// `off-faction` value and the Character's allowance. A deck the Deck builder cannot make stays as it is
/// (game-flow 4.3: "a Character never drops below its Predefined deck"), and so does every deck of a Tier that
/// does not build.
///
/// The Lineups follow from the Holdings as they stood at the Cup's start, so each is built once and the
/// Cup's Series replay from its seed.
public final class ModernLineups implements LineupSource {

    private final CharacterLineups classic;
    private final CharacterDecks decks;
    private final Holdings holdings;
    private final OffFaction offFaction;
    private final Map<String, Lineup> built = new ConcurrentHashMap<>();

    /// @param classic    the Characters' Classic Lineups, whose decks are rebuilt
    /// @param decks      how Characters build
    /// @param holdings   what every entrant of the Cup holds
    /// @param offFaction the Cup's `off-faction` value
    public ModernLineups(CharacterLineups classic, CharacterDecks decks, Holdings holdings, OffFaction offFaction) {
        this.classic = Objects.requireNonNull(classic, "classic");
        this.decks = Objects.requireNonNull(decks, "decks");
        this.holdings = Objects.requireNonNull(holdings, "holdings");
        this.offFaction = Objects.requireNonNull(offFaction, "offFaction");
    }

    @Override
    public Lineup of(CharacterProfile character, int size) {
        return built.computeIfAbsent(character.id() + "/" + size, _ -> {
            var holding = holdings.of(new Entrant.Seated(character));
            return new Lineup(classic.of(character, size).decks().stream()
                    .map(deck -> rebuilt(character, deck, holding)).toList());
        });
    }

    private PredefinedDeck rebuilt(CharacterProfile character, PredefinedDeck deck, Holding holding) {
        var stock = CardStock.of(deck.list()).plus(holding.collection().unbound());
        var rules = new DeckRules(offFaction, holding.allowance());
        return decks.deck(character, deck, stock, rules).map(found -> deck.withList(DeckList.of(found))).orElse(deck);
    }
}
