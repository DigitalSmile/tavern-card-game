package io.github.digitalsmile.tavern.sim.console;

import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.sim.console.Command.Help;
import io.github.digitalsmile.tavern.sim.console.Command.Invalid;
import io.github.digitalsmile.tavern.sim.console.Command.Quit;
import io.github.digitalsmile.tavern.sim.console.Command.Show;
import io.github.digitalsmile.tavern.sim.console.Command.Submit;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/// Turns console input into [Command]s. Hand indices and row positions are 1-based, as printed
/// by [BoardView]; the parser maps them to instance ids and 0-based engine positions. Whether
/// the resulting action is legal is left to the engine.
///
/// Syntax: `play <hand#> <melee|ranged|m|r> [position]` (units), `play <hand#>` (specials),
/// `order <melee|ranged> <position>`, `leader`, `choose <n>`, `end`, `pass`, `mull <hand#>`, `done`,
/// `board`, `help`, `quit`. Without a position a unit goes to the right end of the row.
public final class CommandParser {

    /// Command reference printed by `help`.
    public static final String HELP = """
            Commands (numbers are the ones shown on the board):
              mull <hand#>                      mulligan a hand card (mulligan phase)
              done                              keep your hand, end the mulligan
              play <hand#> <melee|ranged> [pos] play a unit; pos 1 = leftmost, default = rightmost
              play <hand#>                      play a special card
              order <melee|ranged> <pos>        use the order of one of your units
              leader                            use your leader ability
              choose <n>                        pick option n of a pending choice
              end                               end your turn (after playing a card)
              pass                              pass for the rest of the round
              board                             show the board again
              help                              this text
              quit                              leave the match""";

    private CommandParser() {
    }

    /// Parses `line` for `player` in `state`.
    public static Command parse(String line, GameState state, int player) {
        var tokens = line.strip().toLowerCase(Locale.ROOT).split("\\s+");
        return switch (tokens[0]) {
            case "" -> new Invalid("Type a command, or 'help'.");
            case "help", "h", "?" -> new Help();
            case "board", "b", "show" -> new Show();
            case "quit", "q", "exit" -> new Quit();
            case "pass", "p" -> tokens.length == 1 ? new Submit(new Pass()) : new Invalid("'pass' takes no arguments.");
            case "done", "keep" -> tokens.length == 1 ? new Submit(new EndMulligan()) : new Invalid("'done' takes no arguments.");
            case "end", "e" -> tokens.length == 1 ? new Submit(new EndTurn()) : new Invalid("'end' takes no arguments.");
            case "leader", "l" -> tokens.length == 1 ? new Submit(new UseLeader()) : new Invalid("'leader' takes no arguments.");
            case "mull", "mulligan", "m" -> parseMulligan(tokens, state, player);
            case "play" -> parsePlay(tokens, state, player);
            case "order", "o" -> parseOrder(tokens, state, player);
            case "choose", "c" -> parseChoose(tokens, state);
            default -> new Invalid("Unknown command '" + tokens[0] + "'. Type 'help'.");
        };
    }

    private static Command parseMulligan(String[] tokens, GameState state, int player) {
        if (tokens.length != 2) {
            return new Invalid("Usage: mull <hand#>");
        }
        return handCard(tokens[1], state, player)
                .<Command>map(id -> new Submit(new Mulligan(id)))
                .orElseGet(() -> new Invalid(noSuchHandCard(tokens[1], state, player)));
    }

    private static Command parsePlay(String[] tokens, GameState state, int player) {
        if (tokens.length < 2 || tokens.length > 4) {
            return new Invalid("Usage: play <hand#> <melee|ranged> [pos]");
        }
        var card = handCard(tokens[1], state, player);
        if (card.isEmpty()) {
            return new Invalid(noSuchHandCard(tokens[1], state, player));
        }
        if (state.def(card.get()).type() == CardType.SPECIAL) {
            return tokens.length == 2 ? new Submit(new PlaySpecial(card.get()))
                    : new Invalid("Special cards take no row: play <hand#>");
        }
        if (tokens.length < 3) {
            return new Invalid("Usage: play <hand#> <melee|ranged> [pos]");
        }
        var parsedRow = row(tokens[2]);
        if (parsedRow.isEmpty()) {
            return new Invalid("Row must be 'melee' or 'ranged', not '" + tokens[2] + "'.");
        }
        var row = parsedRow.get();
        int index = state.zoneSize(player, row.zone());
        if (tokens.length == 4) {
            var position = number(tokens[3]);
            if (position.isEmpty()) {
                return new Invalid("Position must be a number, not '" + tokens[3] + "'.");
            }
            index = position.get() - 1;
        }
        return new Submit(new PlayCard(card.get(), row, index));
    }

    private static Command parseOrder(String[] tokens, GameState state, int player) {
        if (tokens.length != 3) {
            return new Invalid("Usage: order <melee|ranged> <pos>");
        }
        var row = row(tokens[1]);
        if (row.isEmpty()) {
            return new Invalid("Row must be 'melee' or 'ranged', not '" + tokens[1] + "'.");
        }
        int size = state.zoneSize(player, row.get().zone());
        var position = number(tokens[2]).filter(n -> n >= 1 && n <= size);
        if (position.isEmpty()) {
            return new Invalid("No unit at position '" + tokens[2] + "' of your " + tokens[1] + " row.");
        }
        return new Submit(new UseOrder(state.cardAt(player, row.get().zone(), position.get() - 1)));
    }

    private static Command parseChoose(String[] tokens, GameState state) {
        var choice = state.pendingChoice();
        if (choice.isEmpty()) {
            return new Invalid("Nothing to choose right now.");
        }
        var options = choice.get().options();
        var n = tokens.length == 2 ? number(tokens[1]).filter(i -> i >= 1 && i <= options.size()) : Optional.<Integer>empty();
        return n.<Command>map(i -> new Submit(new Choose(List.of(options.get(i - 1)))))
                .orElseGet(() -> new Invalid("Usage: choose <n> with n in 1.." + options.size() + "."));
    }

    private static Optional<Row> row(String token) {
        return switch (token) {
            case "melee", "m" -> Optional.of(Row.MELEE);
            case "ranged", "r" -> Optional.of(Row.RANGED);
            default -> Optional.empty();
        };
    }

    private static Optional<Integer> handCard(String token, GameState state, int player) {
        return number(token)
                .filter(n -> n >= 1 && n <= state.zoneSize(player, Zone.HAND))
                .map(n -> state.cardAt(player, Zone.HAND, n - 1));
    }

    private static String noSuchHandCard(String token, GameState state, int player) {
        return "No hand card '" + token + "'; pick 1.." + state.zoneSize(player, Zone.HAND) + ".";
    }

    private static Optional<Integer> number(String token) {
        try {
            return Optional.of(Integer.parseInt(token));
        } catch (NumberFormatException _) {
            return Optional.empty();
        }
    }
}
