package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.app.deck.NewDeckView;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The ids [FlowIds] makes for the pages' repeated elements, which the tests and the stylesheet name.
class FlowIdsTest {

    @Test
    void freePlaysIdsNameTheSideAndTheChoice() {
        assertEquals("free-yours-2", FlowIds.choiceId("yours", 2));
        assertEquals("free-theirs-decks", FlowIds.decksId("theirs"));
        assertEquals("free-yours-faction-northern-realms", FlowIds.factionId("yours", Faction.NORTHERN_REALMS));
        assertEquals("free-ai-lookahead", FlowIds.tierId(Tier.LOOKAHEAD));
    }

    @Test
    void theRecordsAndTheNewDecksIdsNameTheirEntry() {
        assertEquals("records-classic", FlowIds.ladderId(Mode.CLASSIC));
        assertEquals("records-dossier-geralt", FlowIds.dossierId("geralt"));
        assertEquals(NewDeckView.leaderId(201), FlowIds.leaderId(201));
    }
}
