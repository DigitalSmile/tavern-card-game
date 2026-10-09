// The play surface (ADR 0038): wood grain, the four rows darker, a centre line and a vignette
// towards the edges; lit by the board's rig and darkened by the cards' shadows (ADR 0052). Under a
// row's weather the ground changes (weather.hlsli, ADR 0069). A board with art draws its ground plate
// instead (ground.frag, ADR 0117).
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

#include "lighting.hlsli"

COMBINED Texture2D<float> shadowMap : register(t0, space2);
COMBINED SamplerComparisonState shadowSampler : register(s0, space2);

#include "shadow.hlsli"
#include "noise.hlsli"
#include "weather.hlsli"

cbuffer Board : register(b0, space3)
{
    Rig rig;
    // Melee row z, ranged row z (both sides, ±), a row's half depth and half width.
    float4 lanes;
    // Half the surface's width and depth; zw unused.
    float4 extent;
    // Per row (Weathers.ROWS): its weather's code (0 none), how far it has faded in, its age in
    // seconds and the row's z.
    float4 weather[4];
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
    Ground ground;
    ground.colour = colour;
    ground.normal = float3(0.0, 1.0, 0.0);
    ground.shine = 0.0;
    ground.glow = float3(0.0, 0.0, 0.0);
    ground = weathered(ground, p, lanes, weather, rig.eye.w);
    float2 towardsEdge = abs(p) / extent.xy;
    float vignette = 1.0 - 0.35 * saturate(max(towardsEdge.x, towardsEdge.y) - 0.7) / 0.3;
    float3 v = normalize(rig.eye.xyz - world);
    float3 lit = shade(rig, ground.colour, world, ground.normal, v, keyLight(rig, world), ground.shine) + ground.glow;
    return float4(max(lit * vignette, 0.0), 1.0);
}
