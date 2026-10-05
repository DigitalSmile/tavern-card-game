// The play surface's look until the modelled boards (M3): wood grain, the four rows darker, a centre
// line, and a vignette towards the edges.

cbuffer Board : register(b0, space3)
{
    // Towards the light, world space, length 1; w unused.
    float4 toLight;
    // Melee row z, ranged row z (both sides, ±), a row's half depth and half width.
    float4 lanes;
    // Half the surface's width and depth; zw unused.
    float4 extent;
};

float4 main(float3 world : TEXCOORD0) : SV_Target0
{
    float2 p = world.xz;
    float grain = sin(p.x * 3.1 + sin(p.y * 0.7) * 2.0) * 0.5 + 0.5;
    float3 base = lerp(float3(0.33, 0.24, 0.15), float3(0.42, 0.31, 0.19), grain);
    float z = abs(p.y);
    float inRowX = step(abs(p.x), lanes.w);
    float rows = (step(abs(z - lanes.x), lanes.z) + step(abs(z - lanes.y), lanes.z)) * inRowX;
    float3 colour = lerp(base, base * 0.62, saturate(rows));
    colour = lerp(colour, float3(0.62, 0.48, 0.26), step(z, 0.02) * inRowX);
    colour *= p.y > 0.0 ? 1.04 : 0.96;
    float2 towardsEdge = abs(p) / extent.xy;
    float vignette = 1.0 - 0.35 * saturate(max(towardsEdge.x, towardsEdge.y) - 0.7) / 0.3;
    float lit = 0.55 + 0.45 * saturate(toLight.y);
    return float4(saturate(colour * lit * vignette), 1.0);
}
