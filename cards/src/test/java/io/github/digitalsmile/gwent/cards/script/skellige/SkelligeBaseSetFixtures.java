package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;

/// Test cards the Skellige base-set tests share.
final class SkelligeBaseSetFixtures {

    private SkelligeBaseSetFixtures() {
    }

    /// A bronze Neutral unit.
    static CardDef neutral(int id, int power) {
        return unit(id, power, Faction.NEUTRAL, CardColor.BRONZE, 4);
    }
}
