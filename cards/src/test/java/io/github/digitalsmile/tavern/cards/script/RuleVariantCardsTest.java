package io.github.digitalsmile.tavern.cards.script;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.TESHAM_MUTNA_SWORD;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.TRISS_METEOR_SHOWER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.SPOTTER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.BRONWEN_THE_BOLD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The card-level rule variants of ADR 0036 (docs/rules.md D15, D16, D18), each with the variant off
/// (the standard rules) and on. Shupe's variant (D13) is in `ShupeCardsTest`.
@Tag("data")
class RuleVariantCardsTest {

    private static Given given(boolean on, RuleVariant variant) {
        return Given.state().rules(on ? RuleSet.STANDARD.with(variant) : RuleSet.STANDARD);
    }

    @Test
    void bleedingCountsAsAStatusOnlyWithTheVariant() {
        for (boolean on : new boolean[]{false, true}) {
            // p0: 0 sword, 1 | p1: 2 (30) Locked, Poisoned and Bleeding melee, 3
            var state = given(on, RuleVariant.BLEEDING_AND_VITALITY_ARE_STATUSES)
                    .hand(0, card(TESHAM_MUTNA_SWORD), unit(1, 1)).melee(1, unit(2, 30)).hand(1, unit(3, 1)).build();
            state.addStatus(2, Status.LOCK);
            state.addStatus(2, Status.POISON);
            state.setVitality(2, -2);
            special(state, 0);
            choose(state, 2);
            assertEquals(on ? 30 - 4 * 5 : 30 - 3 * 5, state.power(2), "variant " + on);
        }
    }

    @Test
    void halvesRoundUpOnlyWithTheVariant() {
        for (boolean on : new boolean[]{false, true}) {
            // p0: 0 triss, 1 | p1: 2 (5) melee, 3
            var state = given(on, RuleVariant.HALVES_ROUND_UP)
                    .hand(0, card(TRISS_METEOR_SHOWER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
            play(state, 0, Row.MELEE);
            choose(state, new RowRef(1, Row.MELEE).code());
            assertEquals(on ? 5 - 3 : 5 - 2, state.power(2), "variant " + on);
        }
    }

    @Test
    void spotterSkipsPrintedImmunityInTheDeckOnlyWithTheVariant() {
        for (boolean on : new boolean[]{false, true}) {
            // p0: 0 spotter, 1 | p1: deck 2 (1), 3 bronwen (Immunity), 4 (2) top, 5
            GameState state = given(on, RuleVariant.IMMUNITY_IN_DECK).hand(0, card(SPOTTER), unit(1, 1))
                    .deck(1, unit(2, 1), card(BRONWEN_THE_BOLD), unit(4, 2)).hand(1, unit(5, 1)).build();
            play(state, 0, Row.MELEE);
            assertEquals(on ? List.of(4, 2) : List.of(4, 3, 2), options(state), "variant " + on);
        }
    }
}
