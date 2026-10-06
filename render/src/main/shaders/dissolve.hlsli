// The dissolve's pattern (ADR 0063; design system 5, "noise threshold with a glowing edge"), shared
// by the card's surface and its shadow so a burned part neither shows nor casts. Needs `ASPECT` and
// `edgeDistance` from the including shader.

// Value noise over the card's face, 0..1, different per card: where the dissolve burns first.
float hash(float2 p)
{
    return frac(sin(dot(p, float2(127.1, 311.7))) * 43758.5453);
}

float noise(float2 p)
{
    float2 i = floor(p);
    float2 f = frac(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return lerp(lerp(hash(i), hash(i + float2(1.0, 0.0)), u.x), lerp(hash(i + float2(0.0, 1.0)), hash(i + 1.0), u.x),
                u.y);
}

// How soon the dissolve reaches a point of the card: the edges first (design system 5, "ember
// dissolve from the edges"), broken up by noise; 0..1.
float burnOrder(float2 uv, float seed)
{
    float2 p = float2(uv.x * ASPECT, uv.y);
    float n = noise(p * 7.0 + seed * 0.37) * 0.6 + noise(p * 19.0 - seed * 0.11) * 0.4;
    float inward = saturate(edgeDistance(p) / 0.35);
    return saturate(inward * 0.55 + n * 0.45);
}

// The width of the dissolve's glowing edge, in burn order.
static const float BURN_EDGE = 0.07;

// Whether a point of burn order `burn` is gone at dissolve `dissolve`; 0 burns nothing, 1 all.
bool burned(float burn, float dissolve)
{
    return dissolve >= 1.0 || (dissolve > 0.0 && burn < dissolve * (1.0 + BURN_EDGE) - BURN_EDGE);
}
