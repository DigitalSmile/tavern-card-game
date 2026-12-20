package io.github.digitalsmile.tavern.rules.replay;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/// Line-based text form of a [Replay].
///
/// ```
/// tavern-replay 2
/// seed 42
/// rules rounds-to-win 2 max-rounds 3 row-limit 9 hand-limit 10 initial-draw 10 round-draw 3 …
/// deck 0 leader 900100 stratagem 900101 cards 900110 900110 900111 …
/// deck 1 leader 900200 stratagem 900201 cards …
/// action mulligan 7
/// action end-mulligan
/// action play 12 melee 0
/// action pass
/// concede 1
/// end
/// ```
///
/// Tokens are separated by single spaces. Blank lines and lines starting with `#` are ignored.
/// The header, seed, rules and both deck lines come first in this order; the closing `end` line
/// detects truncated files. The rules line names every number of the [RuleSet] and its variants
/// (`variants none` or labels separated by commas). A `concede <player>` line may follow the last
/// action. Action syntax: `mulligan <id>`, `end-mulligan`, `play <id> <melee|ranged> <index>`,
/// `special <id>`, `pass`, `end-turn`, `order <id>`, `leader`, `choose [<option> …]`.
///
/// Version 1 (before ADR 0095) had no rules line and no concession; it reads as
/// [RuleSet#STANDARD].
public final class ReplayFormat {

    /// Current format version, written in the header.
    public static final int VERSION = 2;

    /// The keys of the rules line, in order.
    static final List<String> RULE_KEYS = List.of("rounds-to-win", "max-rounds", "row-limit", "hand-limit",
            "initial-draw", "round-draw", "first-mulligans", "second-mulligans", "later-mulligans",
            "extra-mulligans", "tie-gives-both", "min-deck-size", "min-units", "base-provisions", "bronze-copies",
            "gold-copies", "stratagems", "variants");

    private static final String HEADER = "tavern-replay";
    /// SHA-256 of the pre-rename marker used by existing version 1 and 2 replays.
    private static final String LEGACY_HEADER_SHA256 = "ed004d848620b63e8de215f77b24e48001b499c8d884815db45d656e41981a17";

    private ReplayFormat() {
    }

    /// Serializes a replay.
    public static String write(Replay replay) {
        var out = new StringBuilder();
        out.append(HEADER).append(' ').append(VERSION).append('\n');
        out.append("seed ").append(replay.seed()).append('\n');
        out.append("rules ").append(rules(replay.rules())).append('\n');
        appendDeck(out, 0, replay.deck0());
        appendDeck(out, 1, replay.deck1());
        for (var action : replay.actions()) {
            out.append("action ").append(encode(action)).append('\n');
        }
        replay.conceded().ifPresent(player -> out.append("concede ").append(player).append('\n'));
        out.append("end\n");
        return out.toString();
    }

    /// Parses the text form.
    ///
    /// @throws ReplayFormatException with the 1-based line number on malformed input
    public static Replay parse(String text) {
        var lines = text.lines().toList();
        int expect = 0;
        int version = VERSION;
        long seed = 0;
        var rules = RuleSet.STANDARD;
        var decks = new DeckList[2];
        var actions = new ArrayList<Action>();
        var conceded = OptionalInt.empty();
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
                    if (tokens.length != 2 || !isHeader(tokens[0])) {
                        throw new ReplayFormatException(lineNo, "expected '" + HEADER + " " + VERSION + "'");
                    }
                    version = parseInt(tokens[1], lineNo);
                    if (version != 1 && version != VERSION) {
                        throw new ReplayFormatException(lineNo, "unsupported version " + tokens[1]);
                    }
                    expect = 1;
                }
                case 1 -> {
                    if (tokens.length != 2 || !tokens[0].equals("seed")) {
                        throw new ReplayFormatException(lineNo, "expected 'seed <long>'");
                    }
                    seed = parseLong(tokens[1], lineNo);
                    expect = version == 1 ? 3 : 2;
                }
                case 2 -> {
                    rules = parseRules(tokens, lineNo);
                    expect = 3;
                }
                case 3, 4 -> {
                    int player = expect - 3;
                    decks[player] = parseDeck(tokens, player, lineNo);
                    expect++;
                }
                default -> {
                    if (tokens[0].equals("end") && tokens.length == 1) {
                        ended = true;
                    } else if (conceded.isPresent()) {
                        throw new ReplayFormatException(lineNo, "expected 'end' after the concession");
                    } else if (tokens[0].equals("action") && tokens.length >= 2) {
                        actions.add(decode(Arrays.copyOfRange(tokens, 1, tokens.length), lineNo));
                    } else if (version > 1 && tokens[0].equals("concede") && tokens.length == 2) {
                        int player = parseInt(tokens[1], lineNo);
                        if (player != 0 && player != 1) {
                            throw new ReplayFormatException(lineNo, "no player " + player);
                        }
                        conceded = OptionalInt.of(player);
                    } else {
                        throw new ReplayFormatException(lineNo, "expected 'action …', 'concede <player>' or 'end'");
                    }
                }
            }
        }
        if (!ended) {
            throw new ReplayFormatException(lines.size(), "missing 'end' line (truncated replay?)");
        }
        return new Replay(rules, seed, decks[0], decks[1], actions, conceded);
    }

    private static boolean isHeader(String marker) {
        if (HEADER.equals(marker)) {
            return true;
        }
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(marker.getBytes(StandardCharsets.UTF_8));
            return LEGACY_HEADER_SHA256.equals(HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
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

    /// The rules line's tokens after `rules`.
    static String rules(RuleSet rules) {
        var values = List.of(rules.roundsToWin(), rules.maxRounds(), rules.rowLimit(), rules.handLimit(),
                rules.initialDraw(), rules.roundDraw(), rules.firstPlayerMulligansRound1(),
                rules.secondPlayerMulligansRound1(), rules.laterRoundMulligans(), rules.extraMulligansPerSkippedDraw(),
                rules.tieGivesBothRoundWin(), rules.minDeckSize(), rules.minUnits(), rules.baseProvisions(),
                rules.maxBronzeCopies(), rules.maxGoldCopies(), rules.stratagemsPerDeck());
        var variants = rules.variants().isEmpty() ? "none" : EnumSet.copyOf(rules.variants()).stream()
                .map(RuleVariant::label).collect(Collectors.joining(","));
        var out = new StringJoiner(" ");
        for (int i = 0; i < values.size(); i++) {
            out.add(RULE_KEYS.get(i)).add(String.valueOf(values.get(i)));
        }
        return out.add(RULE_KEYS.getLast()).add(variants).toString();
    }

    private static RuleSet parseRules(String[] t, int lineNo) {
        if (t.length != 1 + 2 * RULE_KEYS.size() || !t[0].equals("rules")) {
            throw new ReplayFormatException(lineNo, "expected 'rules " + String.join(" <n> ", RULE_KEYS) + " <list>'");
        }
        var values = new LinkedHashMap<String, String>();
        for (int i = 1; i < t.length; i += 2) {
            if (values.put(t[i], t[i + 1]) != null) {
                throw new ReplayFormatException(lineNo, "'" + t[i] + "' given twice");
            }
        }
        if (!values.keySet().equals(new LinkedHashSet<>(RULE_KEYS))) {
            throw new ReplayFormatException(lineNo, "the rules line needs " + RULE_KEYS);
        }
        var tie = values.get("tie-gives-both");
        if (!tie.equals("true") && !tie.equals("false")) {
            throw new ReplayFormatException(lineNo, "not a boolean: '" + tie + "'");
        }
        int[] n = new int[RULE_KEYS.size()];
        for (int i = 0; i < n.length; i++) {
            if (i != 10 && i != n.length - 1) {
                n[i] = parseInt(values.get(RULE_KEYS.get(i)), lineNo);
            }
        }
        try {
            return new RuleSet(n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7], n[8], n[9], Boolean.parseBoolean(tie),
                    n[11], n[12], n[13], n[14], n[15], n[16], RuleVariant.parseList(values.get("variants")));
        } catch (IllegalArgumentException e) {
            throw new ReplayFormatException(lineNo, e.getMessage());
        }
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
