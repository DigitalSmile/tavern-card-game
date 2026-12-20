package io.github.digitalsmile.tavern.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.DeckRecord;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.lineup.DossierDecks.Notes;
import io.github.digitalsmile.tavern.tournament.lineup.DossierDecks.Seen;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The Run hub's lines on the next opponent's Dossier (game-flow 7.3, ADR 0178).
class RunHubViewTest {

    private static final DeckList SOME = new DeckList(1, 2, List.of(3));

    private static PredefinedDeck deck(String id) {
        return DeckPool.standard().find(id).orElseThrow();
    }

    private static List<String> lines(Notes notes) {
        return RunHubView.dossier("Zyvik", notes, Texts.english()).stream().map(RunHubViewTest::text).toList();
    }

    private static String text(Widget widget) {
        return ((Text) widget).content();
    }

    @Test
    void aCharacterWhoNeverMetThePlayerSaysSo() {
        assertEquals(List.of("Zyvik has no Dossier on you yet."),
                lines(new Notes(0, Optional.empty(), Optional.empty(), List.of())));
    }

    @Test
    void theDossierShowsTheLastDeckAndTheLineupsRecords() {
        var notes = new Notes(3, Optional.of(SOME), Optional.of(deck("nr-siege")), List.of(
                new Seen(deck("nr-siege"), new DeckRecord(2, 1)), new Seen(deck("ng-knights"), new DeckRecord(1, 1))));
        var siege = deck("nr-siege").name("en");
        var knights = deck("ng-knights").name("en");
        assertEquals(List.of("Zyvik's Dossier: 3 matches against you", "Last saw you play " + siege,
                "Your decks in it: " + siege + " 1 of 2 won, " + knights + " 1 of 1 won"), lines(notes));
    }

    @Test
    void aDeckOfThePlayersOwnIsSaidSoAndACharacterWhoForgetsDecksSaysNothingOfThem() {
        assertEquals(List.of("Zyvik's Dossier: 1 matches against you", "Last saw you play a deck of your own"),
                lines(new Notes(1, Optional.of(SOME), Optional.empty(), List.of())));
        assertEquals(List.of("Zyvik's Dossier: 2 matches against you"),
                lines(new Notes(2, Optional.empty(), Optional.empty(), List.of())));
    }
}
