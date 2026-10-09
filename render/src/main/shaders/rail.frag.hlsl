// A board's rail (ADR 0117; board-art.md 2.4): the board's frame material tiled along it, with its
// normal map (OpenGL's layout: +Y up the picture, which is against v), lit by the rig and darkened
// by the cards' shadows.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

#include "lighting.hlsli"

COMBINED Texture2D<float4> material : register(t0, space2);
COMBINED SamplerState materialSampler : register(s0, space2);
COMBINED Texture2D<float4> materialNormal : register(t1, space2);
COMBINED SamplerState materialNormalSampler : register(s1, space2);
COMBINED Texture2D<float> shadowMap : register(t2, space2);
COMBINED SamplerComparisonState shadowSampler : register(s2, space2);

#include "shadow.hlsli"

cbuffer Rail : register(b0, space3)
{
    Rig rig;
    // x: tiles per world unit (1 / the board's tile); yzw unused.
    float4 tile;
};

struct Input
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 tangent : TEXCOORD2;
    float3 bitangent : TEXCOORD3;
    float2 uv : TEXCOORD4;
};

float4 main(Input input) : SV_Target0
{
    float2 uv = input.uv * tile.x;
    float3 m = materialNormal.Sample(materialNormalSampler, uv).xyz * 2.0 - 1.0;
    float3 n = normalize(input.tangent * m.x - input.bitangent * m.y + input.normal * m.z);
    float3 albedo = material.Sample(materialSampler, uv).rgb;
    float3 v = normalize(rig.eye.xyz - input.world);
    return float4(max(shade(rig, albedo, input.world, n, v, keyLight(rig, input.world), 0.15), 0.0), 1.0);
}
