package io.github.digitalsmile.gwent.tournament.lineup;

import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.CharacterDecks;
import io.github.digitalsmile.gwent.roster.build.DeckBuilding;
import io.github.digitalsmile.gwent.roster.build.search.DeckSearch;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.tournament.collection.Holding;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/// A Character's Lineup in a Modern Run's Cup (game-flow 7.3: "the same decks as Bound cores on loan for the
/// Cup, each rebuilt by the Deck builder with the Character's Unbound cards", ADR 0183). The decks are its
/// Classic Lineup's; each is rebuilt from its own cards and the Character's Unbound cards, around its leader
/// ability and stratagem, with that deck's ratings and taste at the Character's `μ`, under the Cup's
/// `off-faction` value and the Character's allowance. A deck the Deck builder cannot make stays as it is
/// (game-flow 4.3: "a Character never drops below its Predefined deck"), and so does every deck of a Tier that
/// does not build.
///
/// The Lineups follow from the Holdings they are made of, so each is built once and the Cup's Series replay from
/// its seed.
///
/// With a [DeckSearch] (ADR 0187) the decks come from the Deck builder in full: the greedy pass, the search pass
/// of T3 and up, and against the player the tech slots of a T4 that remembers the player's deck (its `decklist`
/// Dossier key). A Lineup waits for its decks; [#ready] tells whether it would.
public final class ModernLineups implements LineupSource {

    private final CharacterLineups classic;
    private final CharacterDecks decks;
    private final Holdings holdings;
    private final OffFaction offFaction;
    private final Optional<DeckSearch> search;
    private final Map<String, Lineup> built = new ConcurrentHashMap<>();

    /// @param classic    the Characters' Classic Lineups, whose decks are rebuilt
    /// @param decks      how Characters build
    /// @param holdings   what every entrant of the Cup holds
    /// @param offFaction the Cup's `off-faction` value
    public ModernLineups(CharacterLineups classic, CharacterDecks decks, Holdings holdings, OffFaction offFaction) {
        this(classic, decks, holdings, offFaction, Optional.empty());
    }

    /// Like the Lineups above, their decks built by `search` when there is one.
    public ModernLineups(CharacterLineups classic, CharacterDecks decks, Holdings holdings, OffFaction offFaction,
                         Optional<DeckSearch> search) {
        this.classic = Objects.requireNonNull(classic, "classic");
        this.decks = Objects.requireNonNull(decks, "decks");
        this.holdings = Objects.requireNonNull(holdings, "holdings");
        this.offFaction = Objects.requireNonNull(offFaction, "offFaction");
        this.search = Objects.requireNonNull(search, "search");
    }

    @Override
    public Lineup of(CharacterProfile character, int size) {
        return lineup(character, size, Optional.empty());
    }

    @Override
    public Lineup against(CharacterProfile character, int size, Dossier known) {
        return lineup(character, size, known(character, known));
    }

    /// Whether `character`'s Lineup of `size` against the player `known` describes is built, so [#against] would
    /// not wait; starts building it if not. Always without a search.
    public boolean ready(CharacterProfile character, int size, Dossier known) {
        if (search.isEmpty() || built.containsKey(key(character, size, known(character, known)))) {
            return true;
        }
        var requests = requests(character, size, known(character, known));
        requests.forEach(request -> search.get().start(request));
        return requests.stream().allMatch(request -> search.get().ready(request));
    }

    private Lineup lineup(CharacterProfile character, int size, Optional<DeckList> against) {
        return built.computeIfAbsent(key(character, size, against), _ -> {
            var requests = requests(character, size, against);
            if (search.isPresent()) {
                requests.forEach(request -> search.get().start(request));
            }
            return new Lineup(requests.stream().map(this::rebuilt).toList());
        });
    }

    /// The player's deck `known` holds, when `character` builds against it: a Tier with tech slots that
    /// remembers the list.
    private static Optional<DeckList> known(CharacterProfile character, Dossier known) {
        return DeckBuilding.of(character.tier()).techSlots() > 0 && character.memory().contains(MemoryKey.DECKLIST)
                ? known.decklist() : Optional.empty();
    }

    private static String key(CharacterProfile character, int size, Optional<DeckList> against) {
        return character.id() + "/" + size + against.map(list -> "/" + list).orElse("");
    }

    private List<DeckSearch.Request> requests(CharacterProfile character, int size, Optional<DeckList> against) {
        var holding = holdings.of(new Entrant.Seated(character));
        return classic.of(character, size).decks().stream().map(deck -> request(character, deck, holding, against))
                .toList();
    }

    private DeckSearch.Request request(CharacterProfile character, PredefinedDeck deck, Holding holding,
                                       Optional<DeckList> against) {
        var stock = CardStock.of(deck.list()).plus(holding.collection().unbound());
        return new DeckSearch.Request(character, deck, stock, new DeckRules(offFaction, holding.allowance()), against);
    }

    private PredefinedDeck rebuilt(DeckSearch.Request request) {
        var deck = request.archetype();
        var found = search.isPresent() ? search.get().deck(request)
                : decks.deck(request.character(), deck, request.stock(), request.rules());
        return found.map(made -> deck.withList(DeckList.of(made))).orElse(deck);
    }
}
