# ADR 0068 — M5 slice 5b: the statuses on the cards

Status: Accepted (M5, 2026-10-06). The second part of slice 5 (ADR 0060, split in ADR 0067).

## Context

Design system 6.3 gives each status a surface effect:

| Status | Surface effect |
|---|---|
| Shield | Thin golden barrier with fresnel, flashes and shatters on hit |
| Lock | Chains snap across the card, trigger mark greys out |
| Poison | Green film with slow bubbles; second poison triggers the destroy class in poison flavor |
| Bleeding | Red droplets on each tick |
| Vitality | Green pulse on each tick |
| Veil | Violet edge shimmer |
| Doomed | Faint purple edge |
| Spying | Eye mark on the banner |
| Resilience | Anchor mark, card stays during the round sweep |

Design system 3.1 places status marks at board size: "bottom left, centre ≈ (0.22, 0.93), diameter ≈ 0.20; dark disc with a `status-icon` glyph; several stack to the right".

How things stood before this slice:

- The board showed only the Shield, as a golden ward (ADR 0053). It was packed as `armor + 1000` in the instance's fourth face float.
- The rules emit these events for the statuses:
  - `StatusChanged(id, status, gained)` when a status comes or goes. A Shield that blocks a hit goes with `gained = false`.
  - `VitalityChanged(id, before, after)` when Vitality (positive turns) or Bleeding (negative turns) is given, ticks or is purged.
  - Nothing for a second Poison: the engine destroys the card at once, with no `StatusChanged`.
  - Nothing when a card leaves the board: its statuses are cleared silently.

## Decision

### The marks on the face

1. **`render.card.CardStatus`** is the render's own list of statuses that show on a card: Shield, Lock, Poison, Veil, Doomed, Spying and Resilience. `:render` still sees no rules.
   - `CardMarks` carries a `Set<CardStatus>` instead of a Shield flag. The old four-argument constructor and `shield()` stay.
   - `packedArmor` is `armor + 1000 × bits`. The Shield is bit 0, so `1000` alone still means the Shield. With every status the float holds 127,020, still exact.
   - The armor must be below 1000.
2. **`Marking`** maps the rules' statuses onto the render's, in both card styles. Zeal, Immunity and Defender have no look in 6.3 and get none.
3. **`status.hlsli`** (included by `card.frag`) draws the statuses on the front face from those bits:
   - **Lock:** two chains across the face's diagonals, drawn into the albedo before the light. Each chain alternates face-on oval links with edge-on bars, its links lit along their tops and casting a small shadow down and right.
   - **Spying and Resilience:** dark discs with a gold rim at design system 3.1's place, stacking to the right. Spying's disc has an eye (an almond and a pupil), Resilience's an anchor. The glyphs are in `status-icon`, lit a little.
   - **Poison:** a green film over the lit colour, swirling slowly, with bubbles rising through it.
   - **Veil:** a violet shimmer running along the edge.
   - **Doomed:** a faint purple edge.
   - **Shield:** the existing ward, plus a fresnel barrier that brightens where the card turns away from the eye.

### The effects as statuses come, go and tick

1. **New effect classes** (`EffectLibrary`), in the status colour tokens made HDR:

   | Class | Layers |
   |---|---|
   | `SHIELD` | a golden sweep, a soft flash, a light |
   | `SHIELD_BREAK` | a golden flash, gold shards (`Bursts.shards(colour, n)`), a jolt, a light: "flashes and shatters on hit" |
   | `LOCK` | a steel flash and a short jolt, the chains "snapping", a few steel shards |
   | `POISON` | a green flash and glow, green bubbles rising |
   | `BLEEDING` | a faint red flash, dark red droplets (`Bursts.droplets`) that fall and partly cover the table |
   | `VITALITY` | a green glow pulse, a small ring, a light |
   | `VEIL` | a violet sweep and motes |

2. **`DESTROY`** now dissolves in its flavor's light. Fire keeps its embers. Any other flavor gets motes of its own colour.
3. **The presenter:**
   - **Status events.** `StatusChanged` plays `SHIELD` or `SHIELD_BREAK` for the Shield, and `LOCK`, `POISON` or `VEIL` when those are gained. Losing those, and gaining Doomed, Spying or Resilience, play nothing: their marks appear or go with the state.
   - **Vitality and Bleeding.** `VitalityChanged` plays `VITALITY` or `BLEEDING` when turns are given or tick down by one, in a `fast` beat. A purge plays nothing and makes no beat.
   - **A second Poison.** `Presenter.poisonDeaths` follows the events from the table before: which cards are poisoned, and their power. A poisoned card destroyed with power left was killed by Poison, since damage would have taken it to 0. `CardFacts.poisonDeath` makes its `DESTROY` play in the poison flavor (a green dissolve).
   - Nothing plays in a round's sweep.

## Deferred

- **Lock greying out the trigger mark.** The mark is part of the composed face (ADR 0049). Greying it means recomposing the face or masking it in the shader by the frame layout. It waits for the per-card entries (slice 6) or the face layout's next change.
- **Resilience's card "staying during the round sweep".** The rules already keep it, and the presenter shows it staying. Nothing more is drawn.
- **The status marks in the inspect view's portrait.** The portrait draws the Shield's ward (ADR 0055). The other marks would need the composer to draw them too. They are listed in the inspect view's text.

## Rejected

- **A fifth per-instance `float4` for the statuses.** Seven bits fit over the armor's thousands, with no change to the instance layout or `CardInstance.STRIDE`.
- **Status icons from the frame atlas.** the card database's frame set has no status glyphs in the grabbed set. Procedural glyphs need no asset and scale with the card.
- **Telling a poison death by "poisoned before the action".** A poisoned card hit to 0 by damage would then dissolve green. The power left at the destroy tells the two apart.

## Consequences

- Locked cards wear chains, poisoned ones a bubbling green film, veiled ones a violet shimmer, doomed ones a purple edge. Spies show an eye, and resilient cards an anchor.
- Shields glow at grazing angles and shatter into gold when they block a hit.
- Bleeding drips red and Vitality pulses green on their ticks, and a second Poison dissolves its card in green.
- Tests:
  - `CardMarksTest`: the bits over the armor, the old Shield packing, every status exact.
  - `MarkingTest`: the statuses with a look, in both styles.
  - `EffectLibraryTest`: each status's signature layers and colours; a destroy's dissolve in its flavor.
  - `PresenterTest`: status cues; Vitality and Bleeding ticks, gifts and purges, and their beat; poison deaths against a death by damage.
  - `BoardRendererGpuTest`:
    - chains grey the face, Poison greens it, Veil tints the edge violet, and the eye and anchor glyphs are blue on their discs;
    - the `statuses` golden.
- Checked on the GPU: the `statuses` golden by eye, and seed 42 autoplay at High.
