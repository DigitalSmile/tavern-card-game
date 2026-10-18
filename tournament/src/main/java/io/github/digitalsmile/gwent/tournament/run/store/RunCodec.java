package io.github.digitalsmile.gwent.tournament.run.store;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.JsonNumber;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonString;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.tournament.bracket.Bracket;
import io.github.digitalsmile.gwent.tournament.bracket.Placing;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.collection.AllowanceRules;
import io.github.digitalsmile.gwent.tournament.collection.CardCollection;
import io.github.digitalsmile.gwent.tournament.collection.Holding;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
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
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.CupStakes;
import io.github.digitalsmile.gwent.tournament.stake.Escrow;
import io.github.digitalsmile.gwent.tournament.stake.Payout;
import io.github.digitalsmile.gwent.tournament.stake.Pot;
import io.github.digitalsmile.gwent.tournament.stake.Stake;
import io.github.digitalsmile.gwent.tournament.stake.StakeRules;
import io.github.digitalsmile.gwent.tournament.stake.Transfer;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/// A Run as the Run file holds it (ADR 0168), schema 3:
///
/// ```json
/// {"schema": 3, "seed": 7, "mode": "classic",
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
///
/// Schema 2 adds a Modern Run's world (ADR 0183): `"modern": {"allowance": {"person": 130, "T1": 130, "T2": 138,
/// "T3": 145, "T4": 150, "perSeries": 2, "perCup": 4, "ceiling": 160}, "entrants": [{"id": "player",
/// "allowance": 130, "bound": [[122310, 2]], "unbound": [[122301, 2]]}]}`; a Cup's `"offFaction": "free"`
/// when it is not `none`; and a deck built around a Predefined deck, written as `{"deck": "nr-siege", "leader":
/// 202148, "stratagem": 202140, "cards": [122301, …]}` in a Lineup where the pool's deck is written as its id.
/// Schema 1 files read as before.
///
/// Schema 3 adds Stakes and the Pot (ADR 0185): a Modern Cup's `"stakes": {"on": true, "pot": "I", "payout":
/// "split", "paid": [{"entrant": "zyvik", "cards": [122310]}], "escrow": {"kind": "held", "band": "II", "a":
/// [132104], "b": [201604, 201604]}}` (the escrow's kind also `unstaked` with `why`: `stakes-off`,
/// `no-shared-band`, `declined`); the world's `"ledger": [[122310, "zyvik", "pot"]]`, every card moved; and a
/// finished Cup's `"pot": [[122310, "pot", "player"]]`, its payout. Older files read as before.
///
/// A multiplayer Cup's entrants (ADR 0202) are also `person-<place>` and `bye`, and its field rule `gathered`;
/// no single-player file holds them, and they need no schema of their own.
public final class RunCodec {

    /// The schema this game writes, and the newest it reads.
    public static final int SCHEMA = 3;
    /// How a person of a multiplayer Cup is named, before their place.
    private static final String PERSON = "person-";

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
            var object = JsonObject.builder().put("rules", rules(cup.rules())).put("seed", cup.seed())
                    .put("standings", JsonArray.ofStrings(cup.standings()))
                    .put("placing", cup.placing().name().toLowerCase(Locale.ROOT)).put("bonus", cup.bonus());
            if (!cup.pot().isEmpty()) {
                object.put("pot", transfers(cup.pot()));
            }
            finished.add(object.build());
        }
        root.put("finished", new JsonArray(finished));
        run.current().ifPresent(current -> root.put("current", current(current)));
        run.holdings().ifPresent(holdings -> root.put("modern", holdings(holdings)));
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
                        Placing.valueOf(cup.string("placing").toUpperCase(Locale.ROOT)), cup.integer("bonus"),
                        cup.find("pot").map(pot -> transfers(pot.asArray())).orElse(List.of()));
            });
            var current = root.find("current").map(value -> current(value.asObject()));
            var holdings = root.find("modern").map(value -> holdings(value.asObject()));
            return new Run(root.longInteger("seed"), Mode.valueOf(root.string("mode").toUpperCase(Locale.ROOT)),
                    finished, current, matches, holdings);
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
                .put("played", new JsonArray(played)).put("lineup", lineup(current.lineup()))
                .put("points", JsonArray.ofLongs(List.of(current.playerPoints(), current.opponentPoints())));
        if (current.offFaction() != OffFaction.NONE) {
            root.put("offFaction", current.offFaction().word());
        }
        current.stakes().ifPresent(stakes -> root.put("stakes", stakes(stakes)));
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
        var offFaction = root.find("offFaction").map(value -> OffFaction.parse(value.asText())).orElse(OffFaction.NONE);
        var stakes = root.find("stakes").map(value -> stakes(value.asObject()));
        return new CurrentCup(cup, lineup(root.array("lineup")), series, points.get(0).asInt(), points.get(1).asInt(),
                match, offFaction, stakes);
    }

    private JsonValue series(Series series) {
        var matches = new ArrayList<JsonValue>();
        for (var match : series.matches()) {
            var object = JsonObject.builder().put("a", match.deckA()).put("b", match.deckB());
            match.winner().ifPresent(side -> object.put("winner", side == Side.A ? "a" : "b"));
            matches.add(object.build());
        }
        return JsonObject.builder().put("a", lineup(series.lineupA())).put("b", lineup(series.lineupB()))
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
            case FieldRule.Gathered() -> JsonObject.builder().put("kind", "gathered");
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
            case "gathered" -> new FieldRule.Gathered();
            default -> throw new JsonException("unknown field rule '" + rule.string("kind") + "'");
        };
        var series = root.object("series");
        return new CupRules(root.integer("field"), field,
                BracketKind.valueOf(root.string("bracket").toUpperCase(Locale.ROOT)),
                new SeriesFormat(series.integer("length"), series.integer("lineup"), series.integer("bans")));
    }

    private JsonArray lineup(Lineup lineup) {
        return new JsonArray(lineup.decks().stream().map(this::deck).toList());
    }

    /// The pool's deck as its id; a deck built around it with its list.
    private JsonValue deck(PredefinedDeck deck) {
        var pooled = decks.find(deck.id()).orElseThrow(() -> new IllegalArgumentException("no deck " + deck.id()));
        if (pooled.list().equals(deck.list())) {
            return new JsonString(deck.id());
        }
        var list = deck.list();
        return JsonObject.builder().put("deck", deck.id()).put("leader", list.leaderId())
                .put("stratagem", list.stratagemId()).put("cards", JsonArray.ofLongs(list.cardIds())).build();
    }

    private Lineup lineup(JsonArray ids) {
        return new Lineup(ids.map(this::deck));
    }

    private PredefinedDeck deck(JsonValue value) {
        if (value instanceof JsonString(var id)) {
            return pooled(id);
        }
        var object = value.asObject();
        return pooled(object.string("deck")).withList(new DeckList(object.integer("leader"), object.integer("stratagem"),
                object.array("cards").map(JsonValue::asInt)));
    }

    private PredefinedDeck pooled(String id) {
        return decks.find(id).orElseThrow(() -> new JsonException("no deck " + id));
    }

    private static JsonValue holdings(Holdings holdings) {
        var rules = holdings.rules();
        var allowance = JsonObject.builder().put("person", rules.person());
        rules.characters().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> allowance.put(entry.getKey().name(), entry.getValue()));
        allowance.put("perSeries", rules.perSeries()).put("perCup", rules.perCup()).put("ceiling", rules.ceiling());
        var entrants = new ArrayList<JsonValue>();
        holdings.entrants().forEach((id, holding) -> entrants.add(JsonObject.builder().put("id", id)
                .put("allowance", holding.allowance()).put("bound", stock(holding.collection().bound()))
                .put("unbound", stock(holding.collection().unbound())).build()));
        return JsonObject.builder().put("allowance", allowance.build()).put("entrants", new JsonArray(entrants))
                .put("ledger", transfers(holdings.ledger())).build();
    }

    private static Holdings holdings(JsonObject root) {
        var allowance = root.object("allowance");
        var tiers = new EnumMap<StrengthTier, Integer>(StrengthTier.class);
        for (var tier : StrengthTier.values()) {
            allowance.find(tier.name()).ifPresent(value -> tiers.put(tier, value.asInt()));
        }
        var rules = new AllowanceRules(allowance.integer("person"), tiers, allowance.integer("perSeries"),
                allowance.integer("perCup"), allowance.integer("ceiling"));
        var entrants = new LinkedHashMap<String, Holding>();
        for (var value : root.array("entrants").values()) {
            var entrant = value.asObject();
            entrants.put(entrant.string("id"), new Holding(new CardCollection(stock(entrant.array("bound")),
                    stock(entrant.array("unbound"))), entrant.integer("allowance")));
        }
        return new Holdings(rules, entrants, root.find("ledger").map(value -> transfers(value.asArray())).orElse(List.of()));
    }

    private static JsonValue stakes(CupStakes stakes) {
        var rules = stakes.rules();
        var paid = new ArrayList<JsonValue>();
        stakes.pot().paid().forEach((entrant, stake) -> paid.add(JsonObject.builder().put("entrant", entrant)
                .put("cards", JsonArray.ofLongs(stake.cards())).build()));
        var root = JsonObject.builder().put("on", rules.on()).put("pot", rules.pot().name())
                .put("payout", rules.payout().word()).put("paid", new JsonArray(paid));
        stakes.escrow().ifPresent(escrow -> root.put("escrow", switch (escrow) {
            case Escrow.Held(var band, var a, var b) -> JsonObject.builder().put("kind", "held").put("band", band.name())
                    .put("a", JsonArray.ofLongs(a.cards())).put("b", JsonArray.ofLongs(b.cards())).build();
            case Escrow.Unstaked(var why) -> JsonObject.builder().put("kind", "unstaked")
                    .put("why", why.name().toLowerCase(Locale.ROOT).replace('_', '-')).build();
        }));
        return root.build();
    }

    private static CupStakes stakes(JsonObject root) {
        var rules = new StakeRules(root.bool("on", false), Band.parse(root.string("pot")),
                Payout.parse(root.string("payout")));
        var pot = Pot.EMPTY;
        for (var value : root.array("paid").values()) {
            var paid = value.asObject();
            pot = pot.with(paid.string("entrant"), new Stake(paid.array("cards").map(JsonValue::asInt)));
        }
        var escrow = root.find("escrow").map(JsonValue::asObject).map(object -> switch (object.string("kind")) {
            case "held" -> (Escrow) new Escrow.Held(Band.parse(object.string("band")),
                    new Stake(object.array("a").map(JsonValue::asInt)), new Stake(object.array("b").map(JsonValue::asInt)));
            case "unstaked" -> new Escrow.Unstaked(Escrow.Why.valueOf(object.string("why").toUpperCase(Locale.ROOT)
                    .replace('-', '_')));
            default -> throw new JsonException("unknown escrow '" + object.string("kind") + "'");
        });
        return new CupStakes(rules, pot, escrow);
    }

    private static JsonArray transfers(List<Transfer> transfers) {
        return new JsonArray(transfers.stream().<JsonValue>map(transfer -> new JsonArray(List.of(
                new JsonNumber(Integer.toString(transfer.card())), new JsonString(transfer.from()),
                new JsonString(transfer.to())))).toList());
    }

    private static List<Transfer> transfers(JsonArray values) {
        return values.map(value -> {
            var triple = value.asArray();
            return new Transfer(triple.get(0).asInt(), triple.get(1).asText(), triple.get(2).asText());
        });
    }

    private static JsonArray stock(CardStock stock) {
        return new JsonArray(stock.copies().entrySet().stream()
                .<JsonValue>map(entry -> JsonArray.ofLongs(List.of(entry.getKey(), entry.getValue()))).toList());
    }

    private static CardStock stock(JsonArray pairs) {
        var copies = new TreeMap<Integer, Integer>();
        for (var value : pairs.values()) {
            var pair = value.asArray();
            copies.put(pair.get(0).asInt(), pair.get(1).asInt());
        }
        return new CardStock(copies);
    }

    private Entrant entrant(String id) {
        if (id.equals(Entrant.PLAYER.id())) {
            return Entrant.PLAYER;
        }
        if (id.equals(Entrant.BYE.id())) {
            return Entrant.BYE;
        }
        if (id.startsWith(PERSON)) {
            try {
                return new Entrant.Person(Integer.parseInt(id.substring(PERSON.length())));
            } catch (IllegalArgumentException e) {
                throw new JsonException("no entrant " + id);
            }
        }
        return new Entrant.Seated(character(id));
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
