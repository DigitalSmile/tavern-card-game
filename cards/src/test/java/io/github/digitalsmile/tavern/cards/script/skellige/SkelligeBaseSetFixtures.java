package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;

/// Test cards the Skellige base-set tests share.
final class SkelligeBaseSetFixtures {

    private SkelligeBaseSetFixtures() {
    }

    /// A bronze Neutral unit.
    static CardDef neutral(int id, int power) {
        return unit(id, power, Faction.NEUTRAL, CardColor.BRONZE, 4);
    }
}
