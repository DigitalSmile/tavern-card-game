# GWENT (standalone client) rules verification sweep: Neutral / Northern Realms / Nilfgaard, as of client 14.x

This sweep closes several open rows with official evidence. Effect-driven plays count as "plays".\[1\] Order (Grace) units cannot use their Order before Grace is met.\[1\] Timers fire before all other end-of-turn effects and only restart when the card text says "reset the Timer".\[2\] Row hazards are lost at round transition.\[3\] Infusions are disabled by Lock and do not work from the graveyard.\[1\]\[4\] The two highest-value engine questions are still not officially documented: (1) what a passed player's turns look like (community sources agree on the main model and disagree on one edge case), and (2) how ties are broken for single-target "highest/lowest" effects (the only written rule is beta-era: random).

## TL;DR
- **Settled by official patch notes:** plays from deck or graveyard and Spawned-then-played cards count as plays (10.8 Nekurat, 10.10 Fallen Rayla, 9.3 Brokvar Hunter fixes). Patch Notes 10.8 (August 2022) says Bronwen, Reynard and Windhalm "are no longer able to use their Order abilities before the Grace requirement is met". A Timer only restarts when its text says "reset". Patch Notes 10.7 defines Infused and adds that "Lock disables Infused abilities". Row hazards are removed at round transition: in Patch Notes 10.11, Tir ná Lia's Devotion re-Spawns Frost "equal to the amounts lost during the last round transition". Leticia's extra Patience is applied at the end of the turn.
- **Community-only (marked CONFLICTING/weak):** a passed player still gets a full automatic turn every cycle (turn-start and turn-end effects resolve, no actions) for as long as the opponent keeps playing. Sources disagree on whether there is one extra "shadow" turn after the second pass. The best-documented model is that there is not.
- **NOT FOUND for the live client:** tie-breaking for "highest/lowest" (beta 2016–17 rule: random), where the stratagem is placed, where effect-played cards are placed, ownership of moved cards, and most of the Deathblow/Deathwish ordering edge cases. Implement these behind configurable flags.

## Key Findings

### 1. Section A: core engine questions

| # | Verdict | Client behaviour | Source(s) | Version/date |
|---|---|---|---|---|
| 1 | CONFLICTING (community only) | After a player passes, their turns keep happening: turn start, automatic end because they have passed, then end-of-turn triggers. They cannot play cards or use Orders. This repeats every cycle until the opponent passes. When the second player passes, that player's own end-of-turn still resolves, but the first passer gets no further turn.\[5\] A 2020 thread instead claims the first passer's engines get "one shadow turn" after the second pass.\[6\] The 2024 thread, with a step-by-step explanation, is newer and more detailed. Prefer it, and treat the 2020 report as probably a turn that happened before the second pass. Supporting signal: the official Sangreal infusion text (11.1) has a separate "once both players have passed" hook.\[7\] | Steam app 1284410 thread "Turns are too complicated" (Aug 2024); Steam thread "NR unit that boosts on opponent pass?" (Nov 2020); playgwent news/47302 (11.1) | 2024 (newer) vs 2020 |
| 2 | NOT FOUND (live); beta rule = random | No post-Homecoming source states the tie rule for single-target highest/lowest effects. The beta "Highest" keyword said ties are resolved randomly.\[8\] Several beta card texts said the same (Francis Bedlam, Alzur's Double-Cross, Miruna), as did CDPR's @PlayGwent account (7 Jan 2017).\[9\]\[10\]\[11\] No source supports leftmost or board order. Effects that hit all highest units (Geralt: Igni) hit every tied unit; this is community-sourced.\[12\]\[13\] | gwent-archive.fandom.com "Highest" (beta); gwent.fandom.com Cards History Neutral(1)/Monsters; Steam Igni thread (2020) | Beta 2016–17 (labelled beta) |
| 3 | NOT FOUND | No written source gives the stratagem's row or position, or whether it ends at end of round 1. The glossary only says it is a card given to the player who starts, with Tactical Advantage as the default.\[14\] Indirect clue: Radeyah's Melee mode Spawns a stratagem on the Melee row (10.9 fix),\[15\] but that card text is not the default placement rule. | gwent.fandom.com Glossary; playgwent news/45274 (10.9) | 10.9 |
| 4 | NOT FOUND | No source says whether the player chooses row and position for cards played from deck or graveyard. | — | — |
| 5a | Partially, community only | Reactive abilities resolve after the whole triggering effect finishes, not in the middle of it. Players report that Berserk checks after the effect and that Dagur is boosted after all the damage.\[16\] This means a Deathwish/reaction caused by the first target waits until the multi-target ability completes. | Steam app 1284410 thread "So many cards that don't actually work" (May 2020) | 2020 |
| 5b–d | NOT FOUND | No source covers victim Deathwish vs killer Deathblow ordering, Deathblow per kill vs per ability, or credit for Poison/Bleeding/set-to-0 kills. Related official fixes: Hen Gaidth Sword now banishes on Deathblow when it has a stored soul (10.8). Weavess: Incantation triggers Deathwishes before Giant Toad can react (10.8).\[1\] | playgwent news/44854 (10.8) | 10.8 |
| 5e | CONFIRMED (partial) | Cards that Scenarios, Locations and certain units Spawn and add to the play stack no longer jump to the top of the stack.\[1\] They queue behind what is already there (FIFO-like). Arachas Queen now respects trigger order when played with both Syanna and Weavess: Incantation.\[17\] | playgwent news/44854 (10.8); news/46889 (10.12) | 10.8, 10.12 |
| 6 | NOT FOUND | Exposed is defined as triggering when the unit loses all its Armor.\[14\] Neither the non-damage armor-removal case nor the lethal-hit case is documented. Related: Bjorn's Drakkar infusion now triggers even when Armor fully absorbs the damage (10.9).\[15\] | gwent.fandom.com Glossary; news/45274 | 10.9 |
| 7 | CONFIRMED (restart); NOT FOUND (set-to-0) | A Timer counts down before the end of your turn and triggers at 0.\[2\] Restarting is explicit card text: Queen Meve's current text is "Timer 3: … and reset the Timer", so a Timer without "reset" does not restart.\[18\] Patch Notes 10.5 states that Timer abilities "will now trigger before all end of turn effects", so an engine Summoned by Portal or Megascope now gets its own end-of-turn trigger. Whether Meve's Deploy reducing the Timer to 0 fires it immediately is not documented. | playgwent news/43061 (10.5); gwent.one card 202887 (v14.9.0) | 10.5 → 14.9 |
| 8 | NOT FOUND (inference only) | Shield blocks the next instance of damage. Bleeding damages the unit by 1 at its turn end.\[19\] No source says whether a tick consumes the Shield. Since Bleeding is damage, the definitions imply the Shield would block the tick, but this is not confirmed. | playgwent news/26452 (Crimson Curse keywords) | 2019 |
| 9 | NOT FOUND | Only related item: "Mulligan cards (Cursed Scroll, Morvran Voorhis, Snowdrop) can no longer be abused to gain card advantage" (10.11).\[3\] | playgwent news/46396 (10.11) | 10.11 |
| 10 | NOT FOUND | No source covers printed statuses on spawned copies or the full-row timing check. Related: Cat Witcher Saboteur no longer skips its damage when its target is on a full row and cannot be moved (10.5),\[2\] so a failed move does not cancel the rest of the ability. | news/43061 | 10.5 |
| 11 | Partially (community) | You can pass only if you have not played a card, used the leader ability or triggered an available action that turn.\[20\] An optional client setting auto-passes when you have no actions left.\[21\] A round ends when both players pass or both have no cards in hand.\[14\]\[20\] Empty-hand-with-Orders edge cases are not documented. | Steam threads (2020–21); gwent.fandom.com Glossary | 2020–21 |
| 12 | Partially | Seize moves the unit to the same row type on the seizer's side.\[14\] Position, full-row behaviour and Spying removal are not documented. | gwent.fandom.com Glossary | current wiki |
| 13 | NOT FOUND | — | — | — |
| 14 | Partially | Tooltip: at the end of your turn, if the Order was not used, the value increases by 1 for the rest of the game.\[14\]\[22\] So the test is "Order not used this turn", and the value persists. 9.4 tooltip fix: Leticia can raise her own Patience if her Order is reset in the same turn.\[23\] Patch Notes 9.6 (6 December 2021) then removed this: "Her Order ability no longer affects her own Patience value when the ability is reset." Alumni reads "the highest Patience achieved by your Ban Ard/Aretuza Student cards", so it is a tracked maximum.\[24\] Growth on the turn played and while Locked are not documented (related: Stockpile no longer reduces Cooldowns of Locked units, 10.8).\[1\] | gwent.one card 202990; playgwent news/39409 (9.4), news/40147 (9.6); Price of Power set page | 9.4–9.6, 10.8 |
| 15 | NOT FOUND (reset rules) | Counter: when the condition is met, reduce the counter by 1, and trigger at 0.\[14\] Flyndr's Crew no longer loses all Counters when Locked in hand by Prophet (10.9).\[15\] Deithwen Arbalest gained Counter 6 and now damages only one unit at a time when several statuses are applied at once (11.10).\[25\] | gwent.fandom.com Glossary; news/45274; news/49288 | 10.9, 11.10 |
| 16 | CONFIRMED (before); inference (after) | 10.8: Bronwen, Reynard and Windhalm can no longer use their Order before the Grace requirement is met. Viraxas can no longer bypass Grace requirements when activating a unit's Order.\[1\] Grace is defined as "the first time" power reaches n, so the unlock is a one-time event.\[4\] Losing power afterwards is not documented as re-locking it. | news/44854 (10.8); news/44165 (10.7) | 10.8 |
| 17 | CONFIRMED (row); partial | Seize and opposite-row moves target the same row type on the other side. If the row is full the move fails, but the rest of the ability still resolves (Cat Witcher Saboteur fix).\[2\] Princess Adda and Svalblod no longer react to units moved between rows on the same side (11.10).\[25\] Status retention is not documented. | Glossary; news/43061; news/49288 | 10.5, 11.10 |
| 18 | NOT FOUND | — | — | — |
| 19 | CONFIRMED | Effect-driven plays count as plays. Patch Notes 10.8 says "Nekurat now reacts to Vampires played from the opponent's deck or graveyard". Patch Notes 10.10 says "Fallen Rayla now correctly reacts to units that are Spawned before play". Brokvar Hunter and Elven Swordmaster react to units played from the opponent's graveyard (9.3).\[26\] Exceptions are card-specific: Mutagenerator no longer triggers on Disloyal units (10.11), and Boholt is no longer boosted by Soldiers the opponent Spawns on your side (10.11).\[3\] | news/44854; news/45820; news/39250; news/46396 | 9.3–10.11 |
| 20 | NOT FOUND | Texts exist (Traveling Priestess "whenever put back in your deck", Albrich "when moved to the top of your deck"),\[2\]\[15\] but no source addresses mulligans. | news/43061; news/45274 | 10.5, 10.9 |
| 21 | Partially | Infused is a status, and removing it removes the added effects and categories. Lock disables Infused abilities (10.7).\[4\] Graveyard: Dettlaff and Viy no longer Spawn Cataclysm from Deranged Corsair's Infused Deathwish in the graveyard (10.8),\[1\] so infusions do not work from the graveyard. Van Moorlehem Servant cannot copy Infusions (10.9/10.10).\[15\]\[27\] Knight Errant's infusion no longer triggers when the unit is Purified (10.8).\[1\] Tibor + Shackles ordering and Eltibald's point of view are not documented. | news/44165; news/44854; news/45274 | 10.7–10.10 |
| 22 | Partially | Cow Carcass's end-of-turn timing "now works as intended", and its unnecessary Timer was removed (10.8);\[1\] the owner's side is not stated. Mutagenerator ignores Disloyal plays (10.11).\[3\] | news/44854; news/46396 | 10.8, 10.11 |
| 23 | Partially | Locked units still receive Veteran at round transition (10.9 fix),\[15\] so round-transition abilities are not blocked by Lock in that case. Row hazards are lost at round transition: Tir ná Lia's Devotion re-Spawns Frost equal to "the amounts lost during the last round transition" (10.11).\[3\] Ciri: "when you lose a round, move self back to your hand", from the battlefield (Homecoming text).\[28\]\[29\] The full step order is not documented. | news/45274; news/46396; gwent.one 112101; fandom Cards History Neutral(1) | 10.9, 10.11 |
| 24 | NOT FOUND | Start-of-game hooks exist (Daerlan Soldier Spawns a copy in the deck;\[15\] Jan Calveit moves up in the deck; King Bran; Ignatius Hale sets power to 1),\[7\] but their timing relative to the shuffle, coin flip and mulligan is undocumented.\[7\]\[30\] | news/45274; news/40147; news/47302 | 9.6–11.1 |

### 2. Section B: keyword tooltips (paraphrased)

| Keyword | Current tooltip (paraphrase) | Source | Changes |
|---|---|---|---|
| Timer | Before the end of your turn, lower the number by 1; trigger at 0\[2\]\[18\] | playgwent 10.5; gwent.one 202887 | Added 10.5 (replaced per-card counters); triggers before other end-of-turn effects\[2\] |
| Patience | At your turn end, if the Order was not used, raise the specified value by 1 for the rest of the game\[14\]\[22\] | gwent.one 202990 | Added 9.0 |
| Exposed | Triggers when the unit loses all its Armor\[14\] | gwent.fandom Glossary (community wording) | — |
| Counter | Reduce by 1 when the condition is met; trigger at 0\[14\] | Glossary | — |
| Crew | Triggers if the unit is between two Soldiers\[14\] | Glossary | — |
| Bonded | Triggers if you control a copy of this card\[19\] | playgwent news/26452 | Crimson Curse 2019 |
| Deathblow | Triggers if this card destroys a unit\[19\] | news/26452 | — |
| Deathwish | Triggers when the card is moved to the graveyard\[14\] | Glossary | — |
| Echo | At round start, move from the graveyard to the top of the owner's deck and give it Doomed\[14\] | Glossary | Added 7.0 |
| Initiative | Glossary: "first action of your turn" (older wording).\[14\] Newer 10.1 wording ties it to no Order used this turn | Glossary vs 10.1 | 10.1 (newer, prefer) |
| Flanking | If adjacent to only one card: on Melee, end-of-turn ability triggers twice; on Ranged, gain 1 Armor at turn end\[15\] | playgwent news/45274 | Added 10.9 |
| Infused | Status adding effects or categories; removing it removes them; Lock disables Infused abilities\[4\] | news/44165 | Added 10.7 |
| Grace | First time power ≥ n, trigger; immediate if already met on entry\[4\] | news/44165 | Added 10.7; 10.8 Purify fix\[1\] |
| Evolve | Transformation keeping armor, statuses, infusions and power changes\[4\] | news/44165 | 10.7 |
| Clash | Units damage each other simultaneously by their power\[4\] | news/44165 | Added 10.7 |
| Devotion | Bonus if the starting deck has no Neutral cards\[14\] | Glossary | — |
| Adrenaline | Trigger if you have n or fewer cards in hand\[14\] | Glossary | — |
| Doomed | When the card leaves the battlefield, it is Banished\[14\] | Glossary; 10.5 fix | 10.5: tooltip no longer says units only\[2\] |
| Shield | Blocks the next instance of damage\[19\] | news/26452 | — |
| Bleeding / Vitality | −1 / +1 at the owner's turn end; they cancel each other\[14\] | news/26452; Glossary | 8.2: no extra stacks while Veiled\[31\] |
| Poison | A second Poison destroys the unit\[14\] | Glossary | — |
| Veil | Prevents gaining other statuses\[14\] | Glossary | — |
| Immunity | Cannot be targeted; row/board effects still apply\[14\] | Glossary | — |
| Defender | Other units on the row cannot be targeted until the Defender is gone\[14\] | Glossary | 10.9 fix (bypasses closed)\[15\] |
| Duel | Strike by power, then the target strikes back; repeat until one dies\[14\] | Glossary | — |
| Create | Choose one of three random cards from the source to Spawn\[14\] | Glossary | — |
| Spawn / Summon | Spawn adds a card to the game. Summon moves a card to the battlefield without it counting as played (no Deploy)\[14\] | Glossary | — |
| Seize | Take an enemy unit onto the same row on your side\[14\] | Glossary | — |
| Barricade | Triggers if the unit has Armor\[14\] | Glossary | — |
| Resupply | +1 each time you play a Warfare card\[14\] | Glossary | — |
| Formation | Melee: gain Zeal; Ranged: boost self by 1\[14\] | Glossary | — |
| Inspired | Current power above base power\[14\]\[18\] | gwent.one 202887 | — |
| Conspiracy | Trigger if the target has Spying\[14\] | Glossary | — |
| Assimilate | +1 when you play a card not from your starting deck\[14\] | Glossary | — |
| Disloyal | Played on the opposite side\[14\] | Glossary | — |
| Order | Manual ability; unusable for 1 turn after placement unless the unit has Zeal\[14\]\[22\]\[32\] | gwent.one 202887/202990 | — |
| Stratagem | Card given to the player who starts; default Tactical Advantage\[14\] (Order: boost an ally by 5)\[14\]\[32\] | Glossary; gwent.one 202140 | — |
| Gang | Syndicate category grouping\[27\] | news/45820 | Added 10.10 |
| Lineage, Replay, Scenario, Blessing/Curse, Summon nuances | Not captured in fetched sources | — | — |

### 3. Section C: single cards with documented behaviour

| Card | Current text (paraphrase) | Answer | Source | Version |
|---|---|---|---|---|
| Knickers | 3 power, 1 Armor, 8 provisions; "may raid the battlefield to aid you"\[33\] | Mechanics are undocumented officially. A community guide says he jumps from the deck on his own at random, often after 3–4 played cards (weak evidence).\[34\] | gwent.one 202397; Steam guide 2607775048 | 14.9 / 10.8 cost |
| Shupe's Day Off / Shupe forms | Pick a form; each form has 5 abilities\[35\] | Community: 3 of the 5 are offered at random. Mage options: transform the rightmost hand card of each player into a random special; move a random unit to the opposite row; random row effect on all rows; split 13 damage; Spawn and summon a random unit on each side.\[35\]\[36\] Form powers 4/6/10 since 10.10.\[27\] | myesports.net; gwent.fandom Shupe: Mage; news/45820 | 10.10 |
| Leticia Charbonneau | Patience; Order (Ranged): at the end of this turn, allied Patience grows by [n] instead\[22\] | Applied at end of turn; cannot boost her own Patience via reset (9.6)\[30\] | gwent.one 202990; news/40147 | 9.6 |
| Queen Meve | Deploy: Timer −1 per adjacent Inspired-ability unit; Timer 3: boost all allies by 1, reset; gains Armor when boosted\[18\] | Restart is explicit; set-to-0 behaviour not documented | gwent.one 202887 | 14.9 |
| Knighthood | Play a Knight from deck, boost by 1 per Knight you control\[1\] | Counting time not stated | news/44854; news/45274 (cost 9) | 10.9 |
| Royal Inspiration | Order: boost an ally by 5; if it triggered a Grace, refresh and reduce boost by 1\[4\] | Per-round reset not documented | news/44165 | 10.7 |
| Reynard Odo | Whenever you play a unit, boost it by 1; Grace 12: boost boosted allies by 1\[4\] | Order cannot be used pre-Grace (10.8)\[1\] | news/44165; news/44854 | 10.8 |
| Windhalm of Attre / Bronwen | Grace 10, Order: gain Shield (Windhalm)\[4\] | No pre-Grace Orders\[1\] | news/44165; news/44854 | 10.8 |
| Ornate Censer | Boost an ally by damage dealt to enemy units this turn, or damage an enemy by boosts given to allies this turn\[4\] | Text counts totals "this turn" without an "you" restriction; source attribution not documented | news/44165 | 10.7 (Alchemy tag 11.1) |
| Sihil / Masterful Sihil | Damage 1; Deathblow: play a bronze card from hand, then return Sihil to hand; Initiative: +1 damage permanently, at 3 transform into Masterful (damage 3, play bronze, return)\[27\] | Return depends on Deathblow; no-bronze case not documented; general fix: "Draw a card, then…" skips the second step if the draw fails (10.5)\[2\] | news/45820; news/43061 | 10.10 |
| Hen Gaidth Sword | Echo; damage 5, then Spawn and play a Doomed base copy of the stored unit; Deathblow: banish and store the soul\[2\] | Banishes on Deathblow even with a soul stored (10.8)\[1\] | news/43061; news/44854 | 10.8 |
| Tesham Mutna Sword | Damage 5, repeat once per status on the target\[2\] | Bleeding/Vitality are statuses per the established list → they count (inference) | news/43061 | 10.5 |
| Summoning Circle | Resilience; choose a deck unit, Counter = its provisions; −1 per adjacent unit before your turn end; at 0 Summon it, destroy self\[2\] | — | news/43061 | 10.5 (Spell tag 11.1) |
| Mysterious Puzzle Box | Disloyal; Spawns 7-power Lamp Djinn opposite; choose hand card(s); at turn end transform the highest-provision chosen into Thing From the Box, banish self\[2\] | Sunset Wanderers no longer Summoned if transformed rightmost in hand (10.5)\[2\] | news/43061 | 10.5 |
| Portal / Megascope | Timer-based Summons | Summoned engines now get their end-of-turn trigger because Timers fire first\[2\] | news/43061 | 10.5 |
| Traveling Priestess | Veil; Deploy: 0 Charges; +3 Charges whenever put back in deck; Order: boost ally 1; Zeal when Inspired\[2\] | Order no longer disabled when boosted from injured to non-boosted (11.3)\[37\] | news/43061; news/47714 | 11.3 |
| Ring of Favor | Base boost 3 (cost 9)\[2\] | Sunset Wanderers can no longer trigger its Banish (10.5)\[2\] | news/43061 | 10.5 |
| Syanna | — | Syanna's Order into Matta Hu'uri draws two (8.2);\[31\] trigger order with Arachas Queen/Weavess fixed (10.12)\[17\] | news/37466; news/46889 | 8.2, 10.12 |
| Matta Hu'uri | — | See Syanna | news/37466 | 8.2 |
| Ciri | Deploy: damage 3 enemies by 1; when you lose a round, return to hand\[29\] | From the battlefield only (Homecoming wording)\[28\] | gwent.one 112101; fandom history | 1.0+ |
| Regis: Bloodlust | Battlefield effect: Banish the top 3 cards of your deck\[25\] | — | news/49288 | 11.10 |
| Golden Nekker / Ciri: Nova | Both excluded from each other's condition\[25\] | — | news/49288 | 11.10 |
| Casting Contest | — | No longer disables Grace for bronze units\[25\] | news/49288 | 11.10 |
| Henry var Attre | — | Spawned cards shown in preview (UI only)\[25\] | news/49288 | 11.10 |
| Rosa and Edna var Attre | Counts unique Aristocrats only; Spawned copies gain Doomed\[25\] | — | news/49288 | 11.10 |
| Affan Hillergrand | When all leader Charges are used, Summon from deck to random row; with ≥4 Flanking units, play instead and gain Zeal; Order: boost Soldiers with Armor by 1\[25\] | No longer ignores Immune Soldiers (10.10)\[27\] | news/49288; news/45820 | 11.10 |
| Deithwen Arbalest | Counter 6 | Damages one unit at a time for simultaneous statuses\[25\] | news/49288 | 11.10 |
| Princess Adda | Deploy (Devotion): Immunity; first Cursed unit entering during your turn → boost by its base power\[25\] | Ignores same-side row moves\[25\] | news/49288 | 11.10 |
| Albrich | When moved to the top of your deck: boost a random ally 2 and self 2\[15\] | Mulligan interaction not documented | news/45274 | 10.9 |
| Emhyr var Emreis | Deploy: play bronze Soldier/Aristocrat from hand, draw; opponent's played units gain Spying; Order: Seize 1-power Spying enemy; Devotion: refresh Order at turn end\[15\] | — | news/45274 | 10.9 |
| Tibor Eggebracht | Immunity; turn end: Infuse a random enemy with "on receiving a status, damage self 1"; opponent draws on entry (self-damage 12 instead if they passed/full hand)\[15\] | Dudu transform no longer gives a second draw (10.10)\[27\] | news/45274; news/45820 | 10.10 (cost 12 in 10.12)\[17\] |
| Spotter | Deploy: look at top 3 enemy deck units, gain Armor = power; Order: lose all Armor, look at that many top units, Vitality = power (bronze Soldier: boost instead)\[3\]\[15\] | No longer ignores Immune deck units (10.11)\[3\] | news/45274; news/46396 | 10.11 |
| Slave Driver | Damage bronze ally 1, Spawn a 1-power copy; if Soldier, Spawn and play\[15\] | — | news/45274 | 10.9 (power 3, 10.10)\[27\] |
| Combat Engineer | Give 1 Charge to allied Machines in hand, deck, battlefield\[15\] | — | news/45274 | 10.9 |
| Ard Feainn Crossbowman / Light / Heavy Cavalry | Flanking variants (random 1 damage if Soldier played / damage last enemy-played unit / Armor ramp, moves to Melee at 5 Armor, Melee reaction)\[15\] | — | news/45274 | 10.9 |
| Milton de Peyrac-Peyran | Deploy: boost an enemy and self by 3; Order: boost self by the last boost you gave an enemy this round | — | news/45820; news/46396 | 10.11 |
| Palmerin de Launfal | Choose an unboosted enemy, play top deck card, boost that enemy by its provisions (top 3 with Milton)\[27\] | — | news/45820 | 10.10 |
| Toussaintois Hospitality | Order: Spawn and play Buhurt; when you boost enemies on your turn, boost a random ally 1\[27\] | — | news/45820 | 10.10 |
| Imposter | New part: Aristocrat played with ≥4 different statuses on the enemy side → boost it 1\[17\] | Which statuses count is not listed | news/46889 | 10.12 |
| Guillaume de Launfal | Boost self per allied Knight on row, then boost self and an enemy by half their combined power; Order, Grace 14: move all statuses from an enemy to self\[17\] | Rounding not stated (fractions round up per established rules); self-boost works without an enemy target (11.3)\[37\] | news/46889; news/47714 | 11.3 |
| Torres var Emreis: Highest Priest | Doomed, Assimilate; return a non-Doomed non-starting-deck ally to hand, boost 2, Doomed, then play a card; else Create and play an opponent bronze, boost 2\[7\] | — | news/47302 | 11.1 |
| Melitele | Crone: boost self 1 and increase ability values by 1\[7\] | — | news/47302 | 11.1 |
| Griffin Witcher Mentor | Draw top unit, boost 1, shuffle a card back; Adrenaline 4: two of each instead\[17\] | — | news/46889 | 10.12 |
| Allgod | +1 target per Offering in starting deck\[17\] | Chosen vs random not stated | news/46889 | 10.12 |
| Doppler | Melee: choose a hand unit, boost per same primary category; Ranged: +1 per unique primary category\[17\] | — | news/46889 | 10.12 |
| Renfri: Blessing of Kindness | First unit played on your side each turn: odd/even adjacency boosts\[17\] | Charge retention not documented | news/46889 | 10.12 |
| Viraxas | Evolves (10.7)\[4\] | Can no longer bypass Grace when activating a unit's Order (10.8)\[1\] | news/44165; news/44854 | 10.8 |
| King Foltest / Blue Stripes Scout / Princess Pavetta | Non-Neutral units only\[27\] | — | news/45820 | 10.10 |
| Mobilization | Spawn a base copy of a bronze Soldier on its row, boost both 3\[27\] | — | news/45820 | 10.10 |
| Mutagenerator | — | Does not trigger on Disloyal units\[3\] | news/46396 | 10.11 |
| Boholt, Kennet and Gar / Reaver Hunters | — | Boholt not boosted by opponent-Spawned Soldiers; K&G cost 7; Reaver Hunters cost 6\[3\] | news/46396 | 10.11 |
| Cow Carcass | — | End-of-turn timing fixed, Timer removed\[1\] | news/44854 | 10.8 |
| Teleportation | — | Respects Doomed; replayed units are Banished\[1\] | news/44854 | 10.8 |
| Imperial Practitioner | — | Tooltip shows the card it will Spawn\[1\] | news/44854 | 10.8 |
| Olgierd: Immortal | Power cannot be changed by other cards (9.6)\[30\] | Can lose Armor when damage exceeds it (9.6)\[30\] | news/40147 | 9.6 (power 10 in 10.7)\[4\] |
| Jan Calveit | Deploy: sort deck by provision; at game start, move up one position per Tactic\[30\] | — | news/40147 | 9.6 |
| Wyvern Scale Shield | Boost ally 4 and Shield; from graveyard, Shield the next unit you play, then Banish\[2\] | — | news/43061 | 10.5 |
| Ale of the Ancestors / Sangreal | Alchemy tags; Sangreal: Purify and boost 12, Infuse "once both players have passed, damage self 12"\[7\]\[25\] | — | news/49288; news/47302 | 11.1, 11.10 |

**Nothing found:** Practice Makes Perfect (beyond the 9.3 SFX fix), Hubert Rejk, Dwimveandra, Keira Metz, Istredd, Alzur, Toxicologist, Initiate, Squire, Master of Ceremonies, Morvran Voorhis (beyond the 10.11 mulligan fix), Anna Henrietta, Kerack City Guard, Egmund, Coën, Curse of Corruption (tie), Joachim de Wett, Smoke Them Out!, The Last Wish, Inspirational Ballad, Philippa: Blind Fury, Regis, Commander's Horn, Eskel: Pathfinder, Stregobor, Ban Ard Tutor, Sabrina's Inferno, Priscilla, Musicians of Blaviken, Land of a Thousand Fables, Snowdrop, Cosimo Malaspina, Idarran of Ulivo, Selective Mutation, Madoc, Ivar Evil-Eye (power 5 only), Viper/Griffin Witchers, Erland, Keldar, Kolgrim, Warritt, Archgriffin, One-Eyed Betsy, Geralt: Axii, Vlodimir, Free Company, Armorer's Workshop, Wagon, Sapper, Highwaymen, Ramon Tyrconnel, Trollololo, Shani, Megascope (beyond Timer), Bearification, Mushy Truffle, Alissa Henson (cost only), Rience (cost only), Dead Man's Tongue, Blightmaker, Mage Assassin, Master of Puppets (10.9 Defender fix only), Thanedd Turncoat, Lydia van Bredevoort, Illusionist, Chapter of Wizards, Raffard's Vengeance, Abduction, Sandor de Baccalà, Contaminator, Baccalà, Admiral Rompally, The Catriona, Battle Stations!, Imperial Marine, Drakenborg, Redanian Secret Service, Ravanen Kimbolt, Flotsam, Ship Ballista, Aerondight, Arcane Tome, Vial of Forbidden Knowledge, Troll Porter, Runemage, Yennefer cards, Triss: Meteor Shower, Maiden's Shield, Traveling Priestess (mulligan), Sigismund Dijkstra, Obsidian Mirror, Beauclair, Ard Feainn, Gimpy Gerwin, Elf and Onion Soup, Ivo of Belhaven, Gascon, Count Caldwell, Isbel of Hagge, Traheaern var Vdyffir (stats only), Strays of Spalla, Master Mirror, Oneiromancy, Amphibious Assault (cost only), King Belohun, Urcheon/Duny, Radeyah (stratagem fix only), Dulla kh'Amanni, Runewright, Desert Treasure, Ofiri Merchant, Ronvid, Cintrian Envoy, Living Armor, Maxii (Cursed tag only), Vypper, Artaud Terranova, Tissaia de Vries, Vilgefortz: Renegade, Prophet (10.9 Flyndr fix only), Torres: Founder, King Demavend III.

### 4. Contradictions with the "Already established" list
- **None found.** One wording caveat: the fandom Glossary still defines Initiative as "first action of your turn".\[14\] That definition is older than the 10.1 change you already rely on (no Order used this turn). Keep your version, which is newer.
- Doomed and Replay (10.8), Evolve (10.7), Grace (10.7, plus the 10.8 Purify fix), Flanking (10.9) and Timer-first turn end (10.5) all match the official notes.

### 5. Official "Game Fixes" lines that reveal intended rules
- **9.3:** Brokvar Hunter and Elven Swordmaster react to units played from the opponent's graveyard. Bridge Troll can target itself with its Deathwish when triggered by Urn of Shadows. Viy and Dettlaff Deathwishes no longer ignore Doomed.\[26\]
- **9.4 / 9.6:** Leticia's tooltip said she could raise her own Patience if her Order was reset in the same turn (9.4).\[23\] 9.6 reversed this: the reset no longer affects her own Patience. Patch Notes 9.6 also says Olgierd: Immortal "is no longer unable to lose Armor when taking damage that exceeds the Armor amount".
- **10.5:** "Draw a card, then…" cards skip the second action if no card could be drawn. Cat Witcher Saboteur still deals its damage when its target's row is full and the move fails. Drummond Berserker doesn't trigger if it was transformed before its slot in the end-of-turn sequence. Doomed applies to non-units too. Sunset Wanderers can't trigger Ring of Favor's Banish.\[2\]
- **10.8:** Spawned play-stack cards from Scenarios, Locations and units no longer jump to the top of the stack. Grace triggers immediately on Purify if it was met while Locked. Stockpile doesn't reduce Locked units' Cooldowns. Bronwen, Reynard and Windhalm can't use Orders before Grace. Damien resets leader abilities on Cooldown. Dettlaff and Viy don't use Infused Deathwishes from the graveyard. Hen Gaidth banishes on Deathblow with a stored soul. Replay now resets a card only after it leaves the battlefield, so Doomed banishes it. Purified tokens aren't banished on replay. Viraxas can't bypass Grace. Weavess: Incantation triggers Deathwishes before Giant Toad reacts. Cow Carcass's turn-end timing is fixed. Knight Errant's infusion doesn't trigger on Purify. Nekurat reacts to Vampires played from the opponent's deck or graveyard. Treasure Huntress can't target Immune units.\[1\]
- **10.9:** Locked Veteran units still gain base power at round transition. Bjorn's Drakkar infusion triggers even if Armor absorbs all the damage. Fallen Rayla Poisons units replayed by Teleportation. Flyndr's Crew keeps its Counters when Locked in hand. Eternal Eclipse Initiate, Master of Puppets and Curse of Pride can no longer bypass Defender.\[15\]
- **10.10:** Affan no longer ignores Immune Soldiers. Eist triggers Dimun Warship's Deathwish when bringing it back from the graveyard. Fallen Rayla reacts to units Spawned before play. Morkvarg's Infused Deathwishes trigger when it isn't Doomed. Dudu→Tibor doesn't give a second draw.\[27\]
- **10.11:** Mulligan cards can't be abused for card advantage. Boholt isn't boosted by opponent-Spawned Soldiers. Mutagenerator doesn't trigger on Disloyal units. Spotter, Draig Bon-Dhu and Bjorn Stormursson respect Immunity.\[3\]
- **10.12:** Arachas Queen respects trigger order with Syanna and Weavess. Menagerie Keeper treats War Council as a Tactic in hand.\[17\]
- **11.1:** Tyr's ability doesn't trigger during the opponent's turn. Vandergrift's Blade doesn't destroy itself without boosting if the played unit was killed after being played.\[7\]
- **11.3:** Guillaume keeps his Knight self-boost with no enemy target. Traveling Priestess's Order stays enabled when she is boosted from injured to non-boosted.\[37\]
- **11.10:** Casting Contest doesn't disable Grace for bronze units. Deithwen Arbalest damages one unit at a time for simultaneous statuses. Princess Adda and Svalblod ignore same-side row moves. Salamandra Mage counts Adrenaline consistently on Tributes.\[25\]

## Recommendations
- **Implement now (official evidence):** effect-plays count as plays, with per-card exclusions; the Grace gate on Orders; Timers resolve first and restart only when the text says so; Lock suppresses infusions; infusions are inert in the graveyard; row hazards clear at round transition; queued spawns go to the back of the play stack; a failed move does not cancel the rest of the ability.
- **Implement as the default, behind a flag:** a passed player gets automatic turns every cycle (start and end phases) and no extra turn after the second pass. Ties are broken randomly; seed the RNG so tests are reproducible.
- **Verify in the client before coding:** stratagem placement, Shield vs Bleeding, Exposed on non-damage armor loss, Deathblow vs Deathwish order, and ownership of moved cards. No written source covers any of these.

## Caveats
- Section A rows 1, 5a and 11 rest on community Steam posts, not CDPR statements. Row 2's only rule is from the beta.
- Card texts quoted from patch notes may have been changed later by Balance Council patches 12.x–14.x. gwent.one pages showed version 14.9.0 for Meve and Knickers,\[18\]\[33\] but most other cards were not re-checked against 14.x.
- The Shupe "3 of 5 at random" claim comes from a fan site (myesports.net), not an official source.\[35\]

## Sources

1. [Patch Notes 10.8](https://www.playgwent.com/en/news/44854/patch-notes-10-8)
2. [Patch Notes 10.5 - GWENT: The Witcher Card Game](https://www.playgwent.com/en/news/43061/patch-notes-10-5)
3. [Patch Notes 10.11](https://www.playgwent.com/en/news/46396/patch-notes-10-11)
4. [Patch Notes 10.7](https://www.playgwent.com/en/news/44165/patch-notes-10-7)
5. [Turns are too complicated :: GWENT: The Witcher Card Game General Discussions](https://steamcommunity.com/app/1284410/discussions/0/4516632734722215229/)
6. [GWENT: The Witcher Card Game](https://steamcommunity.com/app/1284410/discussions/0/2966145784732582131)
7. [Patch Notes 11.1](https://www.playgwent.com/en/news/47302/patch-notes-11-1)
8. [Highest - Gwent Wiki - Fandom](https://gwent-archive.fandom.com/wiki/Highest)
9. [Cards History - Monsters](https://gwent.fandom.com/wiki/Cards_History_-_Monsters)
10. [Cards History - Neutral (1)](<https://gwent.fandom.com/wiki/Cards_History_-_Neutral_(1)>)
11. [GWENT: The Witcher Card Game trên X: "Play the weakest non-Gold unit from your deck. Ties are resolved randomly." / X](https://x.com/PlayGwent/status/817762475114250240)
12. [Geralt: Igni how do you work? :: GWENT: The Witcher Card Game General Discussions](https://steamcommunity.com/app/1284410/discussions/0/2443713720484837269/)
13. [GWENT: Community Q&A Thread - Ask Your Questions Here](https://forums.cdprojektred.com/index.php?threads/gwent-community-q-a-thread-ask-your-questions-here.9816401/page-48)
14. [Glossary](https://gwent.fandom.com/wiki/Glossary)
15. [Patch Notes 10.9](https://www.playgwent.com/en/news/45274/patch-notes-10-9)
16. [GWENT: The Witcher Card Game](https://steamcommunity.com/app/1284410/discussions/0/2246679252939567771)
17. [Patch Notes 10.12](https://www.playgwent.com/en/news/46889/patch-notes-10-12)
18. [Queen Meve - Human, Soldier, Aristocrat](https://gwent.one/en/card/202887)
19. [Crimson Curse](https://www.playgwent.com/en/news/26452/crimson-curse-new-cards-revealed)
20. [GWENT: The Witcher Card Game](https://steamcommunity.com/app/1284410/discussions/0/3110269213852197286)
21. [GWENT: The Witcher Card Game](https://steamcommunity.com/app/1284410/discussions/0/2246679252925403735)
22. [Leticia Charbonneau - Human, Mage](https://gwent.one/en/card/202990)
23. [Patch Notes 9.4 - GWENT: The Witcher Card Game](https://www.playgwent.com/en/news/39409/patch-notes-9-4)
24. [GWENT: The Witcher Card Game - Price of Power](https://www.playgwent.com/en/updates/price-of-power)
25. [Patch Notes 11.10](https://www.playgwent.com/en/news/49288/patch-notes-11-10)
26. [Patch Notes 9.3 - GWENT: The Witcher Card Game](https://www.playgwent.com/en/news/39250/patch-notes-9-3)
27. [Patch Notes 10.10](https://www.playgwent.com/en/news/45820/patch-notes-10-10)
28. [Ciri](https://gwent.fandom.com/wiki/Ciri)
29. [Ciri - Witcher](https://gwent.one/en/card/112101)
30. [Patch Notes 9.6](https://www.playgwent.com/en/news/40147/patch-notes-9-6)
31. [Season of Love is here + Update 8.2 - GWENT: The Witcher Card Game](https://www.playgwent.com/en/news/37466/8-2-patch-notes)
32. [Tactical Advantage](https://gwent.one/en/card/202140)
33. [Knickers - Beast, Bandit](https://gwent.one/en/card/202397)
34. [Steam Community :: Guide :: Events Guide (Switcheroo, Patience is Virtue)](https://steamcommunity.com/sharedfiles/filedetails/?id=2607775048)
35. [Gwent - The Witcher Card Game](https://myesports.net/gwent?shupe=)
36. [Shupe: Mage](https://gwent.fandom.com/wiki/Shupe:_Mage)
37. [Patch Notes 11.3 - GWENT: The Witcher Card Game](https://www.playgwent.com/en/news/47714/patch-notes-11-3)
