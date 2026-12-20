package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// The table after a step as one viewer may know it (ADR 0094): what a screen draws, in the View's
/// aliases. Every card on a row, in a hand, a graveyard, banished or in a command zone is listed
/// with where it is; its card and numbers only when the viewer may see it. A deck is a count. The
/// chooser's options are listed wherever they are, also in a deck.
///
/// The reading methods follow `GameState`'s, so a screen reads a snapshot as it read the state;
/// asking a hidden card's numbers is an error.
///
/// @param phase        the match's phase
/// @param round        the round being played (the last one once over)
/// @param activePlayer the player to act
/// @param firstPlayer  who won the coin toss, −1 before it
/// @param result       the result once the match is over
/// @param players      both players' piles and numbers, player 0 first
/// @param cards        every card the viewer may know of, by alias
/// @param rows         the row effects on the table
/// @param question     the open choice, if any
public record Snapshot(Phase phase, int round, int activePlayer, int firstPlayer, Optional<Outcome> result,
                       List<Player> players, Map<Integer, Seen> cards, List<RowState> rows,
                       Optional<Question> question) {

    public Snapshot {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(result, "result");
        players = List.copyOf(players);
        if (players.size() != GameState.PLAYERS) {
            throw new IllegalArgumentException(players.size() + " players");
        }
        cards = Map.copyOf(cards);
        rows = List.copyOf(rows);
        Objects.requireNonNull(question, "question");
    }

    /// The snapshot of `state` for `viewer` with the instance ids as aliases: for tests that build a
    /// state by hand, never for a Seat. A card is visible on the table (face down only to its holder), in
    /// a graveyard, banished, in a command zone or in the viewer's own hand.
    public static Snapshot of(GameState state, Viewer viewer) {
        return Snapshots.of(state, viewer, id -> id, id -> switch (state.zoneOf(id)) {
            case DECK -> false;
            case HAND -> viewer.is(state.sideOf(id));
            case MELEE, RANGED -> !state.faceDown(id) || viewer.is(state.sideOf(id));
            case GRAVEYARD, BANISHED, COMMAND -> true;
        });
    }

    /// One player's side of the table.
    ///
    /// @param roundWins     rounds won
    /// @param passed        whether they passed this round
    /// @param mulligansLeft mulligans left in the current mulligan
    /// @param deckSize      cards in their deck
    /// @param leader        alias of their leader ability, −1 for none
    /// @param stratagem     alias of their stratagem, −1 for none
    /// @param roundScores   their final score of every round, 0 for one not played
    /// @param zones         the aliases in their hand, rows, graveyard, banished and command zones, in order
    public record Player(int roundWins, boolean passed, int mulligansLeft, int deckSize, int leader, int stratagem,
                         List<Integer> roundScores, Map<Zone, List<Integer>> zones) {

        public Player {
            roundScores = List.copyOf(roundScores);
            var copy = new EnumMap<Zone, List<Integer>>(Zone.class);
            zones.forEach((zone, ids) -> copy.put(zone, List.copyOf(ids)));
            zones = copy;
        }

        /// The aliases in `zone`, in order; none for the deck.
        public List<Integer> zone(Zone zone) {
            return zones.getOrDefault(zone, List.of());
        }
    }

    /// Where a card is, and what it is if the viewer may see it; `faceDown` for a board card lying face
    /// down (`Ambush`, ADR 0111), which only its holder sees.
    public record Seen(int side, Zone zone, Optional<Card> card, boolean faceDown) {

        public Seen {
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(card, "card");
        }
    }

    /// A visible card and its numbers.
    ///
    /// @param statuses the statuses as `Status` bits
    public record Card(CardDef def, int power, int armor, int statuses, int charges, int cooldown, int timer,
                       int counter, int vitality) {

        public Card {
            Objects.requireNonNull(def, "def");
        }
    }

    /// A row effect on `row` of `side` with `turns` left.
    public record RowState(int side, Row row, RowEffect effect, int turns) {

        public RowState {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(effect, "effect");
        }
    }

    // ---------------------------------------------------------------- reading, as GameState reads

    public boolean isOver() {
        return phase == Phase.MATCH_OVER;
    }

    public Optional<Question> pendingChoice() {
        return question;
    }

    public int roundWins(int player) {
        return players.get(player).roundWins();
    }

    public boolean hasPassed(int player) {
        return players.get(player).passed();
    }

    public int mulligansLeft(int player) {
        return players.get(player).mulligansLeft();
    }

    /// `player`'s final score of `round` (from 1), 0 if not played.
    public int roundScore(int round, int player) {
        var scores = players.get(player).roundScores();
        return round >= 1 && round <= scores.size() ? scores.get(round - 1) : 0;
    }

    /// The alias of `player`'s leader ability, −1 for none.
    public int leaderInstance(int player) {
        return players.get(player).leader();
    }

    /// The alias of `player`'s stratagem, −1 for none.
    public int stratagemInstance(int player) {
        return players.get(player).stratagem();
    }

    /// The aliases in `zone` of `side`, in order; none for a deck.
    public int[] cards(int side, Zone zone) {
        return players.get(side).zone(zone).stream().mapToInt(Integer::intValue).toArray();
    }

    /// Cards in `zone` of `side`; a deck's count.
    public int zoneSize(int side, Zone zone) {
        return zone == Zone.DECK ? players.get(side).deckSize() : players.get(side).zone(zone).size();
    }

    public Optional<RowEffect> rowEffect(int side, Row row) {
        return rows.stream().filter(state -> state.side() == side && state.row() == row).map(RowState::effect).findFirst();
    }

    /// Every alias listed.
    public Set<Integer> instances() {
        return cards.keySet();
    }

    /// Whether `alias` is listed, seen or not.
    public boolean has(int alias) {
        return cards.containsKey(alias);
    }

    /// Whether the viewer may see which card `alias` is.
    public boolean knows(int alias) {
        var seen = cards.get(alias);
        return seen != null && seen.card().isPresent();
    }

    /// The card `alias` is, if the viewer may see it.
    public Optional<CardDef> find(int alias) {
        var seen = cards.get(alias);
        return seen == null ? Optional.empty() : seen.card().map(Card::def);
    }

    /// The card `alias` is.
    ///
    /// @throws IllegalArgumentException if the viewer may not see it
    public CardDef def(int alias) {
        return card(alias).def();
    }

    public int sideOf(int alias) {
        return seen(alias).side();
    }

    /// Whether the card lies face down on the board (`Ambush`, ADR 0111).
    public boolean faceDown(int alias) {
        return seen(alias).faceDown();
    }

    public Zone zoneOf(int alias) {
        return seen(alias).zone();
    }

    /// The position of `alias` in its zone, −1 in a deck.
    public int indexOf(int alias) {
        var seen = seen(alias);
        return players.get(seen.side()).zone(seen.zone()).indexOf(alias);
    }

    public int power(int alias) {
        return card(alias).power();
    }

    public int armor(int alias) {
        return card(alias).armor();
    }

    public int statuses(int alias) {
        return card(alias).statuses();
    }

    public boolean hasStatus(int alias, Status status) {
        return status.in(statuses(alias));
    }

    public int charges(int alias) {
        return card(alias).charges();
    }

    public int cooldown(int alias) {
        return card(alias).cooldown();
    }

    public int timer(int alias) {
        return card(alias).timer();
    }

    public int counter(int alias) {
        return card(alias).counter();
    }

    public int vitality(int alias) {
        return card(alias).vitality();
    }

    private Seen seen(int alias) {
        var seen = cards.get(alias);
        if (seen == null) {
            throw new IllegalArgumentException("no card " + alias + " in the view");
        }
        return seen;
    }

    private Card card(int alias) {
        return seen(alias).card().orElseThrow(() -> new IllegalArgumentException("card " + alias + " is hidden"));
    }
}
