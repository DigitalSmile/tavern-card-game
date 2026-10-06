// The statuses on a card's face (ADR 0068; design system 6.3), drawn by card.frag from the bits
// CardMarks packs over the armor: Lock's chains and Spying's and Resilience's marks into the albedo,
// before the light; Poison's film, Veil's shimmer, Doomed's edge and the Shield's fresnel onto the
// lit colour. Needs `ASPECT` and `edgeDistance` from the including shader and `noise.hlsli`.

// CardStatus's bits.
static const uint STATUS_SHIELD = 1u;
static const uint STATUS_LOCK = 2u;
static const uint STATUS_POISON = 4u;
static const uint STATUS_VEIL = 8u;
static const uint STATUS_DOOMED = 16u;
static const uint STATUS_SPYING = 32u;
static const uint STATUS_RESILIENCE = 64u;

// The colour tokens (colors.json: lock, poison, veil, status-icon, ink-800, gold-700) and the
// statuses' tints.
static const float3 LOCK_STEEL = float3(0.55, 0.55, 0.57);
static const float3 POISON_TINT = float3(0.62, 1.0, 0.45);
static const float3 POISON_GLOW = float3(0.65, 1.5, 0.35);
static const float3 VEIL_SHIMMER = float3(0.71, 0.55, 1.0);
static const float3 DOOMED_EDGE = float3(0.5, 0.25, 0.65);
static const float3 STATUS_ICON = float3(0.11, 0.47, 0.67);
static const float3 DISC_INK = float3(0.06, 0.055, 0.05);
static const float3 DISC_RIM = float3(0.56, 0.44, 0.19);

// The distance between two face-on links of a chain, in card units.
static const float LINK = 0.085;
// A status disc's radius and its first centre (design system 3.1: "bottom left, centre ≈ (0.22,
// 0.93), diameter ≈ 0.20"; several stack to the right).
static const float DISC_RADIUS = 0.1 * ASPECT;
static const float2 DISC_FIRST = float2(0.22 * ASPECT, 0.93);
static const float DISC_STEP = 0.21 * ASPECT;

// The status bits packed with the armor: the thousands of `packed`.
uint statusBits(float packed)
{
    return (uint) floor(round(packed) / 1000.0 + 0.0001);
}

// How much of a chain from `a` to `b` covers `p` (x), and the light on it (y): face-on links, each
// an oval ring, and edge-on ones between them, a bar.
float2 chain(float2 p, float2 a, float2 b)
{
    float2 along = b - a;
    float length_ = length(along);
    along /= length_;
    float2 across = float2(-along.y, along.x);
    float s = dot(p - a, along);
    float t = dot(p - a, across);
    if (s < 0.0 || s > length_ || abs(t) > 0.05)
    {
        return float2(0.0, 0.0);
    }
    float onRing = (frac(s / LINK + 0.5) - 0.5) * LINK;
    float oval = length(float2(onRing / 0.038, t / 0.022));
    float ring = 1.0 - smoothstep(0.2, 0.36, abs(oval - 1.0));
    float onBar = (frac(s / LINK) - 0.5) * LINK;
    float bar = (1.0 - smoothstep(0.004, 0.007, abs(t))) * (1.0 - smoothstep(0.026, 0.032, abs(onBar)));
    float light = ring >= bar ? saturate(0.55 - 0.45 * t / 0.022) : 0.95;
    return float2(max(ring, bar), light);
}

// The chains of two diagonals across the face, and their shadow on it (design system 6.3, Lock).
float2 chains(float2 p)
{
    float2 down = chain(p, float2(0.04, 0.13), float2(ASPECT - 0.04, 0.87));
    float2 up = chain(p, float2(ASPECT - 0.04, 0.13), float2(0.04, 0.87));
    return down.x >= up.x ? down : up;
}

// `albedo` under Lock's chains: steel, lit along their tops, shadowing the face below and right.
float3 locked(float3 albedo, float2 p, inout float shine)
{
    float2 metal = chains(p);
    float shadow = chains(p - float2(0.007, 0.009)).x;
    albedo *= 1.0 - 0.55 * shadow * (1.0 - metal.x);
    shine = lerp(shine, 0.7, metal.x);
    return lerp(albedo, LOCK_STEEL * (0.5 + 0.7 * metal.y), metal.x);
}

// Spying's eye: an almond outline and its pupil, in a disc's own units (radius 1, y down).
float eye(float2 g)
{
    float lens = min(0.95 - length(g - float2(0.0, 0.62)), 0.95 - length(g + float2(0.0, 0.62)));
    float outline = (1.0 - smoothstep(0.06, 0.12, abs(lens))) * step(abs(g.x), 0.8);
    float pupil = 1.0 - smoothstep(0.17, 0.23, length(g));
    return saturate(max(outline, pupil));
}

// Resilience's anchor: a ring, a stock, a shank and the arms' arc.
float anchor(float2 g)
{
    float shank = (1.0 - smoothstep(0.06, 0.1, abs(g.x))) * step(-0.5, g.y) * step(g.y, 0.6);
    float ring = 1.0 - smoothstep(0.04, 0.08, abs(length(g - float2(0.0, -0.62)) - 0.14));
    float stock = (1.0 - smoothstep(0.05, 0.09, abs(g.y + 0.3))) * step(abs(g.x), 0.34);
    float arms = (1.0 - smoothstep(0.05, 0.09, abs(length(g - float2(0.0, 0.05)) - 0.55))) * step(0.2, g.y);
    return saturate(max(max(shank, ring), max(stock, arms)));
}

// `albedo` with the status disc of `glyph` (0 the eye, 1 the anchor) in slot `slot`; `glow` is
// how much of a glyph lies at `p`.
float3 disc(float3 albedo, float2 p, int slot, int glyph, inout float glow)
{
    float2 g = (p - DISC_FIRST - float2(DISC_STEP * slot, 0.0)) / DISC_RADIUS;
    float d = length(g);
    if (d > 1.0)
    {
        return albedo;
    }
    float3 colour = lerp(DISC_INK, DISC_RIM, smoothstep(0.8, 0.88, d));
    float mark = glyph == 0 ? eye(g) : anchor(g);
    glow = max(glow, mark);
    colour = lerp(colour, STATUS_ICON, mark);
    return lerp(albedo, colour, 1.0 - smoothstep(0.94, 1.0, d));
}

// `albedo` with the marks of Spying and Resilience, left to right.
float3 marked(float3 albedo, float2 p, uint statuses, inout float glow)
{
    int slot = 0;
    if ((statuses & STATUS_SPYING) != 0u)
    {
        albedo = disc(albedo, p, slot, 0, glow);
        slot++;
    }
    if ((statuses & STATUS_RESILIENCE) != 0u)
    {
        albedo = disc(albedo, p, slot, 1, glow);
    }
    return albedo;
}

// The lit `colour` under Poison's film: tinted green, swirling slowly, bubbles rising through it.
float3 poisoned(float3 colour, float2 p, float time, float seed)
{
    float3 film = colour * lerp(float3(1.0, 1.0, 1.0), POISON_TINT, 0.6);
    film += POISON_TINT * 0.08 * noise(p * 6.0 + float2(time * 0.12, -time * 0.2) + seed * 0.1);
    float2 q = p * 9.0 + float2(0.0, time * 0.35);
    float2 cell = floor(q);
    float2 f = frac(q);
    if (hash(cell + seed) > 0.55)
    {
        float2 centre = 0.3 + 0.4 * float2(hash(cell + 1.7), hash(cell + 3.1));
        float radius = 0.1 + 0.15 * hash(cell + 5.3);
        float d = length(f - centre);
        float rim = 1.0 - smoothstep(0.03, 0.07, abs(d - radius));
        float glint = 1.0 - smoothstep(0.0, 0.05, length(f - centre + radius * 0.45));
        film += POISON_GLOW * (rim * 0.5 + glint * 0.4);
    }
    return film;
}

// The lit `colour` with Veil's violet shimmer running along the edge, `edge` from it.
float3 veiled(float3 colour, float2 p, float edge, float time)
{
    float wave = 0.55 + 0.45 * sin(time * 3.0 + (p.x - p.y) * 30.0 + noise(p * 12.0 + time) * 4.0);
    return lerp(colour, VEIL_SHIMMER * 1.8, (1.0 - smoothstep(0.0, 0.09, edge)) * wave * 0.75);
}

// The lit `colour` with Doomed's faint purple edge.
float3 doomed(float3 colour, float edge)
{
    return lerp(colour, DOOMED_EDGE * 1.1, (1.0 - smoothstep(0.0, 0.03, edge)) * 0.55);
}
