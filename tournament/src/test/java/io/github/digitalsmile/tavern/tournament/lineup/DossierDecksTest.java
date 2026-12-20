package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.DeckRecord;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;
import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.tournament.lineup.DossierDecks.Seen;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// A Dossier's decks read as the pool's, and the Bans they make (game-flow 7.3, ADR 0178).
@Tag("data")
class DossierDecksTest {

    private static final DossierDecks DECKS = new DossierDecks(CardData.standard().pool(), DeckPool.standard());
    private static final List<MemoryKey> REMEMBERS = List.of(MemoryKey.DECKLIST);

    private static PredefinedDeck deck(String id) {
        return DeckPool.standard().find(id).orElseThrow();
    }

    /// The Dossier after the player played `deck` (as `list`) to `outcome`.
    private static Dossier played(Dossier dossier, DeckList list, Outcome outcome) {
        return dossier.record(new MatchRead(0, outcome, 2, 0, 5, new Observation(list, Map.of(), OptionalInt.empty(),
                0, Map.of(), List.of())), REMEMBERS);
    }

    @Test
    void aPoolDeckIsKnownWhateverOrderItWasDealtIn() {
        // given: the player won with Siege, its cards in reverse
        var list = DECKS.list(deck("nr-siege"));
        var reversed = new DeckList(list.leaderId(), list.stratagemId(), list.cardIds().reversed());
        var dossier = played(Dossier.EMPTY, reversed, Outcome.PLAYER_0_WINS);
        // then
        assertEquals(new DeckRecord(1, 1), DECKS.record(dossier, deck("nr-siege")));
        assertEquals(DeckRecord.EMPTY, DECKS.record(dossier, deck("ng-knights")));
        assertEquals(Optional.of(deck("nr-siege")), DECKS.lastKnown(dossier));
        assertEquals(Optional.empty(), DECKS.lastKnown(Dossier.EMPTY));
        var own = played(dossier, new DeckList(list.leaderId(), list.stratagemId(), list.cardIds().subList(1,
                list.cardIds().size())), Outcome.PLAYER_1_WINS);
        assertEquals(Optional.empty(), DECKS.lastKnown(own), "a deck of the player's own");
    }

    @Test
    void theNotesListTheLineupsDecksTheDossierSaw() {
        var dossier = played(played(Dossier.EMPTY, DECKS.list(deck("ng-knights")), Outcome.PLAYER_0_WINS),
                DECKS.list(deck("nr-siege")), Outcome.PLAYER_1_WINS);
        var notes = DECKS.notes(dossier, new Lineup(List.of(deck("nr-siege"), deck("mo-swarm"), deck("ng-knights"))));
        assertEquals(2, notes.matches());
        assertEquals(Optional.of(deck("nr-siege")), notes.known());
        assertEquals(List.of(new Seen(deck("nr-siege"), new DeckRecord(1, 0)),
                new Seen(deck("ng-knights"), new DeckRecord(1, 1))), notes.lineup());
    }

    @Test
    void theCharacterBansTheDeckWithTheBestRecordElseTheStrongest() {
        // given: Siege the strongest, Knights won with once of two, Swarm once of one, Pirates never
        var strengths = new DeckStrengths(new Calibration(Map.of(), Map.of("nr-siege", 1700, "ng-knights", 1500,
                "mo-swarm", 1400, "sk-pirates", 1450), Map.of(), 40, 40));
        var choices = new CharacterChoices(strengths);
        var lineup = new Lineup(List.of(deck("nr-siege"), deck("ng-knights"), deck("mo-swarm"), deck("sk-pirates")));
        Map<String, DeckRecord> records = Map.of("ng-knights", new DeckRecord(2, 1), "mo-swarm", new DeckRecord(1, 1),
                "sk-pirates", new DeckRecord(3, 0));
        // then: Swarm's is the best share
        assertEquals(deck("mo-swarm"), choices.ban(lineup, found -> records.getOrDefault(found.id(), DeckRecord.EMPTY)));
        // a tie of shares goes to the most wins, then the strength
        Map<String, DeckRecord> tied = Map.of("ng-knights", new DeckRecord(2, 2), "mo-swarm", new DeckRecord(1, 1));
        assertEquals(deck("ng-knights"), choices.ban(lineup, found -> tied.getOrDefault(found.id(), DeckRecord.EMPTY)));
        Map<String, DeckRecord> even = Map.of("sk-pirates", new DeckRecord(1, 1), "mo-swarm", new DeckRecord(1, 1));
        assertEquals(deck("sk-pirates"), choices.ban(lineup, found -> even.getOrDefault(found.id(), DeckRecord.EMPTY)));
        // and with no win in the Dossier, the strongest
        assertEquals(deck("nr-siege"), choices.ban(lineup, found -> found.id().equals("sk-pirates")
                ? new DeckRecord(3, 0) : DeckRecord.EMPTY));
        assertEquals(choices.ban(lineup), choices.ban(lineup, found -> DeckRecord.EMPTY));
    }
}
