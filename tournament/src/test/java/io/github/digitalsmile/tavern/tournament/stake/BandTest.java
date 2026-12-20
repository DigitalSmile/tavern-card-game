package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Stake bands, Stakes, the Cup's Stake rules, Pots and Escrows as values (game-flow 4.3, 7.3; ADR 0185).
class BandTest {

    @Test
    void theBandsAreGameFlowsProvisionRanges() {
        assertEquals(Optional.empty(), Band.of(3));
        assertEquals(Optional.of(Band.I), Band.of(4));
        assertEquals(Optional.of(Band.I), Band.of(5));
        assertEquals(Optional.of(Band.II), Band.of(6));
        assertEquals(Optional.of(Band.II), Band.of(8));
        assertEquals(Optional.of(Band.III), Band.of(11));
        assertEquals(Optional.of(Band.IV), Band.of(12));
        assertEquals(Optional.of(Band.IV), Band.of(15));
        assertEquals(Optional.empty(), Band.I.below());
        assertEquals(Optional.of(Band.III), Band.IV.below());
        assertEquals(Band.II, Band.parse("II"));
    }

    @Test
    void aStakeIsOneCardOrTwo() {
        assertFalse(Stake.of(1).tradedUp());
        assertTrue(Stake.tradeUp(1, 2).tradedUp());
        assertThrows(IllegalArgumentException.class, () -> new Stake(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Stake(List.of(1, 2, 3)));
    }

    @Test
    void aPresetsPotBandIsGameFlowsAndACustomCupsIsI() {
        assertEquals(Band.I, StakeRules.standard(CupPreset.TAVERN_CUP.rules()).pot());
        assertEquals(Band.II, StakeRules.standard(CupPreset.HIGH_STAKES.rules()).pot());
        assertEquals(Band.III, StakeRules.standard(CupPreset.MASTERS.rules()).pot());
        assertEquals(Band.I, StakeRules.standard(CustomCup.DEFAULT.rules()).pot());
        assertTrue(StakeRules.standard(CustomCup.DEFAULT.rules()).on());
        assertEquals(Payout.SPLIT, StakeRules.standard(CustomCup.DEFAULT.rules()).payout());
        assertFalse(StakeRules.OFF.on());
        assertEquals(new StakeRules(true, Band.IV, Payout.WINNER_TAKES_ALL),
                StakeRules.OFF.withOn(true).withPot(Band.IV).withPayout(Payout.WINNER_TAKES_ALL));
        assertEquals(Payout.WINNER_TAKES_ALL, Payout.parse("winner-takes-all"));
        assertThrows(IllegalArgumentException.class, () -> Payout.parse("half"));
    }

    @Test
    void aPotKeepsWhoPaidAndOnlyTheyMayWinIt() {
        var pot = Pot.EMPTY.with("zyvik", Stake.of(10)).with("player", Stake.tradeUp(11, 12));
        assertEquals(List.of(10, 11, 12), pot.cards());
        assertTrue(pot.eligible("player"));
        assertFalse(pot.eligible("dodger"));
        assertThrows(IllegalArgumentException.class, () -> pot.with("zyvik", Stake.of(13)));
    }

    @Test
    void onlyADeclinedStakeHalvesTheScore() {
        assertTrue(new Escrow.Unstaked(Escrow.Why.DECLINED).declined());
        assertFalse(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND).declined());
        assertFalse(new Escrow.Held(Band.I, Stake.of(1), Stake.of(2)).declined());
        assertThrows(IllegalArgumentException.class, () -> new Transfer(1, "zyvik", "zyvik"));
    }
}
