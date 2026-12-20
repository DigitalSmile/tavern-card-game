# Tavern Card Game — characters and game flow

Draft v0.5.3 · 2026-10-18 · companion to `tavern-card-game-plan.md` v1.0 and `tavern-design-system.md` v0.7

Changes in v0.5.3 (ADR 0206): four T4s play stronger decks of their faction, which the calibration's strongest rung could not lift them on (6): Count Tybalt `ng-knights`, Patricia Vegelbud `ng-control` (her rule now names Tactical Decision), Longlocks `mo-vampires`, Josta `sk-selfwound`.

Changes in v0.5.2 (ADR 0203): six Characters play other decks of their faction, so the calibration can hold them in their Tiers (6): Raymond Maarloeve `nr-knights`, Bernard Tulle `ng-tactics`, Dodger `mo-starter`, Hjort `sk-selfwound`, Otto Bamber `st-harmony`, Chireadan `st-symbiosis` (the two swap).

Changes in v0.5.1 (ADR 0086): the header names plan v1.0 and design system v0.7. Masters and the grand master wait until four factions are released (6, 7.3). The single-player Rating is defined (glossary, 4.1, 7.4). Scenario 3 stays in the Tavern Cup with Irina Renarde, and its custom Cup uses Lineups of two (9). Free play stays as a sandbox under New game (7.1, 7.7). The starter decks are the house lists of ADR 0013 (5). Three decisions are added to section 10.

Changes in v0.5: four open questions are decided and recorded in section 10. The Pot is split by default (4.3), and the dedicated host is part of the first multiplayer milestone (7.5).

Changes in v0.4.1: the Load screen gets a Records tab (7.6), which closes the open question about where Score ladders, Dossiers and replays live.

Changes in v0.4:

- **Screen flow** from the main menu to the Match (section 7): New game, Load, Settings, Quit; New game leads to Tournament, Random game or Multiplayer.
- **The Tournament is the saved game.** New game → Tournament creates a Run, which can span several Cups. Challenge as a separate flow is gone; opponents are chosen in the game setup.
- **Provision allowance grows with wins** (4.4).
- **Starting deck and Stakes reworked** (4.3). In v0.3 the player began with Bound cards only, so the player could never stake and never win a card. The starting deck is now built by the player and is stakeable; free Conscripts are the floor.
- **Stakes are per Series inside a Cup**, next to the Pot.
- **Random game is a quick game**: a generated deck the player can edit, no Collection, no Stakes.
- **Multiplayer is one hosted lobby** for people and Characters. In a multiplayer Run the Collections live on the host, which removes the trust problem of v0.3.
- **Tier unlocks removed.** Every released Character can be picked in the game setup.

Verification: card names and leader abilities were checked against the community card database (v12.11.0). Every roster name has no card in any faction, Syndicate included. The names themselves come from memory of the games, so check spelling before they reach the UI.

Deltas to the plan:

1. **Mode split.** Classic (Predefined decks, Score only) and Modern (deck builder, cross-faction, Stakes). Classic supersedes the plan's free-play mode as the fair format; Free play stays only as a sandbox (7.7). The rule "random bronze on every win" is replaced by Stakes.
2. **Multiplayer moves into scope**, and with it the turn timer.
3. **AI tiers become one search with per-Character Profiles.** The one-turn lookahead stays as the degenerate case (Budget 0).
4. **A Run holds world state**, not only the player's cards: every Character's Collection, deck and Provision allowance change during play.
5. **The deck provision limit is no longer a constant** in Modern. It is the entrant's Provision allowance plus the leader ability bonus.
6. **The engine boundary Match Host / Seat / Intent / View (section 8) is needed from the first milestone**, also for single-player.

## 1. Glossary

| Term | Meaning |
|---|---|
| Mode | Classic or Modern. Decides where decks come from and what a Match rewards. Part of every game setup. |
| Predefined deck | Fixed deck list from the deck pool (section 5): one faction plus neutrals. |
| Record | The player's data outside any Run: Score ladders, the Rating, finished Runs, Dossiers, replays, statistics, settings. Shown on the Records tab of the Load screen. |
| Run | A saved game created by New game → Tournament: the Mode, one or more Cups in sequence, and in Modern every entrant's Collection, decks and Provision allowance. A multiplayer Run is kept on the host. |
| Cup | One tournament inside a Run: a field of entrants, a Bracket, and in Modern a Pot. |
| Entrant | A person or a Character taking part in a Cup. |
| Run hub | The screen between the Series of a Cup: Bracket, Collection, decks, next opponent, Stake. |
| Collection | Cards an entrant owns in a Run. |
| Starter pool | The cards of the starter decks of every released faction. The source of starting decks in a Modern Run. |
| Conscript | A free 4-provision bronze from the Starter pool that fills a hole in a person's deck. |
| Bound card | A card that cannot be staked: a Conscript, any card available as a Conscript, or a card of a Character's Predefined deck. |
| Unbound card | Any other Collection card. Can be staked. |
| Provision allowance | The base of an entrant's deck provision limit in Modern (limit = allowance + leader ability bonus). Grows with wins (4.4). |
| Home faction | The faction of a deck's leader ability. |
| Off-faction card | A non-neutral card from a faction other than the Home faction. |
| Stake | An Unbound card an entrant puts at risk on a Series. The winner takes the loser's Stake. |
| Stake band | Provision range a Stake must fall in: I 4–5, II 6–8, III 9–11, IV 12 and up. |
| Pot | The entry Stakes of a Cup, paid out at its end. |
| Signature card | A Character's best Unbound card at the start of a Run. |
| Match | One game of Tavern Card Game, best of three Rounds. Stored as seed + decks + Intent list (as in the plan). |
| Series | Bo1, Bo3 or Bo5 Matches between the same two Seats. |
| Lineup | The decks an entrant registers for a Series, each with a different Home faction. |
| Ban | Removal of one deck from the opposing Lineup before a Series. |
| Conquest | Series format: a deck that wins a Match is retired; an entrant wins the Series by winning once with every deck left in its Lineup. |
| Seat | One side of a Match. Filled by a Local player, a Remote player or a Character. |
| Character | Named AI opponent: Profile + Collection + decks + voice set. |
| Profile | Data that parameterises the shared search: Plan, Values, Habits, Signature rules, Flaws, Budget, Memory. |
| Plan | Preferred Round strategy of a deck (2.2). |
| Values | Weights of the evaluation function. |
| Habit | Soft preference for an action, fed to the search as a prior. |
| Signature rule | Hard rule the Character never breaks. At most two per Character. |
| Flaw | Deliberate blind spot: a masked evaluation term, masked belief or filtered action. |
| Budget | Search iterations per decision, with a wall-clock cap. |
| Dossier | What one Character has recorded about one player across Matches (its Memory). Kept in the Record. |
| Tier | Strength band T1–T5, assigned from measured Elo. |
| Score | Points awarded per Match in both Modes (4.1). |
| Rating | The player's single-player Elo, one per Mode, kept in the Record. Starts at 900 and is updated after every Match against a calibrated Character. The rating band is the Tier whose Elo band (2.5) contains it, or the band below it when it falls between two. |
| Free play | Sandbox and development mode under New game: any decks, any AI, any seed. No Score, no Rating, no Dossier (7.7). |
| Deck builder (AI) | Service that builds a Character's Modern deck from its Collection, and the player's deck in a Random game (3.3). |
| Match Host | Authoritative headless engine instance. Owns Match state, validates Intents, emits Views, holds Stakes in escrow. |
| Intent | An action a Seat asks the Match Host to apply (play, order, pass, mulligan swap, choice). |
| View | Per-Seat filtered event stream. Never contains the other Seat's hidden state. |
| Bracket | Structure of a Cup's Series: knockout or league. Run by the Tournament Controller. |

## 2. Profile model

### 2.1 How script and search mix

All Characters run the same determinized tree search on the headless engine. In the selection step, each action `a` scores:

```
score(a) = Q(a) + c · sqrt(ln N / n(a)) + λ · H(a) / (1 + n(a))
```

- `H(a)` in 0..1 is the Habit score of the action.
- `λ` is the prior strength. The Habit term fades as the action gets visits, so a high Budget overrides the script and a low Budget follows it.
- Signature rules filter the legal action list before the search starts.
- Flaws apply inside the search: a Values term set to zero, a belief the Character ignores, or an action it never considers.
- `Q` comes from the evaluation with the Character's Values plus Gaussian noise `σ` (in points).

### 2.2 Profile fields

| Field | Content | Scope |
|---|---|---|
| `budget` | Iterations per decision, noise `σ`, prior strength `λ`. Time cap 1.5 s (T1–T3), 3 s (T4–T5). The search ponders during the opponent's turn and animations. | Character |
| `values` | `tempo` (points on board now), `cards` (card advantage), `engine` (expected future points of engines on board), `answers` (removal kept in hand), `finisher` (value held for the last Round), `risk` (variance appetite, negative avoids). | Character |
| `signature` | Up to two hard rules. | Character |
| `flaw` | One or two Flaws with trigger and effect. | Character |
| `memory` | The Dossier keys this Character records and reads. | Character |
| `deck` | Reference to a Predefined deck, which carries the leader ability, Plan and Habits. | Deck pool |
| `pool` | The Character's Unbound cards at the start of a Run. | Character |
| `taste` | Weights on card categories and keywords, used by the Deck builder to keep the Character recognisable. | Character |

Habits are written against card categories and keywords ("engine", "Deathwish", "Soldier"), not card names, so they still apply after the Deck builder swaps cards.

Plans:

| Plan | Behaviour |
|---|---|
| `r1-all-in` | Win Round 1 at almost any cost, then bleed. |
| `r1-tempo-bleed` | Win Round 1 efficiently, bleed Round 2 to a set depth. |
| `r1-cheap-long-r3` | Contest Round 1 with low-value cards, pass early in Round 2, play a long Round 3. |
| `cards-first` | Give up a Round to stay ahead on cards, win 2–1. |
| `adaptive` | No preferred Plan; the search decides. |

Illustrative Profile (syntax follows whatever format the plan's data files use):

```kdl
character "zyvik" tier=2 {
  budget iterations=800 noise=1.5 prior=0.7
  values tempo=1.3 cards=0.7 engine=1.1 answers=0.8 finisher=0.8 risk=0.4
  signature "never-pass-first" round=1
  flaw "tilt" trigger="own-gold-destroyed" risk-delta=0.3
  memory "pass-point"
  deck "nr-siege"
  taste { keyword "cooldown" 1.0; category "Machine" 0.8; category "Soldier" 0.4 }
  pool { card "<id>"; card "<id>" }
}
```

### 2.3 Tier defaults

Starting values, to be calibrated (2.5).

| Tier | Iterations | `λ` | `σ` | Belief about the player's deck | Unbound pool | Deck builder |
|---|---|---|---|---|---|---|
| T1 Tavern | 150 | 0.90 | 3.0 | Home faction only | 4 | Off; plays the Predefined deck |
| T2 Local champion | 800 | 0.70 | 1.5 | Archetype inferred from cards seen | 8 | Greedy |
| T3 High stakes | 4 000 | 0.45 | 0.5 | Archetype plus exact card counting | 12 | Greedy + search, 20 candidates |
| T4 Master | 15 000 | 0.25 | 0 | Exact list once the Dossier has it | 16 | Greedy + search, 60 candidates, tech slots |
| T5 Collector | time cap only | 0 | 0 | Exact list (mirror) | every card | None; mirrors the player |

A global difficulty setting scales iterations only (Story ×0.25, Normal ×1, Hard ×4). Profiles stay unchanged.

In Modern the belief cannot assume one faction. Unknown slots are sampled from the Home faction and neutral pools, weighted by the card ratings of 3.3; Off-faction cards enter the belief when seen or when the Dossier holds the list.

### 2.4 Adaptation and fairness

- **In a Match:** the search reacts to the board; the belief over the player's hand is updated from every card seen.
- **Across Matches:** each Character records its Dossier keys after a Match and reads them before the next. Keys: `decklist`, `pass-point` (hand size when the player passes, per Round), `bleed-rate`, `max-burst` (largest single-turn swing), `row-preference`, `engine-list` (player cards that scored most), `answer-kept` (whether the player held removal for a finisher), `mulligan-pattern`, `trap-triggers`.
- **Across a Run (Modern):** the Character's Collection and Provision allowance change through Stakes and wins, and the Deck builder rebuilds its deck.
- **Across Runs:** Dossiers belong to the player's Record, so a Character still knows the player in the next Run.
- **Hidden state:** no Character reads the player's hand or deck order.
- **Transparency:** each Character has a Dossier screen with a reset button, and its current deck list is viewable after a Match.
- **Multiplayer:** Dossiers are off.

### 2.5 Calibration

Headless round-robin over all Characters: 200 Matches per pair, alternating coin, fixed seed set, Classic decks. Elo from the results assigns the Tier; Budget and noise are tuned until each Character sits in its band (T1 800–1000, T2 1100–1300, T3 1400–1600, T4 1700–1900, T5 2000+). The same logs yield the card ratings used by the Deck builder. A second round-robin with one neutral Profile on every Predefined deck gives each deck a strength rating, shown in the Classic deck picker.

In Modern a Character's strength moves with its Collection. The Tier stays fixed to the Profile; the drift is bounded by the size of the Unbound pool.

## 3. Modes

| | Classic | Modern |
|---|---|---|
| Player deck | A Predefined deck of the chosen faction | Built in the deck builder |
| Factions in a deck | One faction plus neutrals | Any mix (3.2) |
| Character deck | Its Predefined deck | Built by the Deck builder from its Collection (3.3) |
| Deck provision limit | Fixed by the Predefined deck | Provision allowance + leader ability bonus (4.4) |
| Tournament pays | Score | Score, Stakes, Pot, allowance growth |
| Random game pays | Score | Score |

The Mode is the first choice in the game setup of every flow (section 7). Score ladders are kept per Mode.

### 3.1 Classic

The player picks a faction, then one of its Predefined decks. Characters play the deck listed in section 6. Nothing is won or lost except Score, so Classic is the fair format for comparing it.

### 3.2 Modern deck building

- One deck may mix cards of every faction. The leader ability sets the Home faction.
- Deck size rules are those of the plan. The provision limit is the entrant's Provision allowance plus the leader ability bonus.
- The card source depends on the flow: the Collection in a Run (first built from the Starter pool), the full card pool in a Random game and in open multiplayer.
- `off-faction` is a rule setting with three values. The default is `free`.

| Value | Rule |
|---|---|
| `free` (default) | Any card from any faction, no cost. |
| `limited` | At most 6 Off-faction cards; each costs +1 provision. |
| `none` | One faction plus neutrals, as in the original. |

- Card text that refers to "your faction" reads the Home faction. Devotion fails with any neutral or Off-faction card.
- `limited` and `none` stay available in the game setup, for Cups where the factions should keep their identity.

### 3.3 Character deck building

A Character in a Modern Run owns a Collection: its Predefined deck as Bound cards, plus an Unbound pool (2.3) that grows and shrinks through Stakes. The Deck builder turns that Collection into the deck it plays, under the Character's Provision allowance. The leader ability never changes, so the Character keeps its Home faction, Plan and Habits.

Inputs: Collection, allowance, `taste`, the `off-faction` value, and the card ratings. A card rating is the average evaluation swing a card produced per provision in the calibration logs, stored per archetype.

1. **Greedy pass (T2 and up).** Fill the deck from the Collection by `rating + μ · taste` per provision, subject to deck size, provision limit and copy limits. `μ` falls with Tier, so a T2 deck stays close to its archetype and a T4 deck mixes more freely.
2. **Search pass (T3 and up).** Propose one-card and two-card swaps. Test each candidate over 30–50 headless Matches against a gauntlet: the current decks of Characters in the same and adjacent Tiers. The Character plays with its own Profile at reduced Budget. A swap is kept only if the win rate rises by a set margin.
3. **Tech slots (T4).** Up to three cards are chosen against the `decklist` in the player's Dossier.

Rules:

- **Triggers.** A change in the Collection or the allowance, and the Lineup lock of a Cup.
- **Execution.** Background threads at low priority; a new deck takes effect only between Series.
- **Determinism.** Seeded from Run seed, Character id and Collection version, so a rebuild is reproducible and cacheable.
- **T1** never rebuilds. **T5** has no deck of its own.
- **Random decks.** The same builder generates the player's deck in a Modern Random game: a random leader ability, the full card pool, the standard allowance, the greedy pass with the archetype's default `taste`.

## 4. Score and rewards

### 4.1 Score per Match

```
score = round(100 × T × R × D × F) + M
```

| Factor | Values |
|---|---|
| `T` opponent Tier | T1 1.0 · T2 1.5 · T3 2.25 · T4 3.5 · T5 5.0 |
| `R` result | win 2–0 1.25 · win 2–1 1.0 · draw 0.4 · loss 1–2 0.2 · loss 0–2 0 |
| `D` difficulty | Story 0.5 · Normal 1.0 · Hard 1.5 |
| `F` declined Stake | 0.5 for a Series of a Modern Run in which an entrant declined the Stake, otherwise 1.0 |
| `M` margin | Sum of point leads in Rounds won, capped at 50; 0 on a loss |

- **Against a Remote player** `T` is replaced by `E = 2 × (1 − p)`, clamped to 0.2–1.8, where `p` is the expected win probability from both players' multiplayer ratings. `D` is 1.
- **Cup bonus:** 500 × `T̄` for the winner, 200 × `T̄` for the finalist or runner-up, 100 × `T̄` for a semi-finalist, where `T̄` is the mean `T` of the field.
- **Ladders** in the Record: Classic total, Classic per faction, Modern total, the Rating of each Mode, and a separate multiplayer rating. A finished Run adds its Score to the ladder of its Mode.
- **Rating:** after every Match against a calibrated Character the Rating of the Match's Mode moves by the Elo rule against the Character's calibrated Elo (2.5). Matches against Remote players and Free play leave it alone.

### 4.2 Classic rewards

Score only.

### 4.3 Modern Run: Collections, Stakes and Pot

The same rules apply to a Local player, a Remote player and a Character, except for the floor in point 4.

**Collections**

1. A person starts a Run by building a starting deck from the Starter pool under the starting Provision allowance (4.4). The cards of that deck are the person's Collection.
2. A Character starts with its Predefined deck (Bound) and its Unbound pool, which includes its Signature card.
3. Cards are never created or destroyed in a Run, with one exception: a person whose Collection cannot fill a legal deck takes Conscripts. Conscripts, and any card available as one, cannot be staked, so staking always costs something.
4. Floors: a Character never drops below its Predefined deck, a person never below a deck of Conscripts.

**Stake per Series**

1. Before a Series a Stake band is set: the highest band both entrants can cover. In single-player the person may pick any lower band both can cover.
2. Each entrant stakes one Unbound card of that band from its Lineup. Two cards of the band below may stand in for one (trade up).
3. A person chooses the card freely. A Character stakes, in this order: a card it earlier won from this opponent, then its highest-rated card of the band. Its Signature card is therefore the first thing to win in that band.
4. Both Stakes are shown before the first coin toss and held in escrow by the Match Host.
5. The winner of the Series keeps its own Stake and takes the other. A drawn Series returns both.
6. An entrant that lost a card repairs its decks before its next Series: a person in the Run hub, a Character through the Deck builder.
7. An entrant may decline; the Series is then played without Stakes at half Score. If the two share no band, it is played without Stakes at full Score.

**Pot per Cup**

1. Every entrant pays one Unbound card of the Cup's Pot band into the Pot at registration (or two of the band below). An entrant that cannot pay still plays, but cannot win the Pot.
2. Payout at the end of the Cup is a split by card count: 60% to the winner, 30% to the runner-up, the rest to third place. The winner's and third place's counts are rounded and the runner-up takes the remainder; third place gets at least one card from a Pot of four or more. A Pot of 6 pays 4 / 1 / 1, a Pot of 8 pays 5 / 2 / 1, a Pot of 16 pays 10 / 4 / 2. The winner picks first, then the runner-up. Third place in a knockout is the losing semi-finalist with the higher Cup Score. The `payout` setting can switch to winner takes all.
3. Whatever an entrant paid in stays in the Pot when it is eliminated.

**Guards**

- Coverage rule (checked by a build job): every scripted, ownable card is in the Starter pool or in the starting pool of at least one Character. The T5 Character holds every card as a backstop (6.6).
- A deck that contains a lost card is flagged and cannot be queued until repaired.
- No crafting and no currency, as in the plan.

### 4.4 Provision allowance

In a Modern Run the deck provision limit is the entrant's Provision allowance plus the leader ability bonus. `S` is the standard base limit of the plan.

| Entrant | Starting allowance |
|---|---|
| Person | `S` − 20 |
| T1 Character | `S` − 20 |
| T2 Character | `S` − 12 |
| T3 Character | `S` − 5 |
| T4 Character | `S` |
| T5 Character | The player's |

- **Growth:** +2 for every Series won, +4 more for winning a Cup, up to a ceiling of `S` + 10.
- **Scope:** every entrant, Characters included. The allowance lasts for the Run and never falls.
- **Outside a Run** (Random game, open multiplayer) everyone plays at `S`.
- **Effect on building:** a higher allowance is what lets a won gold fit into the deck, so allowance and Stakes feed each other.

These numbers are accepted as the starting point. A win pays a card and allowance together, which favours whoever is already ahead; the ceiling and the Tier starts are the brakes. Verify by simulating whole Cups headless, not single Matches.

## 5. Deck pool

Forty Predefined decks: one starter and seven archetype decks per faction, one archetype deck for each leader ability in the final card set. The starter decks are house lists of base set cards (ADR 0013); the Northern Realms and Nilfgaard ones are frozen, the others are built by the same rules when their factions land. Characters and Classic players draw from the same pool. First release (Northern Realms and Nilfgaard) needs 16.

Corrections to v0.2: Vicious Slash, Lockdown, Death's Shadow and Sacrificial Vanguard are not in the final set. Royal Inspiration, Toussaintois Hospitality, Carapace, Ursine Ritual and Battle Trance take their places.

| Deck | Leader ability | Plan | Habits |
|---|---|---|---|
| `nr-starter` | per the starter list (ADR 0013) | — | Highest points per provision first |
| `nr-siege` | Stockpile | `r1-all-in` | Cooldown engines on one row; Stockpile on that row |
| `nr-commandos` | Mobilization | `r1-tempo-bleed` | Bronze Soldier engines first; Mobilization on the best one |
| `nr-orders` | Inspired Zeal | `r1-tempo-bleed` | Order units get Zeal the turn they land; removal on engines |
| `nr-shields` | Shieldwall | `r1-cheap-long-r3` | Shield an engine before it acts; heal before boost |
| `nr-control` | Pincer Maneuver | `adaptive` | Tutor the answer needed; mages and spells as answers |
| `nr-knights` | Royal Inspiration | `r1-cheap-long-r3` | Grace units first; Royal Inspiration on a Grace trigger |
| `nr-uprising` | Uprising | `r1-all-in` | Go wide on one row; spread boosts before the Scytheman |
| `ng-starter` | per the starter list (ADR 0013) | — | Highest points per provision first |
| `ng-tactics` | Enslave | `cards-first` | Spies once the opponent has committed; seize the best engine in reach |
| `ng-soldiers` | Imperial Formation | `r1-tempo-bleed` | Soldiers first; formation boost on adjacent engines |
| `ng-status` | Imposter | `r1-cheap-long-r3` | Statuses on one enemy row; Imposter on the best locked target |
| `ng-lockup` | Imprisonment | `cards-first` | Lock engines; punish locked units |
| `ng-assimilate` | Double Cross | `adaptive` | Create and steal effects first; Double Cross after scouting the hand |
| `ng-control` | Tactical Decision | `cards-first` | Sculpt the hand before the key Round; golds last |
| `ng-knights` | Toussaintois Hospitality | `r1-tempo-bleed` | Boost an enemy to trigger own payoffs; knights as bodies |
| `mo-starter` | per the starter list (ADR 0013) | — | Highest points per provision first |
| `mo-thrive` | Force of Nature | `r1-all-in` | Thrive units first, then bodies in rising power |
| `mo-swarm` | Arachas Swarm | `r1-all-in` | Organic cards for extra drones; wide payoffs last |
| `mo-vampires` | Blood Scent | `r1-cheap-long-r3` | Bleeding on the tallest enemy; prefers long Rounds |
| `mo-wildhunt` | White Frost | `r1-tempo-bleed` | Tall unit first for Dominance; frost opposite Wild Hunt units |
| `mo-relicts` | Fruits of Ysgith | `r1-cheap-long-r3` | A Fruit every turn it is available; engines behind it |
| `mo-deathwish` | Overwhelming Hunger | `r1-tempo-bleed` | Deathwish units first; the leader ability on the best Deathwish unit or the tallest fodder |
| `mo-carapace` | Carapace | `r1-cheap-long-r3` | Veil on the key engine before it acts |
| `sk-starter` | per the starter list (ADR 0013) | — | Highest points per provision first |
| `sk-warriors` | Reckless Flurry | `r1-all-in` | Damage first to enable bloodthirst |
| `sk-selfwound` | Ursine Ritual | `r1-cheap-long-r3` | Wound own units for payoffs; count toward the Bear Abomination |
| `sk-pirates` | Onslaught | `r1-tempo-bleed` | Damage every turn; finish wounded units |
| `sk-alchemy` | Battle Trance | `cards-first` | Alchemy cards as answers and heals; Mardroeme on a berserk unit |
| `sk-rain` | Rage of the Sea | `cards-first` | Rain on the row being built |
| `sk-fury` | Patricidal Fury | `cards-first` | Charges early; Arnjolf as finisher with last say |
| `sk-graveyard` | Blaze of Glory | `cards-first` | Set the graveyard early; resurrect the best target late |
| `st-starter` | per the starter list (ADR 0013) | — | Highest points per provision first |
| `st-dwarves` | Mahakam Forge | `r1-cheap-long-r3` | Armor before boosts |
| `st-elves` | Deadeye Ambush | `r1-all-in` | Go wide with elves; mass payoffs last |
| `st-symbiosis` | Nature's Gift | `r1-cheap-long-r3` | Nature spells only with a symbiosis engine down |
| `st-handbuff` | Invigorate | `cards-first` | Hand buffs in Round 1, payoffs last |
| `st-traps` | Precision Strike | `adaptive` | A trap before every pass; weak traps as decoys |
| `st-movement` | Guerilla Tactics | `adaptive` | Move to break row setups; movement payoffs after |
| `st-harmony` | Call of Harmony | `r1-cheap-long-r3` | A new category with each play |

## 6. Roster and strategies

Fifty-seven Characters, none of whom is a card: 56 across the five factions and one grand master. They are the innkeepers, merchants, craftsmen, soldiers and gamblers of the three games and their expansions. The faction is the deck a Character plays, chosen to suit the person; it is not always their homeland.

Tier counts: T1 10, T2 18, T3 18, T4 10, T5 1. First release has 24 (Northern Realms and Nilfgaard).

Availability: every released Character can be picked as an opponent in the game setup. The grand master is the exception: he can be invited only after the player has won a Masters preset, which the Record remembers. Masters and the grand master wait until four factions are released: Masters needs 15 Characters at T3–T4, where Northern Realms and Nilfgaard have 13, and four Home factions for its Lineups. The first release offers the Tavern Cup, High Stakes and custom Cups.

Columns: `Leans` lists the Values that differ from neutral (↑ high, ↓ low). `Remembers` lists Dossier keys; a dash means the Character does not adapt between Matches. Origin codes: W1, W2, W3 for the games, HoS for Hearts of Stone, B&W for Blood and Wine.

### 6.1 Northern Realms (12)

| Character | Origin | Tier | Deck | Leans | Signature rule | Flaw | Remembers |
|---|---|---|---|---|---|---|---|
| Aldert Geert, scholar | W3 | T1 | `nr-starter` | tempo ↑, rest near zero | Passes as soon as he leads after the player has passed | No Round planning; ignores card advantage | — |
| Stjepan, innkeeper | W3 | T1 | `nr-starter` | finisher ↑ | Never uses the leader ability before Round 3 | Does not count cards: belief ignores cards already seen | — |
| Zyvik, Kaedweni sergeant | W2 | T2 | `nr-siege` | tempo ↑, cards ↓, risk + | Never passes first in Round 1 | Tilt: every gold he loses raises risk | `pass-point` |
| Thirteen, Blue Stripes | W2 | T2 | `nr-commandos` | tempo ↑, risk + | Opens every Round with his highest-tempo card | Engine term masked; never sets up | `bleed-rate` |
| Joachim von Gratz, surgeon | W3 | T2 | `nr-shields` | engine ↑, risk − | Heals or shields a damaged ally before any other play | Protects everything; spends shields on low-value units | `max-burst` |
| Tobias Hoffman, village elder | W1 | T2 | `nr-uprising` | tempo ↑ | Never dry-passes; contests every Round 1 | Row hazard masked; his wide rows invite area damage | — |
| Adam Pangratt, mercenary captain | W2 | T3 | `nr-orders` | tempo ↑, answers used early | Answers an engine on his next turn if he holds removal | Over-removal; a decoy engine draws it | `engine-list` |
| Shakeslock, professor | HoS | T3 | `nr-control` | answers ↑, cards ↑ | Keeps one answer for the final Round | Paranoia: belief overweights cards the player does not hold, so he plays around nothing | `answer-kept` |
| Aryan La Valette, baron's heir | W2 | T3 | `nr-siege` | engine ↑, risk + | Never concedes a Round he has put a gold into | Pride; overcommits to a lost Round | `max-burst` |
| Patrick de Weyze, knight | W1 | T3 | `nr-knights` | engine ↑ | With a Grace unit on the board, his boost comes before any other play | One tall boosted unit feeds tall-unit removal | `answer-kept` |
| Raymond Maarloeve, detective | W1 | T4 | `nr-knights` | cards ↑, answers ↑ | Holds the leader ability until Round 3 unless the Match would be lost; passes when his belief puts the player's winning reply under 20% | Belief assumes a consistent list; an off-archetype tech card beats it once | `decklist`, `pass-point`, `mulligan-pattern`, `bleed-rate` |
| Velerad, burgomeister | W1 | T4 | `nr-orders` | tempo ↑, cards ↑ | Never bleeds past card parity | Bureaucrat: changes Plan at most once per Match | `engine-list`, `decklist` |

### 6.2 Nilfgaard (12)

| Character | Origin | Tier | Deck | Leans | Signature rule | Flaw | Remembers |
|---|---|---|---|---|---|---|---|
| Bernard Tulle, card player | W3 | T1 | `ng-tactics` | finisher ↑↑ | Never plays a gold in Round 1 | Hoards; ends short Matches with value in hand | — |
| Liam de Coronata, vintner | B&W | T1 | `ng-starter` | tempo ↑ | Plays cards in rising provision order | Ordering ignores the board | — |
| Irina Renarde, theatre director | W3 | T2 | `ng-tactics` | cards ↑, answers ↑ | No leader ability before she has seen one of the player's golds | Greed: waits for a better seize target, may never fire | `engine-list` |
| Matilda Vermentino, vintner | B&W | T2 | `ng-knights` | tempo ↑, risk + | Riposte: when the player takes the tallest unit, her next play retakes it if any card can | Pride; can be baited into overcommitting a Round | `max-burst` |
| Happen, bathhouse steward | W3 | T2 | `ng-control` | cards ↑, risk − | Plays every draw and hand-fixing effect before scoring | Slow starts lose Round 1 on tempo | `mulligan-pattern` |
| Filibert Fourfingers, bandit chief | B&W | T3 | `ng-tactics` | tempo ↑, risk + | His first play of a Round is never his strongest available | Slow openings; an early pass by the player punishes them | `pass-point` |
| Albert Vegelbud, masked alchemist | W3 | T3 | `ng-status` | answers ↑, engine ↑ | Never shows his win condition before Round 3 | Grudge: targets the player card that beat him last time, even when a better target exists | `engine-list` |
| Renuald aep Matsen, officer | W2 | T3 | `ng-soldiers` | tempo ↑, risk + | Passes Round 1 the moment his lead passes his threshold (starts at 10) | The gamble loses to burst | `max-burst` (sets the threshold) |
| Mererid, chamberlain | W3 | T3 | `ng-lockup` | answers ↑, risk − | Locks the first engine the player plays each Round | Protocol is predictable; a decoy played first takes the lock | `engine-list` |
| Barnabas-Basil Foulty, majordomo | B&W | T3 | `ng-control` | cards ↑, risk − | Between two lines within two points, takes the one with the better worst case | By the book: in Modern his belief ignores Off-faction cards | `pass-point` |
| Patricia Vegelbud, matriarch | W3 | T4 | `ng-control` | cards ↑, information | Never uses Tactical Decision before Round 2 | Plays for card advantage; a fast Round 1 can run away before her hand pays off | `decklist` |
| Count Tybalt, tournament finalist | W3 | T4 | `ng-knights` | answers ↑, tempo ↑ | Never loses Round 1 on even cards | Answer-heavy hand has low raw points; wide low-value boards leave nothing to lock | `engine-list`, `decklist` |

### 6.3 Monsters (11)

| Character | Origin | Tier | Deck | Leans | Signature rule | Flaw | Remembers |
|---|---|---|---|---|---|---|---|
| Haddy of Midcopse | W3 | T1 | `mo-starter` | tempo ↑ | Always fights for Round 1 | Row hazard masked; stacks one row | — |
| Dodger, rock troll | W3 | T1 | `mo-starter` | tempo ↑↑ | Always plays his highest-power card | Targets at random among legal targets | — |
| Niellen, hunter and werewolf | W3 | T2 | `mo-thrive` | tempo ↑, risk + | Ends his turn holding the tallest unit if any play allows | Feeds tall-unit removal | `answer-kept` |
| Vaska, cult elder | W1 | T2 | `mo-swarm` | engine ↑ | Never passes before playing three cards in a Round | Row hazard halved; wide rows | — |
| Wham-a-Wham, rock troll | W3 | T2 | `mo-wildhunt` | tempo ↑ | Frost goes on the player's fullest row | `σ` doubled | — |
| Eustace, corpse collector | W3 | T2 | `mo-deathwish` | engine ↑, tempo ↓ | Keeps one trigger for last say | Telegraphs: setup sits a turn open to locks | `answer-kept` |
| Vetala, ghoul elder | W1 | T3 | `mo-deathwish` | tempo ↑, risk + | Consumes the largest legal target every time | Hunger: risk rises after two turns without a consume | `answer-kept` |
| Salma, succubus | W3 | T3 | `mo-vampires` | engine ↑, risk −− | Never further ahead than her safety margin | Thin margins lose to a burst finisher | `max-burst` (margin = burst + 2) |
| Corinne Tilly, oneiromancer | W3 | T3 | `mo-carapace` | engine ↑↑ | Never passes first while her engines still tick | Overstays; pays cards to keep engines running | `pass-point` |
| Abigail, witch | W1 | T4 | `mo-relicts` | engine ↑, answers ↑ | Holds one answer until the player's last card is played | Ritual order: her engines come down in a fixed sequence | `engine-list`, `row-preference` |
| Longlocks, tower wraith | B&W | T4 | `mo-vampires` | tempo ↑ | After winning Round 1 always bleeds Round 2 | Overbleeds; can enter Round 3 down on cards | `pass-point`, `answer-kept` |

### 6.4 Skellige (10)

| Character | Origin | Tier | Deck | Leans | Signature rule | Flaw | Remembers |
|---|---|---|---|---|---|---|---|
| Jonas, innkeeper | W3 | T1 | `sk-starter` | tempo ↑ | — | Chases lost Rounds | — |
| Simun Brambling, "the Craven" | W3 | T1 | `sk-starter` | risk −− | Passes whenever he leads | One card overturns his pass | — |
| Folan, raider | W3 | T2 | `sk-warriors` | tempo ↑, cards ↓, risk ++ | Never passes while behind and holding a card | Bleeds himself out before Round 3 | — (does not learn, by design) |
| Valgard, fist fighter | W3 | T2 | `sk-selfwound` | engine ↑ | Always wounds his own unit before a payoff | Showman: prefers the biggest single play to the best one | — |
| Uve Jabberjaw, sailor | W3 | T2 | `sk-rain` | answers ↑ | Rain goes on the row the player played to last | Repeats himself; thin rows starve his row effects | `row-preference` |
| Sjusta, tailor | W3 | T3 | `sk-pirates` | tempo ↑ | Finishes a wounded unit whenever her damage reaches it | Kill-greedy; ignores engines when a kill is on offer | `engine-list` |
| Grim, fist fighter | W3 | T3 | `sk-fury` | cards ↑, finisher ↑ | Plays his finisher only with last say or as his last card | Denied last say, the finisher loses most of its value | `pass-point`, `bleed-rate` |
| Jorulf the Wolverine | W3 | T3 | `sk-warriors` | tempo ↑, risk +, finisher ↓ | Never concedes Round 1 | Glory: spends his best cards early | `answer-kept` |
| Josta, priestess of Freya | W3 | T4 | `sk-selfwound` | cards ↑, engine ↑, risk − | Never discards or sacrifices a gold | Caution; avoids the all-in line even when behind | `mulligan-pattern`, `pass-point`, `row-preference` |
| Hjort, seer | W3 | T4 | `sk-selfwound` | answers ↑ | His biggest finisher is always his last card | Predictable finisher; a kept answer beats it | `answer-kept` (then leads with a decoy) |

### 6.5 Scoia'tael (11)

| Character | Origin | Tier | Deck | Leans | Signature rule | Flaw | Remembers |
|---|---|---|---|---|---|---|---|
| Elihal, tailor | W3 | T1 | `st-starter` | — | Plays to the row with fewer units, for balance | Row choice ignores synergy and hazards | — |
| Willis, blacksmith | W3 | T1 | `st-starter` | engine ↑↑ | Opens every Round with an engine | Slow; builds in Rounds too short to pay back | — |
| Fergus Graem, armorer | W3 | T2 | `st-dwarves` | engine ↑, finisher ↑ | Keeps his best finisher for the final Round; never bleeds Round 2 | Predictable; gives a free long Round 3 | `answer-kept` |
| Finneas, card player | W3 | T2 | `st-elves` | tempo ↑, risk + | Answers damage with damage on his next play | Temper; wastes damage on irrelevant units | — |
| Otto Bamber, herbalist | W3 | T2 | `st-harmony` | engine ↑, risk − | Protects the most threatened ally first | Never uses removal proactively | `max-burst` |
| Patrick Hazelnutt, gambler | W3 | T2 | `st-movement` | tempo ↑ | Moves a unit out of the player's fullest row whenever he can | Gambler: risk rises after each Round he loses | `row-preference` |
| Vimme Vivaldi, banker | W3 | T3 | `st-handbuff` | cards ↑, finisher ↑, tempo ↓ | Never goes down a card voluntarily | Undervalues tempo; a hard Round 2 push catches him | `pass-point` |
| Cedric, trapper | W2 | T3 | `st-traps` | answers ↑, hidden information | Never passes a Round with a playable trap in hand | Trusts his first read: belief about the player's hand freezes after Round 1 | `trap-triggers` |
| Seherim, hunter | W2 | T3 | `st-elves` | tempo ↑ | Plays a unit over a special card when both are within two points | Idealist; fights Rounds 1 and 2 fully, whatever the card count | `row-preference` |
| Chireadan, healer | W1 | T4 | `st-symbiosis` | engine ↑, cards ↑ | Plays a card of a category not yet on his board whenever one is available | Many small engines; open to area damage | `engine-list`, `row-preference` |
| Cecil Burdon, alderman | W2 | T4 | `st-dwarves` | engine ↑, cards ↑ | After winning Round 1, bleeds exactly to the player's recorded pass point, then stops | Stubborn: keeps building one armored unit | `pass-point`, `bleed-rate`, `answer-kept` |

### 6.6 Grand master

| Character | Origin | Tier | Deck | Leans | Signature rule | Flaw | Remembers |
|---|---|---|---|---|---|---|---|
| Count Monnier, the collector | B&W | T5 | A copy of the player's deck and leader ability | none (`λ` = 0), pure search at the time cap | The mirror itself | None | Every key from every Match the player has played against anyone |

He owns every card, which is why he can field any deck. In a Modern Run his Stake is whichever card of the band the player names, so beating him is the last resort for any card. His Provision allowance equals the player's. He still does not see the player's hand or deck order.

Reserve names, also checked against the card list: Olivier, Elsa, Bram, Marcus T.K. Hodgson, Countess Mignole, Declan Leuvaarden, Lafargue, Mislav, Tomira, Astrid, Einar, Skalen Burdon, Einar Gausel, Thorak, Thecla.

## 7. Game flow

### 7.1 Screen map

```
Main menu
├─ New game
│  ├─ Tournament ──→ Game setup → Deck → Run hub ⇄ Series → Cup result → next Cup, or end of Run
│  ├─ Random game ─→ Game setup → Deck (generated, editable) → Match → Result → again, or menu
│  ├─ Multiplayer ─→ Host: Game setup → Lobby → Deck → Series, or Run hub
│  │                 Join: code or address → Lobby → Deck → Series, or Run hub
│  └─ Free play ───→ Setup (two decks, AI, seed) → Match → Result → again, or menu
├─ Load ──────────→ Saves tab: Runs · hosted multiplayer Cups · an unfinished Random game
│                    Records tab: Score ladders and Ratings · finished Runs · Dossiers · replays
├─ Settings ──────→ Audio · Video · Gameplay
└─ Quit

Series: Stake? → Ban? → { Match → Result }* until the Series is decided
Match:  Coin toss → Mulligan → Round { Turn* } → Round end → Draw + Mulligan → … → Match end (two Rounds won)
Pause (in a Match): Resume · Let AI finish (local single-player) · Settings · Save and exit (single-player) · Concede
```

**Let AI finish** hands your seat to an AI for the rest of the current session, including any pending
mulligan or card choice. The match result counts as usual. If you save and reload the match, you
resume with manual control.

Rule constants (hand size, mulligans, draws) are those of the plan.

| Flow | Saved as | Seats | Player's cards | Classic pays | Modern pays | Dossier |
|---|---|---|---|---|---|---|
| Tournament | Run | Local vs Characters | Predefined decks, or Collection | Score, Cup bonus | Score, Cup bonus, Stakes, Pot, allowance | On |
| Random game | Unfinished Match only | Local vs Character | Predefined deck, or full card pool | Score | Score | On |
| Multiplayer, open | Cup state on the host (Cups only) | People and Characters | Predefined decks, or full card pool | Score | Score | Off |
| Multiplayer, run | Run on the host | People and Characters | Collection | — | Score, Cup bonus, Stakes, Pot, allowance | Off |
| Free play | Not saved | Local vs Character | Any deck: Predefined, or built from the full card pool | — | — | Off |

### 7.2 Settings

| Group | Settings |
|---|---|
| Audio | Master, music, effects and voice volume; mute when the window loses focus |
| Video | Display mode, resolution, v-sync or frame cap, render scale, anti-aliasing, board and card detail |
| Gameplay | Language (English, Russian); difficulty (Story, Normal, Hard); animation speed; AI think-time cap; confirm before pass; automatic end of turn; tooltip detail; show the opponent's deck after a Match; Dossier reset |

- Settings are stored in the Record and are also reachable from the pause menu.
- A difficulty change inside a Run applies from the next Series. Difficulty has no effect in multiplayer.
- Exact controls and layout belong to the design system.

### 7.3 Tournament

**Game setup**

1. **Mode.** Classic or Modern.
2. **Cup.** A preset, or custom:

| Preset | Field | Bracket | Series | Lineup | Pot band (Modern) |
|---|---|---|---|---|---|
| Tavern Cup | 8, T1–T2 | Knockout | Bo1 | 1 deck | I |
| High Stakes | 8, T2–T3 | Knockout | Bo3 Conquest | 2 decks, no Ban | II |
| Masters | 16, T3–T4 | Knockout | Bo5 Conquest | 4 decks, 1 Ban | III |

Masters is offered once four factions are released (6).

Custom: field of 4, 8 or 16 for a knockout, 4, 6 or 8 for a league (ADR 0188); opponents hand-picked, filled by Tier range and faction, or random; Bracket knockout or league; Series Bo1, Bo3 or Bo5 Conquest with Lineup size and Bans to match.
3. **Modern rules.** `off-faction`, Stakes on or off, Pot band, `payout`, and the allowance numbers of 4.4.
4. **Seed.** Shown and editable, so a Cup can be replayed exactly.

**Deck**

- Classic: a faction and a Predefined deck for every Lineup slot.
- Modern, first Cup of a Run: the player builds the starting deck from the Starter pool under the starting Provision allowance. With a Lineup of several decks, each deck is checked against the Collection on its own, so decks may share cards.
- Modern, later Cups: decks come from the Collection under the current allowance.
- Modern: the player pays into the Pot and confirms.

**Run hub**

Shown between Series. It holds the Bracket or league table, the next opponent with Tier, Dossier and last known deck, the Collection and the deck builder (flagged decks must be repaired here), the Stake choice, and Save and exit.

**Play**

- **Series loop.** Stake, Ban if the Series has one, Matches, then the result: Score, Stake transfer, allowance change. Back to the Run hub.
- **Knockout.** Seeded by calibrated Elo, the player lowest. Losing a Series ends the Cup for that entrant.
- **League.** Every pair plays one Series. The table is ordered by Series won, then Match difference, then Score. Nobody is eliminated, so a lost Series costs a Stake and the Cup goes on.
- **Other Series are really played.** The Tournament Controller plays them headless, as on a Match Host, in background threads during the player's own Series, from the Cup seed. Characters stake against each other, gain allowance and rebuild decks by the same rules. Every Match is watchable as a replay.
- **Character Lineups.** Classic: the Character's own deck, then other Predefined decks, played with its Values, Signature rules and Flaws. Modern: the same decks as Bound cores on loan for the Cup, each rebuilt by the Deck builder with the Character's Unbound cards.
- **Bans.** Character Lineups are open. A Character bans the player deck with the best record in its Dossier, or the highest-rated deck if it has none.
- **Faction dependency.** Lineup decks need different Home factions. With Northern Realms and Nilfgaard released, Lineups of two are the limit; the Masters preset and the grand master wait for four released factions.

**Cup result**

Standings, Pot payout, Cup bonus. Then the player either enters the next Cup, repeating setup steps 2 and 3 while Collections, decks, allowances of every entrant and the seed lineage carry over, or ends the Run, which writes its Score to the Record.

**Persistence**

A Run is seed + Mode + rules + Cups played + current Bracket, Lineups and Pot + every entrant's Collection, decks and allowance. It saves after every Match; a Match in progress saves as in the plan. Load resumes at the Run hub or inside the Match.

### 7.4 Random game

1. **Game setup.** Mode. Optional filters: opponent Tier range, faction.
2. **Roll.** The opponent is drawn uniformly from the Characters within one Tier of the player's rating band in that Mode (glossary, Rating), excluding the last two opponents. The player's deck is rolled too: in Classic a random faction and Predefined deck, in Modern a deck generated by the Deck builder (3.3).
3. **Deck.** The screen shows the opponent and the rolled deck. The player may reroll, or adjust: in Classic pick another Predefined deck, in Modern edit the deck with the full card pool at the standard allowance. The Deck validator must pass before the start.
4. **Match.** One Bo1 Series. In Modern the Character plays the deck its Deck builder makes from its starting Collection at the standard allowance.
5. **Result.** Score, the Rating update, and "again", which rolls anew.

There is no Collection, no Stake and no allowance change. The Dossier is on. A Match left unfinished is kept and appears under Load.

### 7.5 Multiplayer

New game → Multiplayer offers Host and Join.

**Host: game setup**

1. **Mode.** Classic or Modern.
2. **Rule set** (Modern only):

| Rule set | Card source | Allowance | Stakes and Pot | Meant for |
|---|---|---|---|---|
| `open` | Full card pool | Standard for everyone | None | 1×1 and quick Cups |
| `run` | Starter pool, then Collection | Starts low and grows (4.4) | Yes | Cups of three or more |

3. **Format.** Two entrants play one Series. Three to sixteen play a Cup: knockout for 4, 8 or 16, league for 3 to 8.
4. **Series and timers.** Bo1, Bo3 or Bo5 Conquest; turn timer off, 60 s or 90 s; mulligan timer 45 s; deck-building timer.
5. **Characters.** Added by name or by Tier, any number up to the field size.
6. **Modern rules.** `off-faction`; for `run` also Stakes, Pot band, `payout` and the allowance numbers.

**Lobby**

The host shares a code or an address. The lobby lists every entrant, person or Character, with a ready state. The host starts the game when all people are ready; slots still empty in a knockout become byes.

**Deck**

All people build at the same time, hidden from each other: Predefined decks in Classic, the full card pool in `open`, the Starter pool in `run`. Characters use their Predefined decks or the Deck builder. The host's Deck validator checks every deck.

**Play**

- Two entrants: the Series starts at once. Result screen: rematch, change decks, or leave.
- A Cup: every person gets the Run hub. All Series of a Bracket round run in parallel, each on its own Match Host inside the host process; a Series between two Characters runs headless. The Cup advances when every Series of the round is complete.
- **Characters as entrants.** A Character plays for the same Score, Stakes, Pot and allowance as a person and can win the Cup. It starts every multiplayer Run with its starting Collection.
- **A `run` lives on the host.** Collections, Stakes in escrow, the Pot and allowances are host state, so no client can claim a card it does not own. What a person wins exists inside that Run only.
- **Next Cup.** After the payout and once everyone is back and ready, the owner can start another Cup of the same Run with the same field and rules. People submit Lineups from what they now hold at their current allowance and can pay into the new Pot. Characters build from their carried Collections.
- **No-shows.** A person absent 120 s after a Match is called forfeits that Match; two forfeits lose the Series.
- **Pause and resume.** The host can pause between Matches and save. Load reopens the lobby; people rejoin with the same code and identity.
- **Spectators.** Eliminated entrants and invited Spectators receive a public-information View only.

**Hosting options, one protocol**

Both options ship with the first multiplayer milestone. `tavern-host` is the same engine jar started headless, so it adds a launcher and a control channel, not a second implementation.

| Option | Match Host runs | Hidden state | Use |
|---|---|---|---|
| Embedded | Inside the hosting player's client | Host process holds every hand; trust-based | LAN, friends |
| Dedicated | Same engine as a headless process (`tavern-host`), controlled by the host's client | No client holds another Seat's state | Anything competitive |

**Rules of the connection**

- Clients send Intents; the Match Host validates each one and answers with Views. An illegal Intent is rejected, never applied.
- Disconnect: the Seat has 120 s to reconnect and receives a View snapshot. After that the Match is forfeited.
- The replay (seed + decks + Intents) is released to both players after the Match.
- Identity is a display name plus a locally generated id. No accounts.
- Transport: length-prefixed frames over TCP, optional TLS. No NAT traversal; use LAN, a forwarded port, or a dedicated host on a reachable machine.

### 7.6 Load and Records

The Load screen has two tabs.

| Tab | Content | Actions |
|---|---|---|
| Saves | Runs in progress, hosted multiplayer Cups, an unfinished Random game. Each entry shows Mode, current Cup, Bracket position and date. | Resume, delete |
| Records | Score ladders and the Rating per Mode; finished Runs with final standings and Score; every Character's Dossier; replays of the player's Matches and of watched Series. | Open a replay, reset one Dossier, export a replay file |

- Everything on the Records tab comes from the Record store and is read-only apart from the Dossier reset.
- A replay opens in the Match view on a headless-fed Match Host, with pause and step.
- The global Dossier reset stays under Settings → Gameplay; the Records tab resets one Character at a time.

### 7.7 Free play

A sandbox and the development mode, kept from the plan's M7. New game → Free play sets up one Match:

1. **Decks.** Any deck for each side: a Predefined deck, or a deck built in the deck builder from the full card pool at the standard allowance, under any `off-faction` value. Free-play decks are kept in the Record for the next Free play; they never enter a Run, a Random game or a lobby.
2. **Opponent.** Any released Character, or a bare AI level for tests.
3. **Seed.** Shown and editable.

The Match runs on a Match Host like every other. Nothing is booked: no Score, no Rating, no Dossier, no Collection. It is not saved.

## 8. Engine boundary

| Component | Responsibility |
|---|---|
| Rules engine | Deterministic state transitions and events. Unchanged from the plan. |
| Match Host | Wraps one Match: holds state, validates Intents, emits one View per Seat plus a spectator View, holds Stakes in escrow, writes the replay. Runs in-process (single-player, embedded) or in `tavern-host` (dedicated). |
| Seat adapters | Local (input and 3D view), Remote (network), Character (search + Profile). The Match Host cannot tell them apart. |
| Deck validator | Checks a deck against the Mode and the flow: Predefined deck id in Classic; card source, Provision allowance and `off-faction` value in Modern. Runs on the host. |
| Deck builder (AI) | Builds and rebuilds Character decks from Collections, and generates Random game decks (3.3). Headless, seeded, background priority. |
| Series controller | Lineups, Bans, Conquest bookkeeping, Match order. |
| Tournament Controller | Cups: Bracket (knockout or league), seeding, Pot, parallel Match Hosts. Same code for single-player and multiplayer. |
| Reward service | Score, Stake and Pot transfers, allowance growth, Conscripts, deck-repair flags. |
| Run store | One Run (7.3, Persistence). Local file in single-player, host file in multiplayer. |
| Record store | The player's Record: Score ladders, Ratings, finished Runs, Dossiers, replays, statistics, settings. Feeds the Records tab (7.6). |
| Flow controller | The screen state machine of 7.1. Owns no game state; starts and resumes Runs, Random games and lobbies, and starts Free play. |

Profiles, the deck pool, the Starter pool and card ratings are read-only data. Single-player uses the same Intent and View path as multiplayer with an in-process transport, so multiplayer adds a transport and a lobby, not a second code path.

## 9. Key scenarios

1. **Classic Random game.** The player picks New game → Random game and Classic Mode. The roll gives Adam Pangratt as opponent and the Predefined deck `ng-soldiers`; the player adjusts to `ng-knights` and starts. The Match Host fills the two Seats with the Local player and the Character, whose Profile loads Pangratt's Values, Signature rule, Flaw, Budget and Dossier, with the Plan and Habits of `nr-orders`. In Round 1 the player lands an engine; the Signature rule forces removal on Pangratt's next turn and the Habit prior steers the search to that engine. The player wins the Bo1 Series 2–1. The Reward service books the Score for a Tier 3 opponent, and the Record keeps the Dossier's new `engine-list`.
2. **Start of a Modern Run.** The player picks New game → Tournament, Modern Mode and the Tavern Cup preset. The player builds a starting deck from the Starter pool under the starting Provision allowance, with Home faction Northern Realms and six Off-faction cards; the Deck validator accepts it under `off-faction = free`. The deck becomes the Collection. All eight entrants pay a band I card into the Pot. In the Run hub the Bracket shows Zyvik first. The Stake band is II: the player stakes an Unbound card, a starter gold; Zyvik stakes his Signature card, and the Match Host holds both in escrow. The player wins the Series: the Reward service moves Zyvik's Stake into the player's Collection and raises the player's allowance by 2. Back in the Run hub the player fits the new card into the deck.
3. **A lost Series and the next Cup.** In the semi-final of the same Tavern Cup Irina Renarde plays a deck her Deck builder (AI) assembled from her Collection. The player loses the Series and the Stake. The Cup is over for the player; the entry Stake stays in the Pot, and the deck is flagged. With no spare card of that cost, the Reward service fills the hole with a Conscript, a Bound card. The Tournament Controller finishes the other Series on headless Match Hosts; Irina wins the Cup, picks her five cards from the Pot of eight before the runner-up and third place, and her deck is rebuilt. The player enters a custom Cup in the same Run: a league of six, Bo3 Conquest, Lineups of two decks (Northern Realms and Nilfgaard) without Bans. Collections and allowances carry over, and Irina must stake the card she took first.
4. **Open 1×1 on a dedicated host.** The player picks New game → Multiplayer → Host, Modern Mode, rule set `open`, Bo3 Conquest with one Ban, and shares the lobby code. A Remote player joins. Both build Lineups from the full card pool at the standard allowance; the Deck validator on `tavern-host` checks them. Each bans one deck. Clients send Intents and render only their own View. One player drops in Round 2, reconnects inside the grace period and receives a View snapshot. After the Series both receive the replays and their Score with the `E` factor. There is no Stake, no Collection, and no Dossier is written.
5. **Multiplayer Run with Characters.** The host sets up a Modern `run`: a league of six with four people and the Characters Raymond Maarloeve and Josta. Every person builds a starting deck from the Starter pool; the Characters' decks come from the Deck builder. Each entrant pays into the Pot, and the Run is kept on the host. Three Series run in parallel on three Match Hosts; the one between the two Characters runs headless. Each Series moves a Stake and raises the winner's Provision allowance. One person forfeits two Matches as a no-show and loses that Series. The host pauses and saves; the next day Load reopens the lobby and the people rejoin. Josta wins the league and picks first from the Pot; the runner-up and third place take the rest. The table lists Score and Cup bonus for people and Characters alike.

## 10. Decisions and open points

Decided on 2026-10-07:

1. **Stake choice.** A Character stakes its best card of the band (4.3).
2. **Pot payout.** The 60 / 30 / 10 split is the default; winner takes all is a setting (4.3).
3. **Provision allowance.** The numbers of 4.4 stand as the starting point, and Characters gain allowance by the same rule as people.
4. **Hosting.** The dedicated `tavern-host` is built from the start, next to the embedded host (7.5).
5. **Records.** Score ladders, finished Runs, Dossiers and replays live on a Records tab of the Load screen (7.6).

Decided on 2026-10-07 for v0.5.1 (ADR 0086; the owner did not answer, so these are defaults and open to change):

6. **Free play.** Kept as a sandbox and development mode under New game (7.7). The plan's out-of-Run collection and deck list go away with the new shell (M8); decks then live in Runs, Random games and lobbies.
7. **Masters.** Masters and the grand master wait until four factions are released. The first release offers the Tavern Cup, High Stakes and custom Cups (6, 7.3).
8. **Single-player rating.** One Elo per Mode in the Record, starting at 900 (T1 band) and updated after every Match against a calibrated Character (glossary, 4.1).

Still open:

1. Authoring load: 40 Predefined decks and 57 Profiles with pools and tastes; 16 and 24 for the first release.
2. The Starter pool is the frozen starter decks (house lists, ADR 0013) for the first release. The starting allowance is checked against it: `S − 20` stands (ADR 0188).
