# ADR 0099 — M9 slice 2: the 24 Characters and the Character Seat

Status: Accepted (M9, 2026-10-08). Slice 2 of the plan in [ADR 0098](0098-m9-plan-and-slice-1-the-deck-pool.md).

## Context

Game-flow section 6 names the first release's 24 Characters, twelve per faction: Tier, deck, the Values that lean, one or two Signature rules, one or two Flaws, and the Dossier keys they remember. Section 2 says how a Character plays: one shared search, with the Values as the evaluation's weights, the Signature rules filtering the legal actions, and the Flaws as a masked term, a masked belief or a filtered action. That search is M10. M9 plays every Character on tier 1, the one-turn lookahead of [ADR 0009](0009-ai-tier-1.md) ("Budget 0"), with whatever of its Profile tier 1 can express.

Authoring the Profiles' numbers and the Russian texts is mine to decide (`tavern-decide-content`).

## Decision

### `:ai`: what tier 1 can be told

- **`Weights` gets three terms** (`ai.eval`): `tempo` (the score difference on the board), `hazard` (the row effects' coming damage) and `hold` (per provision point of a card kept in the own hand, unless the round is the last or losing it loses the match). The defaults (1, 1, 0) are tier 1 as it was; the six-argument constructor keeps them.
- **`ActionFilter`** (`ai.policy`): what a player may do of the legal actions. `apply` never leaves a player with nothing (an empty result gives the legal list back), and `then`/`all` chain filters, each step keeping an action. `LookaheadAgent.Settings` gets a `filter` (`NONE` by default). The agent filters before it chooses: one action left decides alone, and without `Pass` among them it plays on. `TurnSearch` filters the searching player's own actions at **every** position, not only the root, so a line never holds a play the Character would refuse.
- **`AgentFactory`** (`ai.agent`): an agent per match. `Tier` is one, a Persona is another.
- **`ai.character`**:
  - `Values(tempo, cards, engine, answers, finisher, risk)`: the first five are relative weights in `[0, 3]` (1 neutral), `risk` is in `[-1, 1]`. `weights(base, masked)` scales `Weights`: `tempo` the board, `cards` a card in hand, `engine` armor, Shield, Vitality and charges, `finisher` above 1 holds provisions (`hold = finisher − 1`). `answers` is not used: tier 1 cannot tell removal from other cards, which M10's card ratings will. `pass(base)` moves `PassPolicy`: the lead to pass on shrinks by up to 30 % with risk, the deficit worth chasing and the one at which a round is given up grow by up to 50 % (and shrink for a careful player). Neutral Values give exactly `Weights.DEFAULT` and `PassPolicy.DEFAULT`.
  - `Mask`: the terms a Flaw sets to zero: `tempo`, `cards`, `engine`, `hazard`, `finisher`.
  - `Persona(values, masked, filters)`: `settings(base)` and `agent(engine, seed)`. `Persona.NEUTRAL` is tier 1 itself.
- **`ai.character.rule`**: the Signature rules tier 1 can keep, one record each (sealed `SignatureRule`), reading only public state and the own hand:

| Rule | Character | Tier 1 reading |
|---|---|---|
| `PassWhenAheadAfterTheirPass` | Aldert Geert | Pass alone once ahead of a passed player |
| `NoLeaderBefore(round, unlessLosing)` | Stjepan (3), Raymond Maarloeve (3, unless losing), Patricia Vegelbud (2) | No leader ability before the round; Raymond's gives way when the opponent is one round win from the match |
| `NeverPassFirst(round)` | Zyvik (1) | No pass in the round while the opponent still plays |
| `OpenWithStrongest` | Thirteen | The first card of a round is one of the highest power ("tempo" read as power) |
| `NeverDryPass` | Tobias Hoffman | No pass before a card of his in the round |
| `NoConcedeAfterGold` | Aryan La Valette | With a gold unit of his on his rows, no pass while behind |
| `NoLeaderBeforeTheirGold` | Irina Renarde | No leader ability before a gold of the player's has been on the board, in a graveyard or banished |
| `StopAtCardParity` | Velerad | Up a round, while the player still plays, pass alone once he holds no more cards than they do |
| `NoGoldIn(round)` | Bernard Tulle (1) | No gold from the hand in the round |
| `RisingProvision` | Liam de Coronata | Only the cheapest playable hand cards |
| `NotStrongestFirst` | Filibert Fourfingers | The first card of a round is not one of the highest power, unless all are |
| `HoldBestGoldUntil(round)` | Albert Vegelbud (3) | His "win condition", read as the gold of the most provisions in hand, waits for the round |
| `PassAtLead(round, lead)` | Renuald aep Matsen (1, 10) | Pass alone in the round once the lead is past the threshold; slice 3's Dossier moves it |
| `NoLossOnEvenCards(round)` | Count Tybalt (1) | In the round, holding at least as many cards as the player, no pass unless ahead |

  A gold is a gold card a player chose for the deck: the stratagem, gold as it is, does not count.

### `:roster`: the Characters as data

`roster.character` (`:roster` now has `api :ai`):

- `CharacterProfile(id, name, title, origin, tier, deck, values, signature, flaws, memory)`: at most two Signature rules, one or two Flaws, distinct Memory keys. `faction()` is the deck's. `persona()` gathers the Values, the Flaws' masks and the Signature rules tier 1 keeps; `agent(engine, seed)` is the Character Seat's agent.
- `Signature(text, Optional<SignatureRule>)`, `Flaw(text, masked)`: the words the player reads and what tier 1 plays. A rule without a record, or a Flaw without a mask, is kept as data and waits for M10.
- `Localized` (texts by language code, English the fallback), `StrengthTier` (T1–T5; not `ai.agent.Tier`, which names the kind of agent), `Origin` (W1, W2, W3, HoS, B&W), `MemoryKey` (game-flow 2.4's nine keys, which slice 3 records).
- `CharacterFile` reads one file, `Roster.standard()` the index `character/roster.json` and the 24 files once, against `DeckPool.standard()`: `all()` (each faction's from the lowest Tier up), `find`, `of(faction)`, `factions()`.

A file, for example `zyvik.json`:

```json
{
  "id": "zyvik", "origin": "W2", "tier": "T2", "deck": "nr-siege",
  "name": {"en": "Zyvik", "ru": "Зивик"},
  "title": {"en": "Kaedweni sergeant", "ru": "каэдвенский сержант"},
  "values": {"tempo": 1.4, "cards": 0.6, "risk": 0.5},
  "signature": [{"text": {"en": "Never passes first in Round 1", "ru": "…"}, "rule": "never-pass-first", "round": 1}],
  "flaws": [{"text": {"en": "Tilt: every gold he loses raises his risk", "ru": "…"}}],
  "memory": ["pass-point"]
}
```

A Value left out is neutral. The leans of game-flow's tables become numbers: ↑ 1.4, ↑↑ 1.8, ↓ 0.6, "near zero" 0.2; risk + 0.5, − −0.5. "Answers used early" (Adam Pangratt) is `answers` 0.6; "information" (Patricia Vegelbud) has no Value of its own.

### What tier 1 plays of the 24

- **Signature rules:** 16 of 25 are kept (Raymond Maarloeve has two, and his first is kept). The nine that wait for M10 need what tier 1 has not got: targets and card classes (Joachim von Gratz's heal or shield, Adam Pangratt's answer to an engine, Patrick de Weyze's Grace boost, Mererid's lock, Happen's draw effects), a held answer (Shakeslock), the search's lines (Matilda Vermentino's riposte, Barnabas-Basil Foulty's worst case) and a belief (Raymond's 20 %).
- **Flaws:** three are masks. Aldert Geert ignores card advantage (`cards`), Thirteen never sets up (`engine`), Tobias Hoffman does not see row hazards (`hazard`). The other 21 are beliefs (Stjepan, Shakeslock, Raymond), targets (Joachim, Albert's grudge), a changing risk (Zyvik's tilt, Patricia), a Plan that changes (Velerad), or follow from the rules and Values (Bernard's hoarding, Liam's order, Aryan's pride). They are kept as data for M10.
- **Budget, noise and the Habits' prior** are the search's; tier 1 has none of them. The Tier is data until M10's calibration.

### Free play seats any Character

Game-flow 7.7 lets free play pit "any AI" against the player. The Opponent row holds the two tiers and a stepper over the roster: ◀ the shown Character's name ▶. Stepping, or pressing the name, seats the Character and puts its deck on the opponent's side (`FlowController.deckOf`, through `DeckChoice.poolId`); the decks can still be changed, and the Character then plays that deck. A line under the row says who is seated: "Zyvik, Kaedweni sergeant · T2 · plays Kaedweni Siege". A list of 24 buttons did not fit the page at 1280 × 720, and Goldberry's `select` opens its list in a window of its own, which offscreen tests cannot drive.

`app.match.Opponent` (`OfTier`, `OfCharacter`) replaces the tier in `MatchConfig` and `FlowScreen.MatchStart`; the log names the opponent (`zyvik (T2)`). `--ai` still picks a tier for the runs outside free play.

### A first look at strength

A throwaway probe (not kept) played every Character 16 times against plain tier 1, from both Seats and across the other faction's eight decks, and a neutral Persona on the same deck and seeds. Characters won 164 of 384 matches (43 %), the neutral Personas 177 (46 %): the Profiles cost a little, as Flaws should. The deck decides most of it under tier 1: Kaedweni Siege and Knights of Grace win 14 or 15 of 16 with any Profile, Ban Ard Circle, Enslavers and the Nilfgaard starter 2 to 4. The largest Profile effects: Renuald aep Matsen 2 against 6 (his pass at a 10-point lead), Thirteen 8 against 13 (no engines), Zyvik 11 against 14; Tobias Hoffman 8 against 6. The Tiers do not show in the results yet; that is M10's calibration, with its Budgets and the deck ratings of game-flow 2.5.

### Checks

- `ai`: `SignatureRuleTest` (each rule on hand-made positions), `ValuesTest` (neutral is tier 1, scaling, masks, risk, ranges), `PersonaTest` (the neutral Persona plays tier 1's match to the same hash; whole matches within the rules), `ActionFilterTest`, `EvaluatorTest` (tempo, hazard, hold), `TurnSearchTest` (the filter holds at every own decision of the line), `LookaheadAgentTest` (a filter that leaves only the pass, one without it).
- `roster`: `RosterTest` (24, twelve per faction, game-flow's Tiers, every text in Russian, the starters are the Tavern's decks, 16 rules and 3 masks on tier 1, Zyvik and Raymond as written), `CharacterFileTest` (as written, defaults, a dozen broken files), `CharactersPlayTest` (every Character from both Seats on a Match Host against a random player: 48 matches end, replay to the live hash, and no action breaks a Signature rule).
- `app`: `FlowScreenTest` (seat by stepping, the note, the start's opponent, a tier taking the Seat back, Russian), `FlowControllerTest` (`deckOf` for all 24), `MatchConfigTest`, `MatchSessionTest` (a Character and its stand-in finish a match). The page was looked at offscreen at 1600 × 900 and 1280 × 720.

## Consequences

- Slice 3 records and reads the Memory keys; Renuald's threshold comes from his `max-burst`.
- Slice 4's roll draws from `Roster.standard()` by `StrengthTier` and faction, and shows `name`, `title`, the Signature rules and Flaws in the player's language.
- M10 replaces the lookahead under the same Persona: Values stay its weights, the kept rules stay filters, and the rules and Flaws waiting as text get their records.
- At 1280 × 720 free play's wrapped deck rows overrun their rows by about 10 px. That predates this slice (ADR 0098's rows) and stays on the list.
