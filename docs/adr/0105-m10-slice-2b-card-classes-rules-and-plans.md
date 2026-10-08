# ADR 0105 — M10 slice 2b: card classes, the remaining rules, and Plans

Status: Accepted (M10, 2026-10-08). The second half of slice 2 in [ADR 0103](0103-m10-plan-and-slice-1-the-search.md); 2a was the beliefs ([ADR 0104](0104-m10-slice-2a-beliefs.md)).

## Context

After ADR 0099 and slice 2a, nine Signature rules and eighteen Flaws were still words. Most of them need to know what a card does: Adam Pangratt answers engines with removal, Mererid locks the first engine, Patrick de Weyze boosts his Grace unit first, Joachim von Gratz heals or shields a damaged ally first, Happen draws first, Shakeslock keeps an answer for the final Round. Two read the search itself: Barnabas-Basil Foulty takes the line with the better worst case, and Raymond Maarloeve passes when the player's winning reply is under 20 %. Matilda Vermentino retakes the tallest unit. The Value `answers` ("removal kept in hand") meant nothing to tier 1 (ADR 0099), and the decks' Plans were data (ADR 0098).

The cards carry dump keywords (`order`, `lock`, `grace`, …) but nothing says "removal" or "boost"; the English ability text does.

## Decision

### Card classes

- `ai.card.CardClass`: `REMOVAL`, `ENGINE`, `BOOST`, `PROTECT`, `DRAW`. `CardClasses` holds them by card id (`NONE` knows no card).
- `roster.card.CardClassifier` reads them from the English ability text and the keywords, once per process (`standard()`):

| Class | When |
|---|---|
| removal | damage, destroy, lock, poison, banish, seize or "reset the power", with "enemy" or "a unit" |
| engine | a unit or artifact with an Order, Cooldown, charges or Patience, or a turn end or "whenever" in its text |
| boost | "boost" of anything but itself |
| protect | heals, or gives a Shield or Vitality to an ally, a unit or its neighbours |
| draw | draws (not "your opponent draws"), looks at the top of a deck, shuffles, or puts a hand card back |

  It is a reading of words, not of the scripts. `CardClassifierTest` pins the cards the rules lean on, and checks that each class a rule reads is in its Character's deck at least three times. Across the pool's decks: Shield Wall and Lyrian Uprising have no removal, the Nilfgaard control deck has 12 draw cards, the lockup deck 24 removal cards.

### `answers`

`Weights.answer` is the worth of a removal card kept in hand on top of a card's, and may be negative (never below `−card`). `Values.weights` maps `answers` to 4 points per point away from neutral: Raymond's and Shakeslock's 1.4 keep removal (+1.6), Adam's 0.6 spends it early (−1.6). The `Evaluator` counts the removal in the own hand by the classes.

### The Signature rules

New filters in `ai.character.rule`, each kept at every own decision of the search:

| Rule | Character | Reading |
|---|---|---|
| `AnswerEngines` | Adam Pangratt | While an enemy engine stands unlocked and he can play removal, his card is removal, and its target an engine |
| `LockFirstEngine` | Mererid | While an enemy engine stands and no enemy is Locked, her card is a lock card (dump keyword `lock`), on the engine |
| `BoostGraceFirst` | Patrick de Weyze | While a Grace unit of his has reached none of its Graces, his card is a boost, on that unit |
| `ProtectFirst` | Joachim von Gratz | While a unit of his is below its base power, his card heals or shields, on a damaged ally |
| `DrawFirst` | Happen | While she can play a draw card, her card is one |
| `KeepAnswer` | Shakeslock | Before the round that may decide the match, his last removal card stays in hand |
| `Riposte` | Matilda Vermentino | While the tallest unit is the player's, her card is a unit taller than it, if she holds one |

A rule that puts a kind of card first takes the pass away with the other cards; Orders, the leader ability and the end of the turn stay. Target rules act at a target question of the Character's own card (`Plays.targets`). The class-reading rules are read from a file with `CardClasses.NONE`, so they let everything through, and learn the classes with `SignatureRule.knowing` when the Character is seated.

The other two are **conducts** of the search (`ai.tree.Conduct`), not filters:

- `worst-case` (Barnabas, 2 points): among the root actions within half of the most visits and within 2 points of the best mean, the one whose worst line is the best. A node keeps its worst value.
- `pass-when-safe` (Raymond, 0.8): pass once at least 80 % of the iterations through the pass won the round, with the pass visited at least a quarter as often as the most visited action. A node counts the iterations whose line won the round.

`TreeSearch.pick` takes the root action; the conducts follow the risk rule of ADR 0103.

### The Flaws

| Flaw | Character | Played as |
|---|---|---|
| Protects everything; spends shields on low-value units | Joachim von Gratz | `ProtectLowest`: his heal or shield goes to the weakest ally it may pick |
| Greed: waits for a better seize target | Irina Renarde | `WaitForTarget(seize, 7)`: her seize cards wait for an enemy unit of 7 power or more |
| Grudge: targets the player card that beat him last time | Albert Vegelbud | `Grudge`: his enemy targets go to the card his Dossier's `engine-list` ranks first, when he can pick it |
| Tilt: every gold he loses raises his risk | Zyvik | `Conduct.tilt` 0.25: each decision's risk grows by 0.25 per gold of his in a graveyard or banished (`SearchAgent.risk`) |

`FlawRule` is the sealed family of Flaw filters. A file's Flaw takes `rule` (`protect-lowest`, `wait-for-target` with `keyword` and `power`, `grudge`) and `tilt`.

With the masks (ADR 0099) and the beliefs (ADR 0104), ten of the 24 Flaws are played. Thirteen follow from the Character's own rule, Values or deck and need nothing more: Adam's over-removal and Mererid's predictable protocol (their rules answer a decoy too), Patrick's tall unit, Count Tybalt's answer-heavy hand, Patricia Vegelbud's dependence on the player's deck, Filibert's slow openings, Happen's slow starts, Liam's ordering, Renuald's gamble, Bernard's hoarding (`finisher` 1.8), Aryan's and Matilda's pride, and Velerad's "changes Plan at most once" (the search keeps the deck's Plan all match). Barnabas's Modern Flaw waits for M12.

### Plans

`RoundPlan(roundWin, cards)` weighs a round won and a card of hand advantage by the round a line starts in; the `Evaluator` applies it. `roster.deck.Plan.roundPlan()`:

| Plan | Round 1 win | Card in Round 1 | Card in Round 2 |
|---|---|---|---|
| `r1-all-in` | × 1.5 | × 0.6 | × 1 |
| `r1-tempo-bleed` | × 1.25 | × 0.85 | × 1.1 |
| `r1-cheap-long-r3` | × 0.8 | × 1.25 | × 1.2 |
| `cards-first` | × 0.6 | × 1.5 | × 1.2 |
| `adaptive`, starters | even | even | even |

### Wiring

`Persona` gains `classes`, `plan` and `conduct`; `SearchAgent.Settings` too. `CharacterProfile.persona(known, classes)` binds the classes to the rules, reads the grudge from the Dossier, combines the conducts and takes the deck's Plan. The Seat's agent uses `CardClassifier.standard()`. `persona(known)` alone keeps `CardClasses.NONE`.

### Checks

- `ai`: `ClassRuleTest` (each new rule and Flaw rule on hand-made positions, the targets after Thunder, the classes learnt), `ConductTest` (a node's worst line and rounds won, the worst case, the safe pass, points back from values, conducts combined and ranged), `EvaluatorTest` (answers with and without classes, a Plan's weights), `ValuesTest` (`answers` to `answer`), `SearchAgentTest` (the tilt).
- `roster`: `CardClassifierTest`, `RosterTest` (23 filters and 2 conducts, every rule played; the conducts, Joachim's and Irina's Flaw rules, Albert's grudge from his Dossier; the Plans), `CharactersPlayTest` (now audited with the classes: every action within the Character's rules, Flaw rules included).

## Consequences

- Every Signature rule of the first release is played. What is left of the Profile for later: the Dossier keys the search does not read yet (`pass-point`, `bleed-rate`, `row-preference`, `mulligan-pattern`; `answer-kept` and `trap-triggers` record nothing), and Barnabas's Modern Flaw.
- The classifier reads words: a card may be missed or mislabelled. When a rule misfires on a card, the classifier gets a pattern or the card an exception, with a test.
- Slice 3 (pondering, difficulty) and slice 4 (calibration) follow; the calibration measures the Characters with everything they now play.
