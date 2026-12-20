package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.build.CardRatings;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.ModernDecks;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.DeckCheck;
import io.github.digitalsmile.tavern.tournament.collection.DeckProblem;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Payout;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup;
import io.github.digitalsmile.tavern.tournament.cup.CustomCup.Opponents;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The setup page's Cup: a preset or the custom one (ADR 0177).
@Tag("data")
class TournamentSetupTest {

    private static final Roster ROSTER = Roster.standard();

    @Test
    void theCustomCupSetsTheLineupAndIsKeptWhileAPresetIsChosen() {
        // given: the Tavern Cup, one place
        var setup = new TournamentSetup(DeckPool.standard(), 5);
        assertEquals(Optional.of(CupPreset.TAVERN_CUP), setup.preset());
        assertEquals(1, setup.places().size());
        // when: the custom Cup is made a best of five with one Ban
        setup.edit(cup -> cup.withLength(5).withBans(1));
        // then: four places, each of another faction
        assertTrue(setup.customised());
        assertEquals(SeriesFormat.BO5, setup.format());
        assertEquals(4, setup.places().size());
        assertEquals(4, setup.places().stream().map(deck -> deck.faction()).distinct().count());
        assertEquals(setup.custom().rules(), setup.rules());
        // and a preset and back finds it as it was
        setup.choose(CupPreset.HIGH_STAKES);
        assertEquals(2, setup.places().size());
        setup.customise();
        assertEquals(CustomCup.DEFAULT.withLength(5).withBans(1), setup.custom());
        assertEquals(4, setup.places().size());
    }

    @Test
    void aCustomCupIsReadyOnlyWhenItsFieldCanBeFilled() {
        var setup = new TournamentSetup(DeckPool.standard(), 5);
        assertTrue(setup.ready(ROSTER), "a preset is always ready");
        setup.edit(cup -> cup.withOpponents(Opponents.HAND_PICKED));
        assertFalse(setup.ready(ROSTER));
        assertThrows(IllegalArgumentException.class, setup::rules);
        setup.edit(cup -> cup.withOpponents(Opponents.BY_TIER).withFaction(Optional.of(Faction.SKELLIGE)));
        assertTrue(setup.ready(ROSTER), "three Skellige Characters of T1–T2 for a field of four");
    }

    private static ModernSource starterSource() {
        var data = CardData.standard();
        var modern = new ModernDecks(new CharacterDecks(data.pool(), RuleSet.STANDARD, CardRatings.standard()),
                data.pool().collectible().map(PoolEntry::def).toList());
        var starter = StarterPool.of(DeckPool.standard(), data.pool());
        return new ModernSource(modern, starter.stock(RuleSet.STANDARD), 130, new DeckCheck(RuleSet.STANDARD),
                Optional.of(starter), CardStock.EMPTY);
    }

    @Test
    void aModernRunsPlacesHoldDecksBuiltFromItsSourceAroundTheirLeaderAbility() {
        // given: a new Run's setup, Classic first
        var setup = new TournamentSetup(DeckPool.standard(), 5, Optional.empty(), Optional.of(starterSource()));
        assertEquals(Mode.CLASSIC, setup.mode());
        assertEquals(OffFaction.NONE, setup.offFaction());
        assertFalse(setup.modeFixed());
        // when: Modern is chosen, with High Stakes' two places
        setup.mode(Mode.MODERN);
        setup.choose(CupPreset.HIGH_STAKES);
        // then: each place a legal deck from the Starter pool around an archetype's leader ability
        assertEquals(OffFaction.FREE, setup.offFaction());
        for (int place = 0; place < 2; place++) {
            var deck = setup.places().get(place);
            assertFalse(deck.starter(), "the places choose among archetypes");
            assertEquals(List.of(), setup.problems(place), deck.id());
            assertFalse(setup.unbuilt(place));
            assertEquals(DeckPool.standard().find(deck.id()).orElseThrow().list().leaderId(), deck.list().leaderId());
        }
        assertTrue(setup.ready(ROSTER));
        assertTrue(setup.choices(Faction.NILFGAARD).stream().noneMatch(deck -> deck.starter()));
        // and the off-faction value suggests them anew, within its rule
        setup.offFaction(OffFaction.NONE);
        for (var deck : setup.places()) {
            assertTrue(deck.deck(CardData.standard().pool()).cards().stream().allMatch(card -> card.faction() == deck.faction()
                    || card.faction() == Faction.NEUTRAL), deck.id());
        }
        assertEquals(List.of(), setup.problems(0));
    }

    @Test
    void anEditedDeckIsKeptAroundItsLeaderAndItsProblemsSaid() {
        var setup = new TournamentSetup(DeckPool.standard(), 5, Optional.empty(), Optional.of(starterSource()));
        setup.mode(Mode.MODERN);
        var deck = setup.places().getFirst();
        var cards = new ArrayList<>(deck.list().cardIds());
        cards.removeLast();
        var shorter = new DeckList(deck.list().leaderId(), deck.list().stratagemId(), cards);
        setup.edited(0, shorter);
        assertEquals(shorter, setup.places().getFirst().list());
        assertTrue(setup.problems(0).stream().anyMatch(problem -> problem instanceof DeckProblem.Illegal(
                DeckViolation.TooFewCards _)), setup.problems(0).toString());
        assertFalse(setup.ready(ROSTER));
        var pooled = DeckPool.standard().find("ng-knights").orElseThrow();
        setup.edited(0, pooled.list());
        assertTrue(setup.unbuilt(0), "the Predefined deck is no deck of the player's");
    }

    @Test
    void aRunsModeIsKept() {
        var classic = new TournamentSetup(DeckPool.standard(), 5);
        assertTrue(classic.modeFixed());
        assertThrows(IllegalStateException.class, () -> classic.mode(Mode.MODERN));
        assertThrows(IllegalStateException.class, classic::source);
        assertThrows(IllegalArgumentException.class, () -> new TournamentSetup(DeckPool.standard(), 5, Optional.empty(),
                Optional.empty()));
        var modern = new TournamentSetup(DeckPool.standard(), 5, Optional.of(Mode.MODERN), Optional.of(starterSource()));
        assertEquals(Mode.MODERN, modern.mode());
        assertEquals(List.of(), modern.problems(0));
    }

    @Test
    void aModernCupsStakesFollowThePresetAndThePlayerChoosesTheirPotCard() {
        var setup = new TournamentSetup(DeckPool.standard(), 5, Optional.empty(), Optional.of(starterSource()));
        assertEquals(StakeRules.OFF, setup.stakes(), "none in Classic");
        assertTrue(setup.pot().isEmpty());
        setup.mode(Mode.MODERN);
        assertEquals(new StakeRules(true, Band.I, Payout.SPLIT), setup.stakes(), "the Tavern Cup's");
        setup.choose(CupPreset.HIGH_STAKES);
        assertEquals(Band.II, setup.stakes().pot(), "High Stakes' band");
        setup.choose(CupPreset.TAVERN_CUP);
        // the Pot: a card of band I out of the Collection the place's deck makes, the cheapest first
        var options = setup.potOptions();
        assertFalse(options.isEmpty());
        assertEquals(Optional.of(options.getFirst()), setup.pot());
        var unbound = setup.source().unbound(setup.places());
        for (var option : options) {
            option.cards().forEach(card -> assertTrue(unbound.of(card) > 0, "an Unbound card of the deck"));
        }
        if (options.size() > 1) {
            setup.potStep(1);
            assertEquals(Optional.of(options.get(1)), setup.pot());
            setup.potStep(-2);
            assertEquals(Optional.of(options.getLast()), setup.pot(), "going round");
        }
        setup.stakes(setup.stakes().withOn(false));
        assertTrue(setup.pot().isEmpty(), "no Pot without Stakes");
        setup.stakes(setup.stakes().withOn(true).withPot(Band.IV).withPayout(Payout.WINNER_TAKES_ALL));
        assertEquals(new StakeRules(true, Band.IV, Payout.WINNER_TAKES_ALL), setup.stakes());
    }
}
