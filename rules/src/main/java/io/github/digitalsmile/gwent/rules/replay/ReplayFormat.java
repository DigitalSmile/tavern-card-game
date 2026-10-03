package io.github.digitalsmile.gwent.rules.replay;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/// Line-based text form of a [Replay].
///
/// ```
/// gwent-replay 1
/// seed 42
/// deck 0 leader 900100 stratagem 900101 cards 900110 900110 900111 …
/// deck 1 leader 900200 stratagem 900201 cards …
/// action mulligan 7
/// action end-mulligan
/// action play 12 melee 0
/// action pass
/// end
/// ```
///
/// Tokens are separated by single spaces. Blank lines and lines starting with `#` are ignored.
/// The header, seed and both deck lines come first in this order; the closing `end` line
/// detects truncated files. Action syntax: `mulligan <id>`, `end-mulligan`,
/// `play <id> <melee|ranged> <index>`, `special <id>`, `pass`, `end-turn`, `order <id>`, `leader`,
/// `choose [<option> …]`.
public final class ReplayFormat {

    /// Current format version, written in the header.
    public static final int VERSION = 1;

    private static final String HEADER = "gwent-replay";

    private ReplayFormat() {
    }

    /// Serializes a replay.
    public static String write(Replay replay) {
        var out = new StringBuilder();
        out.append(HEADER).append(' ').append(VERSION).append('\n');
        out.append("seed ").append(replay.seed()).append('\n');
        appendDeck(out, 0, replay.deck0());
        appendDeck(out, 1, replay.deck1());
        for (var action : replay.actions()) {
            out.append("action ").append(encode(action)).append('\n');
        }
        out.append("end\n");
        return out.toString();
    }

    /// Parses the text form.
    ///
    /// @throws ReplayFormatException with the 1-based line number on malformed input
    public static Replay parse(String text) {
        var lines = text.lines().toList();
        int expect = 0;
        long seed = 0;
        var decks = new DeckList[2];
        var actions = new ArrayList<Action>();
        boolean ended = false;
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (ended) {
                throw new ReplayFormatException(lineNo, "content after 'end'");
            }
            var tokens = line.split(" +");
            switch (expect) {
                case 0 -> {
                    if (tokens.length != 2 || !tokens[0].equals(HEADER)) {
                        throw new ReplayFormatException(lineNo, "expected '" + HEADER + " " + VERSION + "'");
                    }
                    if (parseInt(tokens[1], lineNo) != VERSION) {
                        throw new ReplayFormatException(lineNo, "unsupported version " + tokens[1]);
                    }
                    expect = 1;
                }
                case 1 -> {
                    if (tokens.length != 2 || !tokens[0].equals("seed")) {
                        throw new ReplayFormatException(lineNo, "expected 'seed <long>'");
                    }
                    seed = parseLong(tokens[1], lineNo);
                    expect = 2;
                }
                case 2, 3 -> {
                    int player = expect - 2;
                    decks[player] = parseDeck(tokens, player, lineNo);
                    expect++;
                }
                default -> {
                    if (tokens[0].equals("end") && tokens.length == 1) {
                        ended = true;
                    } else if (tokens[0].equals("action") && tokens.length >= 2) {
                        actions.add(decode(Arrays.copyOfRange(tokens, 1, tokens.length), lineNo));
                    } else {
                        throw new ReplayFormatException(lineNo, "expected 'action …' or 'end'");
                    }
                }
            }
        }
        if (!ended) {
            throw new ReplayFormatException(lines.size(), "missing 'end' line (truncated replay?)");
        }
        return new Replay(seed, decks[0], decks[1], actions);
    }

    /// Text form of one action, without the `action` keyword.
    public static String encode(Action action) {
        return switch (action) {
            case Mulligan(int id) -> "mulligan " + id;
            case EndMulligan _ -> "end-mulligan";
            case PlayCard(int id, Row row, int index) -> "play " + id + " " + row.name().toLowerCase(Locale.ROOT)
                    + " " + index;
            case PlaySpecial(int id) -> "special " + id;
            case Pass _ -> "pass";
            case EndTurn _ -> "end-turn";
            case UseOrder(int id) -> "order " + id;
            case UseLeader _ -> "leader";
            case Choose(List<Integer> selection) -> selection.isEmpty()
                    ? "choose"
                    : "choose " + selection.stream().map(String::valueOf).collect(Collectors.joining(" "));
        };
    }

    /// Parses the text form of one action (inverse of [#encode]).
    ///
    /// @throws ReplayFormatException (line 0) on malformed input
    public static Action decode(String text) {
        return decode(text.strip().split(" +"), 0);
    }

    private static Action decode(String[] t, int lineNo) {
        return switch (t[0]) {
            case "mulligan" -> {
                arity(t, 2, lineNo);
                yield new Mulligan(parseInt(t[1], lineNo));
            }
            case "end-mulligan" -> {
                arity(t, 1, lineNo);
                yield new EndMulligan();
            }
            case "play" -> {
                arity(t, 4, lineNo);
                yield new PlayCard(parseInt(t[1], lineNo), parseRow(t[2], lineNo), parseInt(t[3], lineNo));
            }
            case "special" -> {
                arity(t, 2, lineNo);
                yield new PlaySpecial(parseInt(t[1], lineNo));
            }
            case "pass" -> {
                arity(t, 1, lineNo);
                yield new Pass();
            }
            case "end-turn" -> {
                arity(t, 1, lineNo);
                yield new EndTurn();
            }
            case "order" -> {
                arity(t, 2, lineNo);
                yield new UseOrder(parseInt(t[1], lineNo));
            }
            case "leader" -> {
                arity(t, 1, lineNo);
                yield new UseLeader();
            }
            case "choose" -> {
                var selection = new ArrayList<Integer>();
                for (int i = 1; i < t.length; i++) {
                    selection.add(parseInt(t[i], lineNo));
                }
                yield new Choose(selection);
            }
            default -> throw new ReplayFormatException(lineNo, "unknown action '" + t[0] + "'");
        };
    }

    private static void appendDeck(StringBuilder out, int player, DeckList deck) {
        out.append("deck ").append(player)
                .append(" leader ").append(deck.leaderId())
                .append(" stratagem ").append(deck.stratagemId())
                .append(" cards");
        for (int id : deck.cardIds()) {
            out.append(' ').append(id);
        }
        out.append('\n');
    }

    private static DeckList parseDeck(String[] t, int player, int lineNo) {
        if (t.length < 7 || !t[0].equals("deck") || !t[2].equals("leader") || !t[4].equals("stratagem")
                || !t[6].equals("cards")) {
            throw new ReplayFormatException(lineNo,
                    "expected 'deck " + player + " leader <id> stratagem <id> cards <id>…'");
        }
        if (parseInt(t[1], lineNo) != player) {
            throw new ReplayFormatException(lineNo, "expected deck of player " + player);
        }
        var ids = new ArrayList<Integer>();
        for (int i = 7; i < t.length; i++) {
            ids.add(parseInt(t[i], lineNo));
        }
        return new DeckList(parseInt(t[3], lineNo), parseInt(t[5], lineNo), ids);
    }

    private static Row parseRow(String token, int lineNo) {
        return switch (token) {
            case "melee" -> Row.MELEE;
            case "ranged" -> Row.RANGED;
            default -> throw new ReplayFormatException(lineNo, "unknown row '" + token + "'");
        };
    }

    private static void arity(String[] tokens, int expected, int lineNo) {
        if (tokens.length != expected) {
            throw new ReplayFormatException(lineNo, "'" + tokens[0] + "' takes " + (expected - 1) + " argument(s)");
        }
    }

    private static int parseInt(String token, int lineNo) {
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException _) {
            throw new ReplayFormatException(lineNo, "not an int: '" + token + "'");
        }
    }

    private static long parseLong(String token, int lineNo) {
        try {
            return Long.parseLong(token);
        } catch (NumberFormatException _) {
            throw new ReplayFormatException(lineNo, "not a long: '" + token + "'");
        }
    }
}
