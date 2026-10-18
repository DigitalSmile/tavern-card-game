package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsMasterMirrorCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// Northern Realms cards of M2 slice 21 (the Master Mirror set, ADR 0033). Ids: player 0's cards in the
/// order added, then player 1's.
@Tag("data")
class NorthernRealmsMasterMirrorCardsTest {

    @Test
    void amphibiousAssaultPlaysACheapFactionUnitBoostedByTheSavings() {
        // p0: 0 assault, 1, deck 2 (cost 4), 3 (Neutral), 4 (cost 10) | p1: 5
        var state = Given.state().hand(0, card(AMPHIBIOUS_ASSAULT), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1, Faction.NEUTRAL, CardColor.BRONZE, 4),
                        unit(4, 1, Faction.NORTHERN_REALMS, CardColor.GOLD, 10))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(1 + 5, state.power(2));
    }

    @Test
    void kingBelohunRaisesWeakPlaysToFiveOrSixWithDevotion() {
        // p0: 0 belohun melee, 1 (2), 2 | p1: 3, 4
        var devoted = Given.state().melee(0, card(KING_BELOHUN)).hand(0, unit(1, 2), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(devoted, 1, Row.MELEE);
        play(devoted, 3, Row.MELEE);
        assertEquals(List.of(6, 1), List.of(devoted.power(1), devoted.power(3)));

        // p0: 0 belohun melee, 1 (2), 2 (Neutral) | p1: 3
        var neutral = Given.state().melee(0, card(KING_BELOHUN))
                .hand(0, unit(1, 2), unit(2, 1, Faction.NEUTRAL, CardColor.BRONZE, 4)).hand(1, unit(3, 1)).build();
        play(neutral, 1, Row.MELEE);
        assertEquals(5, neutral.power(1));
    }
}
