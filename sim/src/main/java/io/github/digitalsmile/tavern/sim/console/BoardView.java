package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/// Plain-text board from one player's perspective: the opponent's side on top (ranged row
/// outermost, as on the real board), the own side below, then the own hand. The opponent's
/// hand and both decks show only their sizes. Numbers in front of cards are the 1-based
/// indices the [CommandParser] expects.
public final class BoardView {

    private static final String RULE = "-".repeat(64);
    private static final String DIVIDER = "  " + ". ".repeat(31);

    private final IntFunction<String> names;
    private final List<String> playerNames;

    /// @param names        card display names by card id
    /// @param playerNames  display names of player 0 and player 1
    public BoardView(IntFunction<String> names, List<String> playerNames) {
        this.names = names;
        this.playerNames = List.copyOf(playerNames);
    }

    /// Renders the board for `viewer`.
    public String render(GameState state, int viewer) {
        int other = GameState.opponent(viewer);
        var out = new StringBuilder();
        out.append(RULE).append('\n');
        out.append("Round ").append(state.round())
                .append("    Rounds won: ").append(playerNames.get(viewer)).append(' ').append(state.roundWins(viewer))
                .append(" / ").append(playerNames.get(other)).append(' ').append(state.roundWins(other))
                .append('\n');
        sideHeader(out, state, other);
        row(out, state, other, Row.RANGED);
        row(out, state, other, Row.MELEE);
        out.append(DIVIDER).append('\n');
        row(out, state, viewer, Row.MELEE);
        row(out, state, viewer, Row.RANGED);
        sideHeader(out, state, viewer);
        out.append("Hand:");
        int[] hand = state.cards(viewer, Zone.HAND);
        if (hand.length == 0) {
            out.append(" (empty)");
        }
        int width = 5;
        for (int i = 0; i < hand.length; i++) {
            String item = "  " + (i + 1) + ") " + card(state, hand[i]);
            if (width + item.length() > RULE.length()) {
                out.append("\n     ");
                width = 5;
            }
            out.append(item);
            width += item.length();
        }
        out.append('\n');
        if (state.phase() == Phase.MULLIGAN && state.activePlayer() == viewer) {
            out.append("Mulligans left: ").append(state.mulligansLeft(viewer)).append('\n');
        }
        state.pendingChoice().filter(c -> c.player() == viewer).ifPresent(choice -> {
            out.append(switch (choice.kind()) {
                case ROW -> choice.placement() ? "Choose a row for " + card(state, choice.source()) + ":"
                        : "Choose a row:";
                case CARD -> "Create one:";
                case TARGET -> "Choose:";
                case OPTION -> card(state, choice.source()) + ":";
            });
            for (int i = 0; i < choice.options().size(); i++) {
                int option = choice.options().get(i);
                out.append("  ").append(i + 1).append(") ").append(switch (choice.kind()) {
                    case ROW -> choice.placement() ? (option == Row.MELEE.ordinal() ? "Melee" : "Ranged")
                            : EventNarrator.rowLabel(option, viewer);
                    case CARD -> names.apply(option);
                    case TARGET -> option == PendingChoice.DECLINE ? "None" : card(state, option);
                    case OPTION -> option == 1 ? "Yes" : "No";
                });
            }
            out.append('\n');
        });
        out.append(RULE);
        return out.toString();
    }

    /// `Name power`, then armor and statuses of a board unit: `Ballista 4 +2a [Shield,Lock]`. The
    /// counter (Patience value, Counters removed, Scenario chapter) shows as `Counter n`.
    public String card(GameState state, int id) {
        var text = new StringBuilder(names.apply(state.def(id).id())).append(' ').append(state.power(id));
        if (state.zoneOf(id).isRow()) {
            if (state.armor(id) > 0) {
                text.append(" +").append(state.armor(id)).append('a');
            }
            var tags = new StringBuilder();
            for (var status : Status.values()) {
                if (state.hasStatus(id, status)) {
                    tags.append(tags.isEmpty() ? "" : ",").append(status.name().charAt(0))
                            .append(status.name().substring(1).toLowerCase(Locale.ROOT));
                }
            }
            int vitality = state.vitality(id);
            if (vitality != 0) {
                tags.append(tags.isEmpty() ? "" : ",").append(vitality > 0 ? "Vitality " + vitality : "Bleeding " + -vitality);
            }
            if (state.timer(id) > 0) {
                tags.append(tags.isEmpty() ? "" : ",").append("Timer ").append(state.timer(id));
            }
            if (state.infused(id)) {
                tags.append(tags.isEmpty() ? "" : ",").append("Infused");
                state.addedCategories(id).forEach(category -> tags.append(" +").append(category));
            }
            if (state.counter(id) > 0) {
                tags.append(tags.isEmpty() ? "" : ",").append("Counter ").append(state.counter(id));
            }
            if (!tags.isEmpty()) {
                text.append(" [").append(tags).append(']');
            }
        }
        return text.toString();
    }

    private void sideHeader(StringBuilder out, GameState state, int side) {
        int leader = state.leaderInstance(side);
        int charges = state.charges(leader);
        out.append(String.format("%-10s score %3d   hand %2d   deck %2d   graveyard %2d   leader %s%s%s%s%n",
                playerNames.get(side), state.score(side), state.zoneSize(side, Zone.HAND),
                state.zoneSize(side, Zone.DECK), state.zoneSize(side, Zone.GRAVEYARD),
                names.apply(state.def(leader).id()),
                charges < 0 ? "" : " (" + charges + ")",
                leaderTags(state, leader),
                state.hasPassed(side) ? "   [passed]" : ""));
    }

    /// A leader ability on Cooldown or blessed (Infused, ADR 0020).
    private static String leaderTags(GameState state, int leader) {
        var tags = new ArrayList<String>();
        if (state.cooldown(leader) > 0) {
            tags.add("Cooldown " + state.cooldown(leader));
        }
        if (state.infused(leader)) {
            tags.add("Infused");
        }
        return tags.isEmpty() ? "" : " [" + String.join(",", tags) + "]";
    }

    private void row(StringBuilder out, GameState state, int side, Row row) {
        out.append(String.format("  %-6s (%2d):", row == Row.MELEE ? "Melee" : "Ranged", state.rowScore(side, row)));
        int[] cards = state.cards(side, row.zone());
        if (cards.length == 0) {
            out.append(" -");
        }
        for (int i = 0; i < cards.length; i++) {
            out.append("  ").append(i + 1).append(':').append(card(state, cards[i]));
        }
        state.rowEffect(side, row).ifPresent(effect -> out.append("   {").append(EventNarrator.effectName(effect))
                .append(' ').append(state.rowEffectTurns(side, row)).append('}'));
        out.append('\n');
    }
}
