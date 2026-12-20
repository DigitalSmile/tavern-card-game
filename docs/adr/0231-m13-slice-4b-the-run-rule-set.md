# ADR 0231 — M13 slice 4b: the `run` rule set

Status: Accepted (2026-10-19). The second part of M13's slice 4 ([ADR 0202](0202-m13-slice-4a-multiplayer-cups.md)). Amends ADR 0202 (a lobby takes `run`, and its Characters rebuild their decks), ADR 0200 (`F` in a Score against a Remote player) and ADR 0183 (Holdings of several people).

## Context

ADR 0202 split slice 4 and left this part:

> 4b: the `run` rule set. Collections from the Starter pool and the Characters' starting Collections, Stakes in escrow and the Pot, all held on the host. Allowances grow, and the Characters rebuild their decks with the Deck builder.

Game-flow 7.5 gives the rules:

| Rule set | Card source | Allowance | Stakes and Pot | Meant for |
|---|---|---|---|---|
| `run` | Starter pool, then Collection | Starts low and grows (4.4) | Yes | Cups of three or more |

- **Setup step 6:** "for `run` also Stakes, Pot band, `payout` and the allowance numbers."
- **Deck:** "the Starter pool in `run`. Characters use their Predefined decks or the Deck builder."
- **Play:** "A Character plays for the same Score, Stakes, Pot and allowance as a person … It starts every multiplayer Run with its starting Collection." "A `run` lives on the host. Collections, Stakes in escrow, the Pot and allowances are host state, so no client can claim a card it does not own."

Section 4.3 has the rules of Collections, Stakes per Series and the Pot per Cup, and 4.4 the allowances. Single player has all of them since M12 ([ADR 0183](0183-m12-slice-3a-collections-in-a-modern-run.md), [ADR 0185](0185-m12-slice-4a-stakes-and-the-pot.md)), for one player against Characters.

## Decision

### What single player lends (`:tournament`)

The rules stay where M12 put them. Four changes let them hold several people:

- **`Holdings`** no longer needs the player. `Holdings.people` starts a multiplayer `run`: each person by their entrant id (`person-<place>`) at a person's starting allowance. `entered(characters, collections, t5)` gives a T5 an allowance of its own, since a multiplayer `run` has no player for it to match. `Run` keeps the old check: a single-player Run's Holdings hold the player.
- **`ModernSeries.offered(holdings, entrant, lineup)`** answers for any entrant: a person's Unbound cards that the Lineup holds, or a Character's as before. **`ModernSeries.stake(holdings, character, lineup, opponent, band)`** is a Character's Stake against any entrant, a card it won from that opponent first.
- **`PotPayout.preferences`** is how each entrant ranks a Pot's cards: a person by provisions, the dearest first; a Character by its values. `RunSession` uses it too.
- **`RemoteScore`** gains `declinedStake`: `F` is one half when an entrant declined the Series' Stake.

### The setup (`net.lobby`, `net.lobby.run`)

- **`GameSetup.terms`** is a `RunTerms`: the `StakeRules` (on, the Pot's band, `payout`) and the `AllowanceRules`.
  - The default is Stakes on, a Pot of band I split three ways, and game-flow 4.4's allowances.
  - A game under `open` keeps the terms but plays for nothing.
- **`GameSetup.run(bracket, field, format)`** is a Modern Cup under `run`.
- **The setup refuses** a `run` in Classic, as before, and now also a `run` of two: it is "meant for Cups of three or more" (decided). The Pot and the allowance growth only mean something over a Cup.
- **`deckRules`** under `run` is the `off-faction` value at a person's starting allowance, `S − 20`.
- **The lobby takes `run`.** `LobbyServer.Builder.collectible(cards)` gives the cards that may be in a deck, since the Characters' Unbound pools come from them. A `run` without them is refused at `start()`. `ControlServer.Builder.collectible` passes them on, and `tavern-host` gives its card pool's.

### The Deck phase

`LineupCheck` takes a `RunSupport`: the Starter pool, how Characters build, value and stake, and the collectible cards. It is to the host what `RunServices` is to single player.

- **A `run`'s decks** are checked with `DeckCheck` against the Starter pool at a person's starting allowance, as the single-player setup checks a starting deck. A card the pool does not hold is `NotOwned`, and a rule broken is `Invalid`. A Predefined deck is checked the same way, so it is refused when it holds cards from outside the pool.
- **The Pot payment comes with the Lineup.** `SubmitLineup` carries an optional `Stake`. It must be an Unbound card of the Pot's band out of the Collection the Lineup makes, or two of the band below. Anything else is `NotAPayment`, as is a payment where there is no Pot: under `open`, or with Stakes off.
- **Paying nothing** is allowed, as in single player: that person cannot win the Pot.
- **When the deck timer runs out**, a person without a Lineup gets the decks the Deck builder suggests around the starter decks, from the Starter pool, and pays nothing (decided: whoever chose nothing risks nothing).

### The `run` on the host (`HostedRun`)

The Cup's Tournament Controller holds everyone's cards, as it does in a single-player Modern Cup. It settles the Characters' Series on its workers. `HostedRun` keeps the Pot and the people's Lineups, and tells each person what they hold.

**The start:**
1. A person's Collection is the cards of their starting Lineup ("The cards of that deck are the person's Collection").
2. A Character enters with its Predefined deck as Bound cards and its Unbound pool, at its Tier's allowance; a T5 starts at a person's.
3. With Stakes on, the people pay what they chose. Each Character pays the card of the band it values least, or the two of the band below.
4. A person's deck that held a card paid in is repaired.

**The Characters' Lineups** are rebuilt from their cards as each Series begins (`ModernLineups`), in a person's Series and in a headless one alike.
- They use the greedy pass alone (decided). The Deck builder's search pass plays Matches for minutes, and a person's Series is opened on the lobby's thread.
- Building those decks ahead, as single player does (`ready`), is left for later.

**After each Series a person played:**
1. The controller settles it: the loser's Stake goes to the winner, and the winner's allowance grows by a Series.
2. A Series both people abandoned goes to the higher seed, as in ADR 0202, and its Stakes follow the outcome (decided: one rule for the Bracket and the cards).
3. Each person's decks that lost a card are repaired as in single player: a spare card of the same provisions, else a Conscript, which joins their Collection Bound.
4. A hole left flags the deck. That person's next Series does not open until they repair it with `RepairDeck`, around the same leader ability, out of their Collection. The Cup's view shows such a Series as `REPAIRING`.

**The Cup's end:**
- The Pot is paid out by `PotPayout.order` to the first three that paid in, the winner picking first: a person takes the dearest cards, as single player picks for the player (decided), and a Character takes what it values most.
- The winner's allowance grows by a Cup.
- `CupResult` carries the Holdings and the payout.
- The lobby is over, as in ADR 0202. Carrying the Holdings into a next Cup comes with saving the `run` (4c).

### The Stake step (`SeriesStakes`)

A person's Series in a `run` with Stakes begins with `SeriesStep.STAKES`, before the Bans. Game-flow 7.3: "Stake, Ban if the Series has one, Matches".

- **The band** is the highest both entrants cover with the Unbound cards their Lineups hold. Game-flow 4.3 lets only a single-player person pick a lower band.
- **No shared band:** the Series is played without Stakes, at full Score.
- **A Character** stakes at once, by its order.
- **A person** sends `PutStake`: one card of the band, two of the band below, or empty to decline. A Stake that is not valid is answered with the Series as it stands.
- **A decline** settles the Series without Stakes. Each Match's Score is then halved: a person's against a person through `RemoteScore`, the other Scores through `MatchScoring`.
- **What each person sees:** `SeriesView.stakes` is a `StakeView` with the band, their own offer and options, whether each side has chosen, and the Escrow once settled. The other side's offer stays hidden, and so does their Stake until both are in: "Both Stakes are shown before the first coin toss."
- **The choice time:** with a turn timer, a person who has not staked in the choice time puts the cheapest Stake they may (decided: the first option they are shown, as a Ban or pick not made falls to the first deck).
- `SeriesResult.escrow` tells the Cup what the Series was played for.

### Protocol 8

| Direction | Messages |
|---|---|
| Client → host | `SubmitLineup(decks, pot)`, `PutStake(stake)`, `RepairDeck(deck, list)` |
| Host → client | `HoldingState(HoldingView)` |

**Other changes:**
- `GameSetup` gains `terms`.
- `SeriesView` gains `stakes`.
- `CupView` gains `pot`, a `CupPot`: the cards, who paid, and what each place took.
- `CupSeriesStatus` gains `REPAIRING`.
- `LineupProblem` gains `NotOwned`, `NotAPayment`, `NoSuchDeck`, `OtherLeader` and `NotNow`.
- A repair is answered with `LineupChecked`. It is `NotNow` outside a `run`'s Cup, while the person plays a Series, or once the Cup is over.

**`HoldingView`** goes to its person alone:
- when the Cup starts;
- after each of their Series;
- after a repair, and on a reconnect;
- after the payout.

It carries their Collection, their allowance and their Lineup's decks as the host holds them, the flagged ones marked. It never names another entrant's cards.

## Consequences

- **People and Characters play a Modern `run` between processes**, for Stakes and a Pot held on the host. Game-flow scenario 5 lacks only pause, save and Load (4c) and its pages (slice 5).
- **Single player plays as before.** `RunSession` only shares `PotPayout.preferences`, and every `:tournament` test passes.
- **Tests:**
  - **`RunCupTest`** (over the network): a league of Ann, Bob and Josta.
    - Ann's Predefined deck is refused, and her starting deck is taken with a band I card for the Pot.
    - Bob declines every Stake. Ann and Josta play for band IV, Josta trading up.
    - The loser's Stake is in the ledger to the winner, and the Pot goes to Ann and Josta, never Bob.
    - No Unbound card is made or lost, and every allowance is its start plus 2 per Series won and 4 for the Cup.
    - Each person's last `HoldingView` is the host's, and the Cup's view shows the Pot paid out.
    - A second case: Bob never answers a Stake and gets the cheapest one when his choice time runs out on a clock the test moves. A repair before the Cup and after it is `NotNow`.
  - **`SeriesStakesTest`:**
    - the highest band;
    - a Bound card refused;
    - a Stake hidden until both are in;
    - a decline;
    - the timeout;
    - a Character staking by its order;
    - no shared band.
  - **`HostedRunTest`:**
    - the start's Collections and allowances;
    - the Pot paid by Ann and Josta, not Bob;
    - the cards conserved;
    - a deck repaired after a payment;
    - Stakes off;
    - a flagged deck holding its person's Series;
    - a repair's `NoSuchDeck`, `OtherLeader`, `NotOwned` and success.
  - **`LineupCheckTest`:** a `run`'s fallback legal under `free` and `none` in Bo1 and Bo3, and the Pot payment's rules.
  - **Smaller tests:** `GameSetupTest` (`run`), `ProtocolCodecTest` (protocol 8's messages), `HoldingsTest`, `ModernSeriesTest`, `PotPreferencesTest`, `RemoteScoreTest` and `RunTest`.
- **Not here:**
  - pause, save and Load, a `run` across Cups, and scenario 5 headless (4c);
  - the pages (slice 5);
  - the Characters' search pass in a `run`;
  - a time limit on a repair: a person who never repairs a flagged deck holds their next Series, as one who never bans holds a Series without a turn timer.
