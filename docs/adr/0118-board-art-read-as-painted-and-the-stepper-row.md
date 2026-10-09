# ADR 0118 — The boards' art read as painted; free play's Character stepper on its own row

Status: Accepted (2026-10-09). Corrects [ADR 0117](0117-expansion-slice-5a-the-boards-art-on-the-table.md) after the owner's first run: "the board is very dark", and two overrun warnings on free play's page.

## Context

**The darkness.** ADR 0117 made the plates and frame materials `B8G8R8A8_UNORM_SRGB`, so the GPU turned their stored values into linear light. The scene is not linear, though. `post_final` says so: "the scene's colours are display-referred, as the lit shaders and the colour tokens were tuned". The cards' faces (`FaceTextures`, `B8G8R8A8_UNORM`), the blockout's wood (about 0.38) and the colour tokens are all values as the screen shows them. The rig lights an upward surface by about 0.93 (sky fill 0.36–0.51 plus key 0.39–0.59 at 55°), so a value comes out about as it went in. Each plate therefore showed at roughly the square of its painted value. Northern Realms' lanes, painted at 0.38, showed at 0.12, and Nilfgaard's at 0.04. ADR 0117's brightness table measured those linear values and called them the art's.

**The overruns.** Free play's opponent row held the three AI tiers and the Character stepper (◀ name ▶). With the expansion's Characters, a name such as "Barnabas-Basil Foulty" pushes ▶ out of the row (`free-character-seat` by 23 px, `free-character-next` by 67 px in the owner's run). Offscreen at 1280 × 720 and at 760 × 720, ▶ is drawn into the panel's padding, yet `session.overruns()` does not list it, so `freePlaySeatsACharacterWithItsDeck` (which checks only Zyvik's short name) could not catch it.

## Decision

1. **The colour pictures are `B8G8R8A8_UNORM`** (`GroundPass.COLOUR_TEXELS`), read as stored like a card's face. The normal maps were already unorm. The mips are still made on the GPU, now averaged in the stored values, as the faces' are.
2. **The stepper has a row of its own** under the tiers (`FlowScreen.freePlay`).

The plates' stored values over the lanes (R, G, B), which is how they now show under the rig before the vignette:

| Board | Value |
|---|---|
| Northern Realms | 0.38 0.35 0.33 |
| Nilfgaard | 0.21 0.21 0.21 |
| Monsters | 0.30 0.29 0.28 |
| Skellige | 0.28 0.30 0.33 |
| Scoia'tael | 0.76 0.72 0.63 |
| Tavern table | 0.54 0.37 0.25 |
| Harbour deck | 0.55 0.53 0.49 |
| Noble's study | 0.34 0.22 0.15 |
| Market stall | 0.70 0.61 0.52 |
| Tournament hall | 0.76 0.72 0.65 |

The spread is the art's own (black basalt against white marble). Per-board rigs and colour grading stay for later, as in ADR 0117.

## Consequences

- Northern Realms against Nilfgaard and Monsters against Skellige render at about the blockout's brightness, as painted. The `board-art` golden was rewritten.
- `FlowScreenTest.noCharactersNameOverrunsItsRowInEitherLanguage` steps through all 56 Characters in English and Russian. It asserts the stepper and the tiers are in different rows (it fails without the fix) and that no `free-character` or `free-ai` overrun is listed.
- Still open, and not from this change: at 1280 × 720 the page is taller than the panel. The deck-choice buttons overrun their rows by 13–14 px in height and the free-play deck list is clipped. The extra row makes the page about 45 px taller.
