package io.github.digitalsmile.gwent.tournament.run.store;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonString;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.codec.Adapter;
import io.github.digitalsmile.gwent.json.codec.Naming;
import io.github.digitalsmile.gwent.json.codec.WireCodec;
import io.github.digitalsmile.gwent.json.codec.WireException;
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
import io.github.digitalsmile.gwent.rules.replay.Replay;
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
import io.github.digitalsmile.gwent.tournament.cup.Field;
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

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
///
/// Schema 3 adds Stakes and the Pot (ADR 0185): a Modern Cup's `"stakes": {"on": true, "pot": "I", "payout":
/// "split", "paid": [{"entrant": "zyvik", "cards": [122310]}], "escrow": {"kind": "held", "band": "II", "a":
/// [132104], "b": [201604, 201604]}}` (the escrow's kind also `unstaked` with `why`: `stakes-off`,
/// `no-shared-band`, `declined`); the world's `"ledger": [[122310, "zyvik", "pot"]]`, every card moved; and a
/// finished Cup's `"pot": [[122310, "pot", "player"]]`, its payout.
///
/// A multiplayer Cup's entrants (ADR 0202) are also `person-<place>` and `bye`, and its field rule `gathered`;
/// no single-player file holds them, and they need no schema of their own.
///
/// The file's objects are the records below, which a [WireCodec] writes in their members' order (ADR 0229): the
/// enums and the kinds in words, an empty `Optional` left out. The game's types go via them; a Tier, a band, a
/// Character, an entrant, a deck, a replay, a Stake, a card moved, a Collection and the allowances by an
/// [Adapter]. A Collection's cards are written in card id order. A file of schema 1 or 2 is [#migrate]d to schema
/// 3 before it is read, so every Run file the game wrote reads as it did.
public final class RunCodec {

    /// The schema this game writes, and the newest it reads.
    public static final int SCHEMA = 3;
    /// How a person of a multiplayer Cup is named, before their place.
    private static final String PERSON = "person-";

    private final Roster roster;
    private final DeckPool decks;
    private final WireCodec codec;

    /// @param roster the Characters the file names
    /// @param decks  the decks it names
    public RunCodec(Roster roster, DeckPool decks) {
        this.roster = roster;
        this.decks = decks;
        codec = WireCodec.builder().naming(Naming.WORDS).typeMember("kind").omitEmpty()
                .adapt(StrengthTier.class, Adapter.ofString(StrengthTier::name, StrengthTier::parse))
                .adapt(Band.class, Adapter.ofString(Band::name, Band::parse))
                .adapt(CharacterProfile.class, Adapter.ofString(CharacterProfile::id, this::character))
                .adapt(Entrant.class, Adapter.ofString(Entrant::id, this::entrant))
                .adapt(Replay.class, Adapter.ofString(ReplayFormat::write, ReplayFormat::parse))
                .adapt(PredefinedDeck.class, Adapter.of(this::deck, this::deck))
                .adapt(Stake.class, Adapter.of(stake -> JsonArray.ofLongs(stake.cards()),
                        json -> new Stake(json.asArray().map(JsonValue::asInt))))
                .adapt(Transfer.class, Adapter.of(RunCodec::transfer, RunCodec::transfer))
                .adapt(AllowanceRules.class, Adapter.of(RunCodec::allowance, RunCodec::allowance))
                .via(Run.class, RunFile.class, RunFile::of, RunFile::run)
                .via(FinishedCup.class, FinishedFile.class, FinishedFile::of, FinishedFile::cup)
                .via(CupRules.class, RulesFile.class, RulesFile::of, RulesFile::rules)
                .via(FieldRule.class, RuleFile.class, RuleFile::of, RuleFile::rule)
                .via(CurrentCup.class, CurrentFile.class, CurrentFile::of, CurrentFile::cup)
                .via(SeriesMatch.class, PlayFile.class, PlayFile::of, PlayFile::match)
                .via(MatchInProgress.class, MatchFile.class, MatchFile::of, MatchFile::match)
                .via(CupStakes.class, StakesFile.class, StakesFile::of, StakesFile::stakes)
                .via(Holdings.class, ModernFile.class, ModernFile::of, ModernFile::holdings)
                .build();
        codec.check(Run.class);
    }

    public JsonValue write(Run run) {
        return codec.write(Run.class, run);
    }

    /// The Run in `json`.
    ///
    /// @throws JsonException when it is not a Run this game reads
    public Run read(JsonValue json) {
        var root = migrate(json.asObject());
        try {
            return codec.read(Run.class, root);
        } catch (WireException e) {
            throw new JsonException("not a Run: " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------- the schemas

    /// `root` as schema 3 has it. Each schema only added members: schema 2 the Modern world, a Cup's off-faction
    /// rule and the built decks, which no schema 1 file holds; schema 3 the Stakes and the Pots, and the world's
    /// ledger, which a schema 2 file's Modern world lacks: it is empty, no card having moved.
    static JsonObject migrate(JsonObject root) {
        int schema = root.integer("schema");
        if (schema < 1 || schema > SCHEMA) {
            throw new JsonException("Run schema " + schema + ", this game reads up to " + SCHEMA);
        }
        if (schema == SCHEMA) {
            return root;
        }
        var members = new LinkedHashMap<>(root.members());
        members.put("schema", JsonValue.of(SCHEMA));
        if (members.get("modern") instanceof JsonObject modern && !modern.has("ledger")) {
            var world = new LinkedHashMap<>(modern.members());
            world.put("ledger", new JsonArray(List.of()));
            members.put("modern", new JsonObject(world));
        }
        return new JsonObject(members);
    }

    // ---------------------------------------------------------------- the file's objects

    /// The file.
    private record RunFile(int schema, long seed, Mode mode, List<RunMatch> matches, List<FinishedCup> finished,
                           Optional<CurrentCup> current, Optional<Holdings> modern) {

        static RunFile of(Run run) {
            return new RunFile(SCHEMA, run.seed(), run.mode(), run.matches(), run.finished(), run.current(),
                    run.holdings());
        }

        Run run() {
            return new Run(seed, mode, finished, current, matches, modern);
        }
    }

    /// A Cup played; its Pot's payout only when it paid one.
    private record FinishedFile(CupRules rules, long seed, List<String> standings, Placing placing, int bonus,
                                Optional<List<Transfer>> pot) {

        static FinishedFile of(FinishedCup cup) {
            return new FinishedFile(cup.rules(), cup.seed(), cup.standings(), cup.placing(), cup.bonus(),
                    cup.pot().isEmpty() ? Optional.empty() : Optional.of(cup.pot()));
        }

        FinishedCup cup() {
            return new FinishedCup(rules, seed, standings, placing, bonus, pot.orElse(List.of()));
        }
    }

    private record RulesFile(int field, BracketKind bracket, SeriesFormat series, FieldRule rule) {

        static RulesFile of(CupRules rules) {
            return new RulesFile(rules.field(), rules.bracket(), rules.format(), rules.rule());
        }

        CupRules rules() {
            return new CupRules(field, rule, bracket, series);
        }
    }

    /// A field rule, by its kind.
    private sealed interface RuleFile {

        record Tier(StrengthTier low, StrengthTier high, Optional<Faction> faction) implements RuleFile {
        }

        record Picked(List<CharacterProfile> characters) implements RuleFile {
        }

        record Anyone() implements RuleFile {
        }

        record Gathered() implements RuleFile {
        }

        static RuleFile of(FieldRule rule) {
            return switch (rule) {
                case FieldRule.ByTier(var tiers, var faction) -> new Tier(tiers.low(), tiers.high(), faction);
                case FieldRule.HandPicked(var characters) -> new Picked(characters);
                case FieldRule.Anyone() -> new Anyone();
                case FieldRule.Gathered() -> new Gathered();
            };
        }

        default FieldRule rule() {
            return switch (this) {
                case Tier(var low, var high, var faction) -> new FieldRule.ByTier(new TierRange(low, high), faction);
                case Picked(var characters) -> new FieldRule.HandPicked(characters);
                case Anyone() -> new FieldRule.Anyone();
                case Gathered() -> new FieldRule.Gathered();
            };
        }
    }

    /// The Cup the Run is in: its entrants in seed order and its Series as played, the Bracket played again from
    /// them; the player's and their opponent's points, in that order; the off-faction rule unless `none`.
    private record CurrentFile(CupRules rules, long seed, List<Entrant> entrants, List<PlayedFile> played,
                               List<PredefinedDeck> lineup, List<Integer> points, Optional<OffFaction> offFaction,
                               Optional<CupStakes> stakes, Optional<SeriesFile> series,
                               Optional<MatchInProgress> match) {

        static CurrentFile of(CurrentCup current) {
            var cup = current.cup();
            var played = cup.bracket().played().stream().map(done -> PlayedFile.of(done.fixture().round(),
                    done.fixture().slot(), done.outcome())).toList();
            return new CurrentFile(cup.rules(), cup.seed(), cup.bracket().seeded(), played, current.lineup().decks(),
                    List.of(current.playerPoints(), current.opponentPoints()),
                    Optional.of(current.offFaction()).filter(rule -> rule != OffFaction.NONE), current.stakes(),
                    current.series().map(SeriesFile::of), current.match());
        }

        CurrentCup cup() {
            Bracket bracket = Bracket.of(rules.bracket(), entrants);
            for (var done : played) {
                var fixture = bracket.pending().stream()
                        .filter(found -> found.round() == done.round() && found.slot() == done.slot()).findFirst()
                        .orElseThrow(() -> new JsonException("no Series " + done.round() + "/" + done.slot()
                                + " to play"));
                bracket = bracket.record(fixture, done.outcome());
            }
            var cup = new Cup(rules, seed, Field.characters(entrants), bracket);
            return new CurrentCup(cup, new Lineup(lineup), series.map(found -> found.series(rules.format())),
                    pair(points).getFirst(), pair(points).getLast(), match, offFaction.orElse(OffFaction.NONE), stakes);
        }
    }

    /// A Series of the Cup played: who took it, and A's then B's wins and points.
    private record PlayedFile(int round, int slot, Side winner, List<Integer> wins, List<Integer> points) {

        static PlayedFile of(int round, int slot, SeriesOutcome outcome) {
            return new PlayedFile(round, slot, outcome.winner(), List.of(outcome.winsA(), outcome.winsB()),
                    List.of(outcome.pointsA(), outcome.pointsB()));
        }

        SeriesOutcome outcome() {
            return new SeriesOutcome(winner, pair(wins).getFirst(), pair(wins).getLast(), pair(points).getFirst(),
                    pair(points).getLast());
        }
    }

    /// The player's Series in progress; its format is the Cup's.
    private record SeriesFile(List<PredefinedDeck> a, List<PredefinedDeck> b, List<String> bannedA,
                              List<String> bannedB, List<SeriesMatch> matches) {

        static SeriesFile of(Series series) {
            return new SeriesFile(series.lineupA().decks(), series.lineupB().decks(), series.bannedA(),
                    series.bannedB(), series.matches());
        }

        Series series(SeriesFormat format) {
            return new Series(format, new Lineup(a), new Lineup(b), bannedA, bannedB, matches);
        }
    }

    /// A Match of the Series: A's deck, B's, and who won it.
    private record PlayFile(String a, String b, Optional<Side> winner) {

        static PlayFile of(SeriesMatch match) {
            return new PlayFile(match.deckA(), match.deckB(), match.winner());
        }

        SeriesMatch match() {
            return new SeriesMatch(a, b, winner);
        }
    }

    private record MatchFile(String player, String opponent, Replay replay) {

        static MatchFile of(MatchInProgress match) {
            return new MatchFile(match.playerDeck(), match.opponentDeck(), match.replay());
        }

        MatchInProgress match() {
            return new MatchInProgress(player, opponent, replay);
        }
    }

    /// A Modern Cup's Stakes: their rules, the Pot paid in the order paid, and the player's Series' escrow.
    private record StakesFile(boolean on, Band pot, Payout payout, List<PaidFile> paid, Optional<Escrow> escrow) {

        static StakesFile of(CupStakes stakes) {
            var rules = stakes.rules();
            return new StakesFile(rules.on(), rules.pot(), rules.payout(), stakes.pot().paid().entrySet().stream()
                    .map(entry -> new PaidFile(entry.getKey(), entry.getValue())).toList(), stakes.escrow());
        }

        CupStakes stakes() {
            var into = Pot.EMPTY;
            for (var entrant : paid) {
                into = into.with(entrant.entrant(), entrant.cards());
            }
            return new CupStakes(new StakeRules(on, pot, payout), into, escrow);
        }
    }

    private record PaidFile(String entrant, Stake cards) {
    }

    /// A Modern Run's world: the allowances, every entrant's Collection, the player's first, and every card moved.
    private record ModernFile(AllowanceRules allowance, List<HoldingFile> entrants, List<Transfer> ledger) {

        static ModernFile of(Holdings holdings) {
            return new ModernFile(holdings.rules(), holdings.entrants().entrySet().stream()
                    .map(entry -> HoldingFile.of(entry.getKey(), entry.getValue())).toList(), holdings.ledger());
        }

        Holdings holdings() {
            var held = new LinkedHashMap<String, Holding>();
            for (var entrant : entrants) {
                held.put(entrant.id(), entrant.holding());
            }
            return new Holdings(allowance, held, ledger);
        }
    }

    /// An entrant's Collection: each card's copies, as `[card, copies]`.
    private record HoldingFile(String id, int allowance, Map<Integer, Integer> bound, Map<Integer, Integer> unbound) {

        static HoldingFile of(String id, Holding holding) {
            return new HoldingFile(id, holding.allowance(), holding.collection().bound().copies(),
                    holding.collection().unbound().copies());
        }

        Holding holding() {
            return new Holding(new CardCollection(new CardStock(bound), new CardStock(unbound)), allowance);
        }
    }

    /// `values`, which must be a pair.
    private static List<Integer> pair(List<Integer> values) {
        if (values.size() != 2) {
            throw new IllegalArgumentException("a pair of " + values.size());
        }
        return values;
    }

    // ---------------------------------------------------------------- the adapters

    /// The pool's deck as its id; a deck built around it as `{"deck", "leader", "stratagem", "cards"}`.
    private JsonValue deck(PredefinedDeck deck) {
        var pooled = decks.find(deck.id()).orElseThrow(() -> new IllegalArgumentException("no deck " + deck.id()));
        if (pooled.list().equals(deck.list())) {
            return new JsonString(deck.id());
        }
        var list = deck.list();
        return JsonObject.builder().put("deck", deck.id()).put("leader", list.leaderId())
                .put("stratagem", list.stratagemId()).put("cards", JsonArray.ofLongs(list.cardIds())).build();
    }

    private PredefinedDeck deck(JsonValue json) {
        if (json instanceof JsonString(var id)) {
            return pooled(id);
        }
        var object = json.asObject();
        return pooled(object.string("deck")).withList(new DeckList(object.integer("leader"),
                object.integer("stratagem"), object.array("cards").map(JsonValue::asInt)));
    }

    private PredefinedDeck pooled(String id) {
        return decks.find(id).orElseThrow(() -> new JsonException("no deck " + id));
    }

    /// A card moved as `[card, from, to]`.
    private static JsonValue transfer(Transfer transfer) {
        return new JsonArray(List.of(JsonValue.of(transfer.card()), JsonValue.of(transfer.from()),
                JsonValue.of(transfer.to())));
    }

    private static Transfer transfer(JsonValue json) {
        var triple = json.asArray();
        if (triple.size() != 3) {
            throw new IllegalArgumentException("a card moved as " + triple.size() + " values");
        }
        return new Transfer(triple.get(0).asInt(), triple.get(1).asText(), triple.get(2).asText());
    }

    /// The allowances: a person's, each Tier's that has one under its name, in Tier order, and the growth.
    private static JsonValue allowance(AllowanceRules rules) {
        var allowance = JsonObject.builder().put("person", rules.person());
        for (var tier : StrengthTier.values()) {
            var found = rules.characters().get(tier);
            if (found != null) {
                allowance.put(tier.name(), found);
            }
        }
        return allowance.put("perSeries", rules.perSeries()).put("perCup", rules.perCup())
                .put("ceiling", rules.ceiling()).build();
    }

    private static AllowanceRules allowance(JsonValue json) {
        var allowance = json.asObject();
        var tiers = new EnumMap<StrengthTier, Integer>(StrengthTier.class);
        for (var tier : StrengthTier.values()) {
            allowance.find(tier.name()).ifPresent(value -> tiers.put(tier, value.asInt()));
        }
        return new AllowanceRules(allowance.integer("person"), tiers, allowance.integer("perSeries"),
                allowance.integer("perCup"), allowance.integer("ceiling"));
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
            } catch (IllegalArgumentException _) {
                throw new JsonException("no entrant " + id);
            }
        }
        return new Entrant.Seated(character(id));
    }

    private CharacterProfile character(String id) {
        return roster.find(id).orElseThrow(() -> new JsonException("no Character " + id));
    }
}
