package io.github.digitalsmile.tavern.app.match.history;

import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The history strip keeps every card played by either side, the newest eight, as printed.
class PlayHistoryTest {

    private static final Lexicon LEXICON = new Lexicon(Texts.of(Language.ENGLISH), new CardNames(id -> "Card " + id, _ -> ""));

    @Test
    void unitsAndSpecialsPlayedCountSpawnsDoNot() {
        // p0: unit 10 on melee | p1: special 11 in the graveyard
        var state = Given.state().melee(0, TestCards.unit(10, 4)).graveyard(1, TestCards.special(11))
                .hand(0, TestCards.unit(12, 1)).hand(1, TestCards.unit(13, 1)).build();
        int unit = state.cards(0, Zone.MELEE)[0];
        int special = state.cards(1, Zone.GRAVEYARD)[0];
        List<Event> events = List.of(new TurnStarted(0), new CardPlayed(0, unit, 10, Row.MELEE, 0),
                new CardSpawned(9, 30, 0, Row.MELEE, 1), new SpecialPlayed(1, special, 11));
        var played = PlayHistory.of(events, Snapshot.of(state, Viewer.FIRST), CardCatalog.of(List.of()));
        assertEquals(List.of(unit, special), played.stream().map(Played::instance).toList());
        assertEquals(List.of(0, 1), played.stream().map(Played::side).toList());
        assertEquals(4, played.getFirst().printed().power());
        assertEquals(false, played.getLast().printed().unit());
    }

    @Test
    void theStripShowsTheNewestEightAsPrintedAndWhoseTheyWere() {
        var unit = new CardDetails.Stats(true, 4, 4, 0, 5, false);
        var special = new CardDetails.Stats(false, 0, 0, 0, 7, false);
        var played = new ArrayList<Played>();
        for (int i = 0; i < 10; i++) {
            played.add(new Played(i, i % 2 == 0 ? 10 : 11, i % 2, i % 2 == 0 ? unit : special));
        }
        var strip = PlayHistory.strip(played, 0, LEXICON);
        assertEquals(PlayHistory.SHOWN, strip.size());
        assertEquals(2, strip.getFirst().card().instance(), "the oldest of the newest eight first");
        assertEquals(9, strip.getLast().card().instance());
        assertEquals(TableSide.PLAYER, strip.getFirst().seat());
        assertEquals(TableSide.OPPONENT, strip.getLast().seat());
        assertEquals(4, strip.getFirst().card().stats().power(), "as printed");
        assertEquals("Card 10", strip.getFirst().card().name());
    }
}
