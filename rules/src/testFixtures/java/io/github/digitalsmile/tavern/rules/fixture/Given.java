package io.github.digitalsmile.tavern.rules.fixture;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.List;

/// Builder for the "given" part of given/when/then tests (plan section 10): places synthetic
/// cards directly into zones and sets the flow fields, bypassing match start.
///
/// Instance ids follow call order per player: player 0's cards get `0 ..< n0` in the order they
/// were added, player 1's cards follow. The default is round 1, turn 1, phase [Phase#PLAYING],
/// player 0 to act and starting the round. Board cards get no board data (statuses, charges);
/// set those on the built state.
public final class Given {

    private record Placement(CardDef def, Zone zone) {
    }

    private RuleSet rules = RuleSet.STANDARD;
    private long seed = 1;
    private final List<List<Placement>> cards = List.of(new ArrayList<>(), new ArrayList<>());
    private Phase phase = Phase.PLAYING;
    private int active = 0;
    private int round = 1;
    private int turn = 1;
    private int starter = 0;
    private final boolean[] passed = new boolean[2];
    private final int[] wins = new int[2];
    private final int[] mulligans = new int[2];
    private final CardDef[] leaders = {TestCards.LEADER, TestCards.LEADER};
    private final Faction[] homes = new Faction[2];
    private final CardDef[] stratagems = {TestCards.STRATAGEM, TestCards.STRATAGEM};
    private final boolean[] mulliganDone = new boolean[2];

    private Given() {
    }

    public static Given state() {
        return new Given();
    }

    public Given rules(RuleSet value) {
        rules = value;
        return this;
    }

    public Given seed(long value) {
        seed = value;
        return this;
    }

    /// Adds deck cards bottom to top (the last one is drawn first).
    public Given deck(int player, CardDef... defs) {
        return place(player, Zone.DECK, defs);
    }

    public Given hand(int player, CardDef... defs) {
        return place(player, Zone.HAND, defs);
    }

    public Given melee(int player, CardDef... defs) {
        return place(player, Zone.MELEE, defs);
    }

    public Given ranged(int player, CardDef... defs) {
        return place(player, Zone.RANGED, defs);
    }

    public Given graveyard(int player, CardDef... defs) {
        return place(player, Zone.GRAVEYARD, defs);
    }

    /// Phase [Phase#PLAYING] with `player` to act.
    public Given turnOf(int player) {
        phase = Phase.PLAYING;
        active = player;
        return this;
    }

    /// Phase [Phase#MULLIGAN] with `player` mulliganing; the other player is still to mulligan.
    public Given mulliganOf(int player, int mulligansLeft) {
        phase = Phase.MULLIGAN;
        active = player;
        mulligans[player] = mulligansLeft;
        return this;
    }

    /// Phase [Phase#MULLIGAN] where the other player has already finished.
    public Given otherPlayerMulliganDone() {
        mulliganDone[1 - active] = true;
        return this;
    }

    public Given passed(int player) {
        passed[player] = true;
        return this;
    }

    public Given round(int number, int roundStarter) {
        round = number;
        starter = roundStarter;
        return this;
    }

    /// Turn counter of the state (default 1, so units placed by the builder entered on an
    /// earlier turn "0" and may use their orders).
    public Given turn(int value) {
        turn = value;
        return this;
    }

    /// Leader ability of `player` (default [TestCards#LEADER]); it gets no charges, set them on the
    /// built state.
    public Given leader(int player, CardDef def) {
        leaders[player] = def;
        return this;
    }

    /// `player`'s Home faction (ADR 0180): a leader of `faction` ([TestCards#leaderOf]), and the player's
    /// synthetic Northern Realms cards, [TestCards]' defaults, of `faction` too, so a test of another faction's
    /// card can give it a devoted deck.
    public Given home(int player, Faction faction) {
        leaders[player] = TestCards.leaderOf(faction);
        homes[player] = faction;
        return this;
    }

    /// Stratagem of `player` (default [TestCards#STRATAGEM]); it stays in the command zone.
    public Given stratagem(int player, CardDef def) {
        stratagems[player] = def;
        return this;
    }

    public Given roundWins(int player0, int player1) {
        wins[0] = player0;
        wins[1] = player1;
        return this;
    }

    public GameState build() {
        var defs = new ArrayList<List<CardDef>>();
        for (int p = 0; p < 2; p++) {
            var home = homes[p];
            defs.add(cards.get(p).stream().map(Placement::def).map(def -> home != null
                    && def.id() <= TestCards.MAX_SYNTHETIC_ID && def.faction() == Faction.NORTHERN_REALMS
                    ? TestCards.inFaction(def, home) : def).toList());
        }
        var state = GameState.create(rules, seed, new Deck(leaders[0], stratagems[0], defs.get(0)),
                new Deck(leaders[1], stratagems[1], defs.get(1)));
        int id = 0;
        for (int p = 0; p < 2; p++) {
            for (var placement : cards.get(p)) {
                state.moveCard(id++, p, placement.zone());
            }
        }
        state.setPhase(phase);
        state.setRound(round);
        state.setTurn(turn);
        state.setFirstPlayer(starter);
        state.setRoundStarter(starter);
        state.setActivePlayer(active);
        for (int p = 0; p < 2; p++) {
            state.setPassed(p, passed[p]);
            state.setRoundWins(p, wins[p]);
            state.setMulligansLeft(p, mulligans[p]);
            state.setMulliganDone(p, mulliganDone[p]);
        }
        return state;
    }

    private Given place(int player, Zone zone, CardDef... defs) {
        for (var def : defs) {
            cards.get(player).add(new Placement(def, zone));
        }
        return this;
    }
}
