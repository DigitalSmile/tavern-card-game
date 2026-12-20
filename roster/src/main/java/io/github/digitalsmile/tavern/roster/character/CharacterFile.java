package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.belief.BeliefFlaw;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.character.Mask;
import io.github.digitalsmile.tavern.ai.character.Values;
import io.github.digitalsmile.tavern.ai.character.rule.AnswerDamage;
import io.github.digitalsmile.tavern.ai.character.rule.AnswerEngines;
import io.github.digitalsmile.tavern.ai.character.rule.BalanceRows;
import io.github.digitalsmile.tavern.ai.character.rule.BiggestPlay;
import io.github.digitalsmile.tavern.ai.character.rule.BleedAfterWinning;
import io.github.digitalsmile.tavern.ai.character.rule.BleedToPassPoint;
import io.github.digitalsmile.tavern.ai.character.rule.BoostGraceFirst;
import io.github.digitalsmile.tavern.ai.character.rule.BuildOne;
import io.github.digitalsmile.tavern.ai.character.rule.ConsumeLargest;
import io.github.digitalsmile.tavern.ai.character.rule.DrawFirst;
import io.github.digitalsmile.tavern.ai.character.rule.EngineOrder;
import io.github.digitalsmile.tavern.ai.character.rule.FinishWounded;
import io.github.digitalsmile.tavern.ai.character.rule.FinisherLast;
import io.github.digitalsmile.tavern.ai.character.rule.FlawRule;
import io.github.digitalsmile.tavern.ai.character.rule.Grudge;
import io.github.digitalsmile.tavern.ai.character.rule.HoldAnswerToTheirLast;
import io.github.digitalsmile.tavern.ai.character.rule.HoldBestGoldUntil;
import io.github.digitalsmile.tavern.ai.character.rule.KeepAnswer;
import io.github.digitalsmile.tavern.ai.character.rule.KeepForLastSay;
import io.github.digitalsmile.tavern.ai.character.rule.LockFirstEngine;
import io.github.digitalsmile.tavern.ai.character.rule.MoveFromFullestRow;
import io.github.digitalsmile.tavern.ai.character.rule.NeverDryPass;
import io.github.digitalsmile.tavern.ai.character.rule.NeverPassBehind;
import io.github.digitalsmile.tavern.ai.character.rule.NeverPassFirst;
import io.github.digitalsmile.tavern.ai.character.rule.NewCategoryFirst;
import io.github.digitalsmile.tavern.ai.character.rule.NoBleed;
import io.github.digitalsmile.tavern.ai.character.rule.NoCardDown;
import io.github.digitalsmile.tavern.ai.character.rule.NoConcedeAfterGold;
import io.github.digitalsmile.tavern.ai.character.rule.NoGoldIn;
import io.github.digitalsmile.tavern.ai.character.rule.NoLeaderBefore;
import io.github.digitalsmile.tavern.ai.character.rule.NoLeaderBeforeTheirGold;
import io.github.digitalsmile.tavern.ai.character.rule.NoLossOnEvenCards;
import io.github.digitalsmile.tavern.ai.character.rule.NoPassBeforePlays;
import io.github.digitalsmile.tavern.ai.character.rule.NoPassHolding;
import io.github.digitalsmile.tavern.ai.character.rule.NoPassWhileEngines;
import io.github.digitalsmile.tavern.ai.character.rule.NotStrongestFirst;
import io.github.digitalsmile.tavern.ai.character.rule.OpenWithEngine;
import io.github.digitalsmile.tavern.ai.character.rule.OpenWithStrongest;
import io.github.digitalsmile.tavern.ai.character.rule.PassAtLead;
import io.github.digitalsmile.tavern.ai.character.rule.PassAtMargin;
import io.github.digitalsmile.tavern.ai.character.rule.PassWhenAhead;
import io.github.digitalsmile.tavern.ai.character.rule.PassWhenAheadAfterTheirPass;
import io.github.digitalsmile.tavern.ai.character.rule.PlayStrongest;
import io.github.digitalsmile.tavern.ai.character.rule.ProtectFirst;
import io.github.digitalsmile.tavern.ai.character.rule.ProtectLowest;
import io.github.digitalsmile.tavern.ai.character.rule.RandomTargets;
import io.github.digitalsmile.tavern.ai.character.rule.ReactiveRemoval;
import io.github.digitalsmile.tavern.ai.character.rule.RemoveLowest;
import io.github.digitalsmile.tavern.ai.character.rule.Riposte;
import io.github.digitalsmile.tavern.ai.character.rule.RisingProvision;
import io.github.digitalsmile.tavern.ai.character.rule.RowEffectOn;
import io.github.digitalsmile.tavern.ai.character.rule.SignatureRule;
import io.github.digitalsmile.tavern.ai.character.rule.SpareGolds;
import io.github.digitalsmile.tavern.ai.character.rule.StackOneRow;
import io.github.digitalsmile.tavern.ai.character.rule.StopAtCardParity;
import io.github.digitalsmile.tavern.ai.character.rule.WaitForTarget;
import io.github.digitalsmile.tavern.ai.character.rule.WoundBeforePayoff;
import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.ai.tree.Conduct;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/// A Character file of the roster (ADR 0099):
///
/// ```json
/// {
///   "id": "zyvik", "origin": "W2", "tier": "T2", "deck": "nr-siege",
///   "name": {"en": "Zyvik", "ru": "Зивик"},
///   "title": {"en": "Kaedweni sergeant", "ru": "каэдвенский сержант"},
///   "values": {"tempo": 1.4, "cards": 0.6, "risk": 0.5},
///   "signature": [{"text": {"en": "Never passes first in Round 1", "ru": "…"},
///                  "rule": "never-pass-first", "round": 1}],
///   "flaws": [{"text": {"en": "Tilt: every gold he loses raises risk", "ru": "…"}}],
///   "memory": ["pass-point"],
///   "budget": {"iterations": 600, "noise": 2.0}
/// }
/// ```
///
/// A Flaw's `mask` lists the terms it sets to zero (`tempo`, `cards`, `engine`, `hazard`, `finisher`) or
/// halves (`hazard-halved`), its `belief` what it gets wrong (`no-counting`, `paranoid`, `consistent`,
/// `frozen`, ADR 0104), its `rule` the actions it leaves out (`protect-lowest`, `wait-for-target` with
/// `keyword` and `power`, `grudge`, `never-pass-behind` with `round`, `biggest-play`), its `tilt` the risk gained per gold lost (ADR 0105), its `hunger`
/// the risk gained after two card plays without a Consume, its `gamble` the risk gained per round lost
/// and its `noise` what it multiplies the Budget's noise by (ADR 0116).
///
/// A Value left out is neutral. A Budget, or any of its `iterations`, `noise`, `prior`, `depth`, `slip`
/// and `blunder`, left out is the Tier's ([StrengthTier#budget]). A Signature rule without `rule`, and a
/// Flaw with neither `mask` nor `belief`, are kept as words. The rules' words and their parameters:
///
/// | `rule` | Parameters |
/// |---|---|
/// | `pass-when-ahead-after-their-pass`, `open-with-strongest`, `never-dry-pass`, `no-concede-after-gold`, `no-leader-before-their-gold`, `stop-at-card-parity`, `rising-provision`, `not-strongest-first` | — |
/// | `no-leader-before` | `round`, `unless-losing` (default false) |
/// | `never-pass-first`, `no-gold-in`, `no-loss-on-even-cards`, `hold-best-gold-until` | `round` |
/// | `pass-at-lead` | `round`, `lead` |
/// | `answer-engine`, `lock-first-engine`, `boost-grace-first`, `protect-first`, `draw-first`, `keep-answer`, `riposte` | — (the card classes, ADR 0105) |
/// | `worst-case` | `points`: a conduct of the search, not a filter |
/// | `pass-when-safe` | `chance`: a conduct of the search, not a filter |
/// | `row-effect-on` | `aim`: `fullest` or `latest` (ADR 0116) |
/// | `units-first` | `points`: a conduct of the search, not a filter (ADR 0116) |
/// | `pass-when-ahead`, `finisher-last` (`last-say`, default false) | — (ADR 0116) |
/// | `never-pass-behind` | `round`, 0 for every round; also a Flaw rule (ADR 0116) |
/// | `wound-before-payoff`, `finish-wounded`, `spare-golds` | — (the card classes, ADR 0116) |
/// | `balance-rows` | — (ADR 0116) |
/// | `open-with-engine` | — (the card classes, ADR 0116) |
/// | `no-bleed` | — (ADR 0116) |
/// | `answer-damage` | — (the card classes, ADR 0116) |
/// | `move-from-fullest-row` | — (the card classes, ADR 0116) |
/// | `no-card-down` | — (ADR 0116) |
/// | `no-pass-holding` | `category`: the dump's category, `Trap` (ADR 0116) |
/// | `new-category-first` | — (ADR 0116) |
/// | `bleed-to-pass-point` | `cards`: the opponent's hand he bleeds to; the Dossier's `pass-point` moves it (ADR 0116) |
/// | `remove-lowest` | — (a Flaw's; the card classes, ADR 0116) |
/// | `reactive-removal` | — (a Flaw's; the card classes, ADR 0116) |
/// | `build-one` | — (a Flaw's; the card classes and keyword `armor`, ADR 0116) |
/// | `play-strongest` | — (ADR 0116) |
/// | `no-pass-before-plays` | `cards` (ADR 0116) |
/// | `keep-for-last-say` | — (the card classes, ADR 0116) |
/// | `consume-largest` | — (ADR 0116) |
/// | `pass-at-margin` | `margin`; the Dossier's `max-burst` moves it (ADR 0116) |
/// | `no-pass-while-engines` | — (the card classes, ADR 0116) |
/// | `hold-answer-to-their-last` | — (the card classes, ADR 0116) |
/// | `bleed-after-winning` | — (ADR 0116) |
/// | `stack-one-row` | —: a Flaw's `rule` (ADR 0116) |
/// | `random-targets` | —: a Flaw's `rule` (ADR 0116) |
/// | `engine-order` | — (the card classes): a Flaw's `rule` (ADR 0116) |
public final class CharacterFile {

    private CharacterFile() {
    }

    /// The Character in `json`, playing a deck of `decks`.
    ///
    /// @throws JsonException when it is not a Character file, or its deck is not in the pool
    public static CharacterProfile read(JsonValue json, DeckPool decks) {
        var root = json.asObject();
        try {
            var id = root.string("id");
            var deck = decks.find(root.string("deck"))
                    .orElseThrow(() -> new JsonException(id + " plays the unknown deck " + root.string("deck")));
            var signature = root.has("signature") ? root.array("signature").map(entry -> signature(entry.asObject()))
                    : List.<Signature>of();
            var flaws = root.array("flaws").map(entry -> flaw(entry.asObject()));
            var memory = root.has("memory") ? root.array("memory").map(key -> MemoryKey.parse(key.asText()))
                    : List.<MemoryKey>of();
            var tier = StrengthTier.parse(root.string("tier"));
            return new CharacterProfile(id, text(root.object("name")), text(root.object("title")),
                    Origin.parse(root.string("origin")), tier, deck,
                    values(root.has("values") ? root.object("values") : JsonObject.builder().build()), signature, flaws,
                    memory, root.has("budget") ? budget(root.object("budget"), tier.budget()) : tier.budget());
        } catch (IllegalArgumentException e) {
            throw new JsonException("not a Character file: " + e.getMessage(), e);
        }
    }

    private static Localized text(JsonObject object) {
        var texts = new LinkedHashMap<String, String>();
        object.members().forEach((code, text) -> texts.put(code, text.asText()));
        return new Localized(texts);
    }

    private static Values values(JsonObject values) {
        for (var key : values.members().keySet()) {
            if (!List.of("tempo", "cards", "engine", "answers", "finisher", "risk").contains(key)) {
                throw new JsonException("no Value " + key);
            }
        }
        var neutral = Values.NEUTRAL;
        return new Values(number(values, "tempo", neutral.tempo()), number(values, "cards", neutral.cards()),
                number(values, "engine", neutral.engine()), number(values, "answers", neutral.answers()),
                number(values, "finisher", neutral.finisher()), number(values, "risk", neutral.risk()));
    }

    private static Budget budget(JsonObject budget, Budget base) {
        for (var key : budget.members().keySet()) {
            if (!List.of("iterations", "noise", "prior", "depth", "slip", "blunder").contains(key)) {
                throw new JsonException("no Budget field " + key);
            }
        }
        return new Budget(budget.has("iterations") ? budget.integer("iterations") : base.iterations(),
                number(budget, "noise", base.noise()), number(budget, "prior", base.prior()),
                budget.has("depth") ? budget.integer("depth") : base.depth(), number(budget, "slip", base.slip()),
                number(budget, "blunder", base.blunder()), base.timeCap());
    }

    private static double number(JsonObject object, String key, double fallback) {
        return object.find(key).map(value -> Double.parseDouble(value.asText())).orElse(fallback);
    }

    private static Signature signature(JsonObject entry) {
        var text = text(entry.object("text"));
        if (!entry.has("rule")) {
            return new Signature(text, Optional.empty());
        }
        return switch (entry.string("rule")) {
            case "worst-case" -> new Signature(text, Optional.empty(),
                    Optional.of(new Conduct(number(entry, "points", 0), 0, 0)));
            case "pass-when-safe" -> new Signature(text, Optional.empty(),
                    Optional.of(new Conduct(0, number(entry, "chance", 0), 0)));
            case "units-first" -> new Signature(text, Optional.empty(),
                    Optional.of(Conduct.PLAIN.withUnitsFirst(number(entry, "points", 0))));
            default -> new Signature(text, Optional.of(rule(entry)));
        };
    }

    private static SignatureRule rule(JsonObject entry) {
        var word = entry.string("rule");
        return switch (word) {
            case "pass-when-ahead-after-their-pass" -> new PassWhenAheadAfterTheirPass();
            case "no-leader-before" -> new NoLeaderBefore(entry.integer("round"), entry.bool("unless-losing", false));
            case "never-pass-first" -> new NeverPassFirst(entry.integer("round"));
            case "open-with-strongest" -> new OpenWithStrongest();
            case "never-dry-pass" -> new NeverDryPass();
            case "no-concede-after-gold" -> new NoConcedeAfterGold();
            case "no-leader-before-their-gold" -> new NoLeaderBeforeTheirGold();
            case "stop-at-card-parity" -> new StopAtCardParity();
            case "no-gold-in" -> new NoGoldIn(entry.integer("round"));
            case "rising-provision" -> new RisingProvision();
            case "not-strongest-first" -> new NotStrongestFirst();
            case "hold-best-gold-until" -> new HoldBestGoldUntil(entry.integer("round"));
            case "pass-at-lead" -> new PassAtLead(entry.integer("round"), entry.integer("lead"));
            case "no-loss-on-even-cards" -> new NoLossOnEvenCards(entry.integer("round"));
            case "answer-engine" -> new AnswerEngines(CardClasses.NONE);
            case "lock-first-engine" -> new LockFirstEngine(CardClasses.NONE);
            case "boost-grace-first" -> new BoostGraceFirst(CardClasses.NONE);
            case "protect-first" -> new ProtectFirst(CardClasses.NONE);
            case "draw-first" -> new DrawFirst(CardClasses.NONE);
            case "keep-answer" -> new KeepAnswer(CardClasses.NONE);
            case "riposte" -> new Riposte();
            case "row-effect-on" -> new RowEffectOn(RowEffectOn.Aim.valueOf(entry.string("aim").toUpperCase(Locale.ROOT)));
            case "never-pass-behind" -> new NeverPassBehind(entry.integer("round"));
            case "pass-when-ahead" -> new PassWhenAhead();
            case "wound-before-payoff" -> new WoundBeforePayoff(CardClasses.NONE);
            case "finish-wounded" -> new FinishWounded(CardClasses.NONE);
            case "finisher-last" -> new FinisherLast(entry.bool("last-say", false));
            case "spare-golds" -> new SpareGolds(CardClasses.NONE);
            case "balance-rows" -> new BalanceRows();
            case "open-with-engine" -> new OpenWithEngine(CardClasses.NONE);
            case "no-bleed" -> new NoBleed();
            case "answer-damage" -> new AnswerDamage(CardClasses.NONE);
            case "move-from-fullest-row" -> new MoveFromFullestRow(CardClasses.NONE);
            case "no-card-down" -> new NoCardDown();
            case "no-pass-holding" -> new NoPassHolding(entry.string("category"));
            case "new-category-first" -> new NewCategoryFirst();
            case "bleed-to-pass-point" -> new BleedToPassPoint(entry.integer("cards"));
            case "play-strongest" -> new PlayStrongest();
            case "no-pass-before-plays" -> new NoPassBeforePlays(entry.integer("cards"));
            case "keep-for-last-say" -> new KeepForLastSay(CardClasses.NONE);
            case "consume-largest" -> new ConsumeLargest();
            case "pass-at-margin" -> new PassAtMargin(entry.integer("margin"));
            case "no-pass-while-engines" -> new NoPassWhileEngines(CardClasses.NONE);
            case "hold-answer-to-their-last" -> new HoldAnswerToTheirLast(CardClasses.NONE);
            case "bleed-after-winning" -> new BleedAfterWinning();
            default -> throw new JsonException("no Signature rule " + word);
        };
    }

    private static Flaw flaw(JsonObject entry) {
        var masked = entry.has("mask") ? entry.array("mask").map(word -> Mask.parse(word.asText())) : List.<Mask>of();
        var belief = entry.has("belief") ? entry.array("belief").map(word -> BeliefFlaw.parse(word.asText()))
                : List.<BeliefFlaw>of();
        Optional<FlawRule> rule = entry.has("rule") ? Optional.of(switch (entry.string("rule")) {
            case "protect-lowest" -> new ProtectLowest(CardClasses.NONE);
            case "wait-for-target" -> new WaitForTarget(entry.string("keyword"), entry.integer("power"));
            case "grudge" -> new Grudge(Set.of());
            case "never-pass-behind" -> new NeverPassBehind(entry.integer("round"));
            case "biggest-play" -> new BiggestPlay();
            case "remove-lowest" -> new RemoveLowest(CardClasses.NONE);
            case "reactive-removal" -> new ReactiveRemoval(CardClasses.NONE);
            case "build-one" -> new BuildOne(CardClasses.NONE);
            case "stack-one-row" -> new StackOneRow();
            case "random-targets" -> new RandomTargets();
            case "engine-order" -> new EngineOrder(CardClasses.NONE);
            default -> throw new JsonException("no Flaw rule " + entry.string("rule"));
        }) : Optional.empty();
        var conduct = new Conduct(0, 0, number(entry, "tilt", 0)).withHunger(number(entry, "hunger", 0))
                .withGamble(number(entry, "gamble", 0));
        return new Flaw(text(entry.object("text")), Set.copyOf(masked), Set.copyOf(belief), rule, conduct,
                number(entry, "noise", 1));
    }
}
