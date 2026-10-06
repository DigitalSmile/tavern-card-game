// The blockout board's frame (ADR 0052): its flat colour with a little grain along x, lit by the
// board's rig and darkened by the shadows of the cards.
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

cbuffer Light : register(b0, space3)
{
    Rig rig;
};

struct Input
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 colour : TEXCOORD2;
};

float4 main(Input input) : SV_Target0
{
    float3 n = normalize(input.normal);
    float grain = sin(input.world.x * 9.0 + sin(input.world.z * 3.0) * 1.5) * 0.5 + 0.5;
    float3 albedo = input.colour * lerp(0.85, 1.1, grain);
    float3 v = normalize(rig.eye.xyz - input.world);
    return float4(max(shade(rig, albedo, input.world, n, v, keyLight(rig, input.world), 0.1), 0.0), 1.0);
}
