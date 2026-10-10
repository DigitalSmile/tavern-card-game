package io.github.digitalsmile.gwent.tournament.run.store;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.tournament.bracket.Bracket;
import io.github.digitalsmile.gwent.tournament.bracket.Placing;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;
import io.github.digitalsmile.gwent.tournament.cup.TierRange;
import io.github.digitalsmile.gwent.tournament.run.CurrentCup;
import io.github.digitalsmile.gwent.tournament.run.FinishedCup;
import io.github.digitalsmile.gwent.tournament.run.MatchInProgress;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import io.github.digitalsmile.gwent.tournament.series.SeriesMatch;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/// A Run as the Run file holds it (ADR 0168), schema 1:
///
/// ```json
/// {"schema": 1, "seed": 7, "mode": "classic",
///  "matches": [{"faction": "nilfgaard", "points": 162, "won": true}],
///  "finished": [{"rules": {…}, "seed": 9, "standings": ["velerad", …, "player"], "placing": "winner", "bonus": 625}],
///  "current": {"rules": {…}, "seed": 11, "entrants": ["cedric", …, "player"],
///              "played": [{"round": 0, "slot": 1, "winner": "a", "wins": [1, 0], "points": [150, 0]}],
///              "lineup": ["nr-siege"], "points": [0, 0],
///              "series": {"a": ["mo-swarm"], "b": ["nr-siege"], "bannedA": [], "bannedB": [],
///                         "matches": [{"a": "mo-swarm", "b": "nr-siege", "winner": "b"}]},
///              "match": {"player": "nr-siege", "opponent": "mo-swarm", "replay": "<replay format 2>"}}}
/// ```
///
/// The rules: `{"field": 8, "bracket": "knockout", "series": {"length": 1, "lineup": 1, "bans": 0},
/// "rule": {"kind": "tier", "low": "T1", "high": "T2", "faction": "nilfgaard"}}`, the rule's kind also
/// `picked` with `characters`, or `anyone`. The entrants are kept in seed order and the Series as played,
/// so a Run reads the same after the calibration or the Lineups' rules change.
public final class RunCodec {

    /// The schema this game writes, and the newest it reads.
    public static final int SCHEMA = 1;

    private final Roster roster;
    private final DeckPool decks;

    /// @param roster the Characters the file names
    /// @param decks  the decks it names
    public RunCodec(Roster roster, DeckPool decks) {
        this.roster = roster;
        this.decks = decks;
    }

    public JsonValue write(Run run) {
        var root = JsonObject.builder().put("schema", SCHEMA).put("seed", run.seed())
                .put("mode", run.mode().name().toLowerCase(Locale.ROOT));
        var matches = new ArrayList<JsonValue>();
        for (var match : run.matches()) {
            matches.add(JsonObject.builder().put("faction", word(match.faction())).put("points", match.points())
                    .put("won", match.won()).build());
        }
        root.put("matches", new JsonArray(matches));
        var finished = new ArrayList<JsonValue>();
        for (var cup : run.finished()) {
            finished.add(JsonObject.builder().put("rules", rules(cup.rules())).put("seed", cup.seed())
                    .put("standings", JsonArray.ofStrings(cup.standings()))
                    .put("placing", cup.placing().name().toLowerCase(Locale.ROOT)).put("bonus", cup.bonus()).build());
        }
        root.put("finished", new JsonArray(finished));
        run.current().ifPresent(current -> root.put("current", current(current)));
        return root.build();
    }

    /// The Run in `json`.
    ///
    /// @throws JsonException when it is not a Run this game reads
    public Run read(JsonValue json) {
        var root = json.asObject();
        int schema = root.integer("schema");
        if (schema < 1 || schema > SCHEMA) {
            throw new JsonException("Run schema " + schema + ", this game reads up to " + SCHEMA);
        }
        try {
            var matches = root.array("matches").map(value -> {
                var match = value.asObject();
                return new RunMatch(faction(match.string("faction")), match.integer("points"),
                        match.bool("won", false));
            });
            var finished = root.array("finished").map(value -> {
                var cup = value.asObject();
                return new FinishedCup(rules(cup.object("rules")), cup.longInteger("seed"),
                        cup.array("standings").map(JsonValue::asText),
                        Placing.valueOf(cup.string("placing").toUpperCase(Locale.ROOT)), cup.integer("bonus"));
            });
            var current = root.find("current").map(value -> current(value.asObject()));
            return new Run(root.longInteger("seed"), Mode.valueOf(root.string("mode").toUpperCase(Locale.ROOT)),
                    finished, current, matches);
        } catch (IllegalArgumentException | IllegalStateException | IndexOutOfBoundsException e) {
            throw new JsonException("not a Run: " + e.getMessage(), e);
        }
    }

    private JsonValue current(CurrentCup current) {
        var cup = current.cup();
        var played = new ArrayList<JsonValue>();
        for (var done : cup.bracket().played()) {
            var outcome = done.outcome();
            played.add(JsonObject.builder().put("round", done.fixture().round()).put("slot", done.fixture().slot())
                    .put("winner", outcome.winner() == Side.A ? "a" : "b")
                    .put("wins", JsonArray.ofLongs(List.of(outcome.winsA(), outcome.winsB())))
                    .put("points", JsonArray.ofLongs(List.of(outcome.pointsA(), outcome.pointsB()))).build());
        }
        var root = JsonObject.builder().put("rules", rules(cup.rules())).put("seed", cup.seed())
                .put("entrants", JsonArray.ofStrings(cup.bracket().seeded().stream().map(Entrant::id).toList()))
                .put("played", new JsonArray(played)).put("lineup", ids(current.lineup()))
                .put("points", JsonArray.ofLongs(List.of(current.playerPoints(), current.opponentPoints())));
        current.series().ifPresent(series -> root.put("series", series(series)));
        current.match().ifPresent(match -> root.put("match", JsonObject.builder().put("player", match.playerDeck())
                .put("opponent", match.opponentDeck()).put("replay", ReplayFormat.write(match.replay())).build()));
        return root.build();
    }

    private CurrentCup current(JsonObject root) {
        var rules = rules(root.object("rules"));
        var seeded = root.array("entrants").map(value -> entrant(value.asText()));
        Bracket bracket = Bracket.of(rules.bracket(), seeded);
        for (var value : root.array("played").values()) {
            var done = value.asObject();
            int round = done.integer("round");
            int slot = done.integer("slot");
            var fixture = bracket.pending().stream().filter(found -> found.round() == round && found.slot() == slot)
                    .findFirst().orElseThrow(() -> new JsonException("no Series " + round + "/" + slot + " to play"));
            var wins = done.array("wins");
            var points = done.array("points");
            bracket = bracket.record(fixture, new SeriesOutcome(side(done.string("winner")), wins.get(0).asInt(),
                    wins.get(1).asInt(), points.get(0).asInt(), points.get(1).asInt()));
        }
        var characters = seeded.stream().filter(entrant -> entrant instanceof Entrant.Seated)
                .map(entrant -> ((Entrant.Seated) entrant).character()).toList();
        var cup = new Cup(rules, root.longInteger("seed"), characters, bracket);
        var series = root.find("series").map(value -> series(value.asObject(), rules.format()));
        var points = root.array("points");
        var match = root.find("match").map(JsonValue::asObject).map(object -> new MatchInProgress(
                object.string("player"), object.string("opponent"), ReplayFormat.parse(object.string("replay"))));
        return new CurrentCup(cup, lineup(root.array("lineup")), series, points.get(0).asInt(), points.get(1).asInt(),
                match);
    }

    private JsonValue series(Series series) {
        var matches = new ArrayList<JsonValue>();
        for (var match : series.matches()) {
            var object = JsonObject.builder().put("a", match.deckA()).put("b", match.deckB());
            match.winner().ifPresent(side -> object.put("winner", side == Side.A ? "a" : "b"));
            matches.add(object.build());
        }
        return JsonObject.builder().put("a", ids(series.lineupA())).put("b", ids(series.lineupB()))
                .put("bannedA", JsonArray.ofStrings(series.bannedA()))
                .put("bannedB", JsonArray.ofStrings(series.bannedB())).put("matches", new JsonArray(matches)).build();
    }

    private Series series(JsonObject root, SeriesFormat format) {
        var matches = root.array("matches").map(value -> {
            var match = value.asObject();
            return new SeriesMatch(match.string("a"), match.string("b"),
                    match.find("winner").map(winner -> side(winner.asText())));
        });
        return new Series(format, lineup(root.array("a")), lineup(root.array("b")),
                root.array("bannedA").map(JsonValue::asText), root.array("bannedB").map(JsonValue::asText), matches);
    }

    private static JsonValue rules(CupRules rules) {
        var rule = switch (rules.rule()) {
            case FieldRule.HandPicked(var characters) -> JsonObject.builder().put("kind", "picked")
                    .put("characters", JsonArray.ofStrings(characters.stream().map(CharacterProfile::id).toList()));
            case FieldRule.ByTier(var tiers, var faction) -> {
                var object = JsonObject.builder().put("kind", "tier").put("low", tiers.low().name())
                        .put("high", tiers.high().name());
                faction.ifPresent(found -> object.put("faction", word(found)));
                yield object;
            }
            case FieldRule.Anyone() -> JsonObject.builder().put("kind", "anyone");
        };
        var format = rules.format();
        return JsonObject.builder().put("field", rules.field())
                .put("bracket", rules.bracket().name().toLowerCase(Locale.ROOT))
                .put("series", JsonObject.builder().put("length", format.length()).put("lineup", format.lineup())
                        .put("bans", format.bans()).build())
                .put("rule", rule.build()).build();
    }

    private CupRules rules(JsonObject root) {
        var rule = root.object("rule");
        FieldRule field = switch (rule.string("kind")) {
            case "picked" -> new FieldRule.HandPicked(rule.array("characters").map(value -> character(value.asText())));
            case "tier" -> new FieldRule.ByTier(new TierRange(StrengthTier.parse(rule.string("low")),
                    StrengthTier.parse(rule.string("high"))), rule.find("faction").map(value -> faction(value.asText())));
            case "anyone" -> new FieldRule.Anyone();
            default -> throw new JsonException("unknown field rule '" + rule.string("kind") + "'");
        };
        var series = root.object("series");
        return new CupRules(root.integer("field"), field,
                BracketKind.valueOf(root.string("bracket").toUpperCase(Locale.ROOT)),
                new SeriesFormat(series.integer("length"), series.integer("lineup"), series.integer("bans")));
    }

    private static JsonArray ids(Lineup lineup) {
        return JsonArray.ofStrings(lineup.decks().stream().map(deck -> deck.id()).toList());
    }

    private Lineup lineup(JsonArray ids) {
        return new Lineup(ids.map(value -> decks.find(value.asText())
                .orElseThrow(() -> new JsonException("no deck " + value.asText()))));
    }

    private Entrant entrant(String id) {
        return id.equals(Entrant.PLAYER.id()) ? Entrant.PLAYER : new Entrant.Seated(character(id));
    }

    private CharacterProfile character(String id) {
        return roster.find(id).orElseThrow(() -> new JsonException("no Character " + id));
    }

    private static Side side(String word) {
        return switch (word) {
            case "a" -> Side.A;
            case "b" -> Side.B;
            default -> throw new JsonException("no side '" + word + "'");
        };
    }

    static String word(Faction faction) {
        return faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    static Faction faction(String word) {
        for (var faction : Faction.values()) {
            if (word(faction).equals(word)) {
                return faction;
            }
        }
        throw new JsonException("unknown faction '" + word + "'");
    }
}
