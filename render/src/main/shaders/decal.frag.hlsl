// A mark on the table (ADR 0064), drawn premultiplied "over" the lit board: a scorch is a burnt
// blotch with a ragged edge, embers glowing in it for its first seconds; a dust ring is a faint
// ring of pale dust. Both fade by their opacity.

#include "noise.hlsli"

struct Input
{
    float2 local : TEXCOORD0;
    nointerpolation float4 mark : TEXCOORD1;
};

static const float3 EMBER = float3(2.8, 1.0, 0.25);
static const float EMBER_SECONDS = 1.5;

float4 main(Input input) : SV_Target0
{
    float kind = input.mark.x;
    float opacity = input.mark.y;
    float age = input.mark.z;
    float seed = input.mark.w;
    float r = length(input.local);
    float n = noise(input.local * 3.5 + seed * 1.37) * 0.65 + noise(input.local * 9.0 - seed * 0.71) * 0.35;
    if (kind < 0.5)
    {
        // Scorch: dark in the middle, ragged at the edge.
        float edge = 0.55 + 0.35 * n;
        float alpha = (1.0 - smoothstep(edge - 0.25, edge, r)) * 0.85 * opacity;
        float3 colour = float3(0.025, 0.018, 0.012) * alpha;
        float embers = saturate(1.0 - age / EMBER_SECONDS) * smoothstep(0.62, 0.8, n) * (1.0 - smoothstep(0.2, edge, r));
        colour += EMBER * embers * opacity;
        return float4(colour, alpha);
    }
    // Dust ring.
    // A square, not pow: pow of a negative is undefined (ADR 0120).
    float off = (r - 0.72 - 0.1 * (n - 0.5)) / 0.14;
    float ring = exp(-off * off) * smoothstep(0.35, 0.65, n);
    float alpha = ring * 0.35 * opacity;
    return float4(float3(0.42, 0.35, 0.26) * alpha, alpha);
}
