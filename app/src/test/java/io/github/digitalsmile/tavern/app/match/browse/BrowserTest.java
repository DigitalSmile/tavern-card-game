package io.github.digitalsmile.tavern.app.match.browse;

import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The graveyard browser shows a side's graveyard newest first, counts each filter and applies the
/// one on.
class BrowserTest {

    private static final Lexicon LEXICON = new Lexicon(Texts.of(Language.ENGLISH), new CardNames(id -> "Card " + id, _ -> ""));

    @Test
    void aGraveyardIsShownNewestFirstWithItsFiltersCounted() {
        // p0 graveyard: unit 10, special 11, unit 12 | p1 graveyard: artifact 13
        var state = Given.state().graveyard(0, TestCards.unit(10, 3), TestCards.special(11), TestCards.unit(12, 5))
                .graveyard(1, TestCards.artifact(13)).hand(0, TestCards.unit(20, 1)).hand(1, TestCards.unit(21, 1)).build();
        var mine = Browser.graveyard(Snapshot.of(state, Viewer.FIRST), 0, TableSide.PLAYER, CardFilter.ALL, LEXICON);
        assertEquals("Your graveyard (3)", mine.title());
        assertEquals(List.of(12, 11, 10), mine.cards().stream().map(PickCard::cardId).toList(), "newest first");
        assertEquals(List.of("All (3)", "Units (2)", "Specials (1)", "Artifacts (0)"), mine.filters());
        assertTrue(mine.cards().stream().allMatch(card -> card.action().isEmpty()), "a press inspects");
        assertEquals(List.of(12, 10), Browser.graveyard(Snapshot.of(state, Viewer.FIRST), 0, TableSide.PLAYER, CardFilter.UNITS, LEXICON).cards().stream()
                .map(PickCard::cardId).toList());
        var theirs = Browser.graveyard(Snapshot.of(state, Viewer.FIRST), 0, TableSide.OPPONENT, CardFilter.ALL, LEXICON);
        assertEquals("Enemy graveyard (1)", theirs.title());
        assertEquals(List.of(state.cards(1, Zone.GRAVEYARD)[0]), theirs.cards().stream().map(PickCard::instance).toList());
        assertTrue(Browser.graveyard(Snapshot.of(state, Viewer.FIRST), 0, TableSide.OPPONENT, CardFilter.SPECIALS, LEXICON).cards().isEmpty());
    }

    @Test
    void theFiltersSortTheTypes() {
        assertTrue(CardFilter.ALL.accepts(CardType.LEADER_ABILITY));
        assertTrue(CardFilter.SPECIALS.accepts(CardType.STRATAGEM));
        assertTrue(!CardFilter.UNITS.accepts(CardType.ARTIFACT));
        assertTrue(CardFilter.ARTIFACTS.accepts(CardType.ARTIFACT));
    }
}
