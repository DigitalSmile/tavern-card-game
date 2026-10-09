// A board's ground plate (ADR 0117): the painted half-board with its normal map, lit by the rig and
// darkened by the cards' shadows like the blockout's surface (board.frag), changed by the rows'
// weather (weather.hlsli) and with the same vignette towards the edges.
//
// The normal map is in OpenGL's layout, +X right and +Y up the picture (board-art.md 4): on the near
// half that is world +x and -z, on the far half, turned 180°, -x and +z.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

#include "lighting.hlsli"

COMBINED Texture2D<float4> plate : register(t0, space2);
COMBINED SamplerState plateSampler : register(s0, space2);
COMBINED Texture2D<float4> plateNormal : register(t1, space2);
COMBINED SamplerState plateNormalSampler : register(s1, space2);
COMBINED Texture2D<float> shadowMap : register(t2, space2);
COMBINED SamplerComparisonState shadowSampler : register(s2, space2);

#include "shadow.hlsli"
#include "noise.hlsli"
#include "weather.hlsli"

cbuffer Board : register(b0, space3)
{
    Rig rig;
    // Melee row z, ranged row z (both sides, ±), a row's half depth and half width.
    float4 lanes;
    // Half the play surface's width and depth; zw unused.
    float4 extent;
    // Per row (Weathers.ROWS): its weather's code (0 none), how far it has faded in, its age in
    // seconds and the row's z.
    float4 weather[4];
};

// How much of the painted relief the normal map lends the light: a first pass taken from the paint's
// brightness, so painted light and stains would read as relief at full strength.
static const float RELIEF = 0.6;

struct Input
{
    float3 world : TEXCOORD0;
    float2 uv : TEXCOORD1;
    nointerpolation float side : TEXCOORD2;
};

float4 main(Input input) : SV_Target0
{
    float2 p = input.world.xz;
    float3 m = plateNormal.Sample(plateNormalSampler, input.uv).xyz * 2.0 - 1.0;
    m.xy *= RELIEF;
    Ground ground;
    ground.colour = plate.Sample(plateSampler, input.uv).rgb;
    ground.normal = normalize(float3(input.side * m.x, m.z, -input.side * m.y));
    ground.shine = 0.0;
    ground.glow = float3(0.0, 0.0, 0.0);
    ground = weathered(ground, p, lanes, weather, rig.eye.w);
    float2 towardsEdge = abs(p) / extent.xy;
    float vignette = 1.0 - 0.35 * saturate(max(towardsEdge.x, towardsEdge.y) - 0.7) / 0.3;
    float3 v = normalize(rig.eye.xyz - input.world);
    float3 lit = shade(rig, ground.colour, input.world, ground.normal, v, keyLight(rig, input.world), ground.shine)
                 + ground.glow;
    return float4(max(lit * vignette, 0.0), 1.0);
}
