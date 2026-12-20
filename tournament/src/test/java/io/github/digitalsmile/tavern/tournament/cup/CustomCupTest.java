package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup.Opponents;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A custom Cup as the setup page edits it (game-flow 7.3, ADR 0177).
class CustomCupTest {

    private static final Roster ROSTER = Roster.standard();

    private static CharacterProfile character(String id) {
        return ROSTER.find(id).orElseThrow();
    }

    @Test
    void theDefaultIsASmallLeagueOfTavernCharactersAndNoPreset() {
        var rules = CustomCup.DEFAULT.rules();
        assertEquals(new CupRules(4, new FieldRule.ByTier(new TierRange(StrengthTier.T1, StrengthTier.T2)),
                BracketKind.LEAGUE, SeriesFormat.BO1), rules);
        assertEquals(Optional.empty(), CupPreset.of(rules));
        assertTrue(CustomCup.DEFAULT.ready(ROSTER));
    }

    @Test
    void theLineupIsTheWinsTheSeriesNeedsAndTheBans() {
        var cup = CustomCup.DEFAULT.withLength(5).withBans(1);
        assertEquals(SeriesFormat.BO5, cup.format(), "the Masters' four decks, one Ban");
        assertEquals(new SeriesFormat(3, 4, 2), cup.withLength(3).withBans(2).format());
        assertEquals(3, CustomCup.maxBans(3), "five decks at most, two left");
        assertEquals(4, CustomCup.maxBans(1));
        assertEquals(2, CustomCup.maxBans(5));
        assertEquals(2, CustomCup.DEFAULT.withLength(1).withBans(4).withLength(5).bans(), "cut to what a Bo5 allows");
        assertThrows(IllegalArgumentException.class, () -> cup.withBans(3));
        assertThrows(IllegalArgumentException.class, () -> cup.withLength(2));
    }

    @Test
    void aLeagueIsOfFourSixOrEightAndAKnockoutOfFourEightOrSixteen() {
        assertThrows(IllegalArgumentException.class, () -> CustomCup.DEFAULT.withField(16));
        var sixteen = CustomCup.DEFAULT.withBracket(BracketKind.KNOCKOUT).withField(16);
        assertEquals(16, sixteen.rules().field());
        assertThrows(IllegalArgumentException.class, () -> sixteen.withBracket(BracketKind.LEAGUE));
        var six = CustomCup.DEFAULT.withField(6);
        assertEquals(6, six.rules().field(), "a league of six (ADR 0188)");
        assertThrows(IllegalArgumentException.class, () -> six.withBracket(BracketKind.KNOCKOUT));
        assertThrows(IllegalArgumentException.class, () -> CustomCup.DEFAULT.withField(5));
    }

    @Test
    void theTierRangeStaysInOrder() {
        var cup = CustomCup.DEFAULT.withLowest(StrengthTier.T3);
        assertEquals(new TierRange(StrengthTier.T3, StrengthTier.T3), cup.tiers(), "the top rises with the bottom");
        assertEquals(new TierRange(StrengthTier.T1, StrengthTier.T1), cup.withHighest(StrengthTier.T1).tiers(),
                "the bottom falls with the top");
        assertEquals(new TierRange(StrengthTier.T3, StrengthTier.T4), cup.withHighest(StrengthTier.T4).tiers());
    }

    @Test
    void aFieldTheRosterCannotFillIsNotReady() {
        // given: a field of sixteen Skellige Characters of T1–T2
        var cup = CustomCup.DEFAULT.withBracket(BracketKind.KNOCKOUT).withField(16)
                .withFaction(Optional.of(Faction.SKELLIGE));
        // then
        int fit = cup.candidates(ROSTER);
        assertTrue(fit < 15, "Skellige has ten Characters in all: " + fit);
        assertFalse(cup.ready(ROSTER));
        assertEquals(ROSTER.all().size(), cup.withOpponents(Opponents.ANYONE).candidates(ROSTER));
        assertTrue(cup.withOpponents(Opponents.ANYONE).ready(ROSTER));
        assertFalse(cup.withLowest(StrengthTier.T5).withFaction(Optional.empty()).ready(ROSTER), "nobody is T5");
    }

    @Test
    void charactersArePickedUpToTheFieldAndLetGoAgain() {
        // given: a hand-picked field of four
        var cup = CustomCup.DEFAULT.withOpponents(Opponents.HAND_PICKED);
        assertFalse(cup.ready(ROSTER));
        assertThrows(IllegalArgumentException.class, cup::rules, "three to pick");
        // when: four are picked
        var full = cup.toggle(character("velerad")).toggle(character("zyvik")).toggle(character("dodger"));
        // then: the fourth does not fit, and one let go makes room
        assertSame(full, full.toggle(character("vetala")));
        assertTrue(full.ready(ROSTER));
        assertEquals(new FieldRule.HandPicked(List.of(character("velerad"), character("zyvik"), character("dodger"))),
                full.rules().rule());
        assertEquals(List.of(character("velerad"), character("dodger")), full.toggle(character("zyvik")).picked());
        // and the picks stay while another kind of opponents is chosen, and a smaller field lets the last go
        var eight = full.withBracket(BracketKind.KNOCKOUT).withField(8);
        assertEquals(3, eight.withOpponents(Opponents.ANYONE).withOpponents(Opponents.HAND_PICKED).picked().size());
        assertFalse(eight.full());
        assertEquals(List.of(character("velerad"), character("zyvik"), character("dodger")),
                eight.withField(4).picked());
    }
}
