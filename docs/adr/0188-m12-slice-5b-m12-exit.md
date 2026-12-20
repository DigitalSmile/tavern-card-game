# ADR 0188 — M12 slice 5b: scenarios 2 and 3, a whole Modern Cup, the starting allowance, and M12 done

Status: Accepted (2026-10-11). The second half of slice 5 of [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), after the search pass and tech slots of [ADR 0187](0187-m12-slice-5a-the-search-pass-and-tech-slots.md).

## Context

M12's exit criterion (plan v1.0):

> game-flow scenarios 2 and 3 run as tests, and a whole Modern Cup runs headless. The starting allowance is checked against the Starter pool.

Game-flow 10, still open: "2. The Starter pool is the frozen starter decks (house lists, ADR 0013) for the first release. The starting allowance still has to be checked against it."

Slices 1–5a built every piece. The two scenarios still had to be played through as written, and the scenario tests turned up two gaps:

- **League sizes.** Scenario 3's custom Cup is "a league of six". Game-flow 7.3 allows a custom Cup a "field of 4, 8 or 16 … league up to 8", and `CupRules` refused six. Game-flow's multiplayer format (8.x) allows "league for 3 to 8", and scenario 5 is also a league of six.
- **Stale holdings.** `RunSession.problems` read the Run's holdings as they stood when the Cup was entered. While a Cup is open the Tournament Controller holds the live ones, so a card won in a Series was "not owned" when the hub checked a deck against the Collection. `repair` already read the live holdings.

## Decision

1. **`M12ExitTest`** (`:tournament`, through `RunSession` as the pages play it; the player's Matches on Match Hosts with a stand-in in the player's Seat). It holds three tests.
   - **Scenario 2, the start of a Modern Run:**
     - the starting deck is built from the Starter pool at `S − 20` around Northern Realms' starter leader, with exactly six Off-faction cards. The greedy pass puts the Off-faction cards first under `limited`, so it stops at six. The validator accepts the deck under `free`;
     - the deck becomes the Collection;
     - a Tavern Cup with Stakes: all eight entrants pay a band I card into the Pot;
     - the Bracket gives Zyvik first;
     - band II is offered. The player stakes a starter gold, and Zyvik stakes his Signature card (card 202990, 7 provisions); both are held;
     - the player wins: Zyvik's card joins the player's Unbound cards and the allowance is 132;
     - the card is fitted into the deck at the hub (`repair`).
   - **Scenario 3, a lost Series and the next Cup**, on the same Tavern Cup:
     - Irina Renarde meets the player in the semi-final on a legal deck out of her Collection;
     - the player stakes the card of a cost they hold no spare of that Irina values most, and loses;
     - the player is out and their Pot payment stays in the Pot;
     - the lost card's place in the deck goes to a Conscript, Bound;
     - the other Series finish and Irina wins the Cup. She picks first and takes five of the eight Pot cards, the runner-up two;
     - her next deck is built from the richer Collection;
     - the player enters a custom Cup in the same Run: a league of six, Bo3 Conquest, Lineups of two decks (Northern Realms and Nilfgaard, the Nilfgaard deck suggested from the Collection) without Bans. The allowances and Irina's Collection carry over;
     - when the league brings Irina, she stakes the card she took.
   - **Choosing the seed.** The scenario names who meets whom, so the test chooses its Run seed:
     - The Tavern Cup's field and bracket are drawn from the Run's seed alone. The test walks the seeds for one whose Cup draws Zyvik as the player's first opponent and Irina in the next quarter-final, and whose whole field can pay band I. About one seed in 25 000 does, and the walk takes a few seconds.
     - Who wins the other Series follows from the Cup's seed too. Scenario 3 tries the candidates in order, at most twelve, until one plays as the scenario tells. The first does today. A later change to the engine or the AI moves the test to the next candidate rather than breaking it.
     - The player's Seat is a Master (T4 at 300 iterations) where the scenario has the player win, retried from other seeds until it does. It passes at once where the scenario has them lose.
   - **A whole Modern Cup headless:**
     - High Stakes with Stakes, the player on two starting decks;
     - the T3 Characters search their swaps (a few Matches each);
     - every Series staked at the highest band;
     - played to its end with the Pot paid out;
     - the Unbound and Pot cards conserved throughout;
     - the Run read back from its file as it is.
2. **The starting allowance against the Starter pool** (`StartingAllowanceTest`). Measured with the Deck builder's suggestion around every one of the 40 decks' leader abilities (provisions spent, stratagem included; the limit at `S − 20` is 144–148 with the bonus):

   | | Spent | Against the limit |
   |---|---|---|
   | The five starter decks | 128 (Scoia'tael) to 142 (Northern Realms) | all fit |
   | `free` at `S − 20` | 136–148 | binds: nearly all spent, Monsters' and Scoia'tael's starter leaders 9 short |
   | `free` without a limit | 136–190 | most leaders want more than the start allows |
   | `none` at `S − 20` | 122–141 | the faction's own starter cards and the Neutral ones run out first |

   **`S − 20` stands.**
   - Every starter deck fits it.
   - Under `free` it binds, and for most leaders the allowance won in a Run (to `S + 10`) buys dearer cards out of the same pool, so growth matters from the first Series.
   - Under `none` the Starter pool runs out before the allowance does. The growth there pays off once Stakes and the Pot bring other cards, as game-flow means it to.
   - At `S − 30` the Northern Realms starter (142 against 136) would not fit. At `S − 10` most `free` decks would not bind.

   The test checks the three findings: every starter deck fits; under `free` the start nearly fills its limit and at least two thirds of the leaders spend more at the ceiling; under `none` the start and the ceiling build the same deck.
3. **Leagues of 4, 6 or 8** (`CupRules.LEAGUE_FIELDS`, `CupRules.fits`). A knockout keeps 4, 8 or 16. A league must be even: the circle method has no byes. Leagues of 3, 5 and 7 (multiplayer's "3 to 8") wait for byes, with M13. The custom Cup's page offers 4, 6, 8 and 16, each only with the bracket it fits. Game-flow 7.3 says so.
4. **`RunSession.problems`** reads the holdings as they stand, the open Cup's.
5. **M12 is done.** Game-flow 10's open point 2 is closed by point 2. These are left, none of them in the exit criterion:
   - the allowance numbers on the setup (ADR 0184's open item);
   - the custom Cup's left column overrunning with a hand-picked field (ADR 0186's);
   - leagues of an odd size;
   - the coverage guard, which waits for the grand master (ADR 0183).

## Consequences

- The plan's M12 is complete. Next on the plan is M13, multiplayer: `:net`, the Remote Seat, the lobby, reconnects, `tavern-host`, the timers, rule sets `open` and `run`, and its exit with game-flow scenarios 4 and 5.
- Tests:
  - `M12ExitTest` (scenario 2, scenario 3, a whole Modern Cup headless);
  - `StartingAllowanceTest`;
  - `FieldTest.aCustomCupKeepsToGameFlowsFields`, `CustomCupTest.aLeagueIsOfFourSixOrEightAndAKnockoutOfFourEightOrSixteen`, `TournamentFlowTest.theCustomCupOffersALeagueOfSix`.
