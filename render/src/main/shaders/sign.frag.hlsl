// The board's signs (ADR 0056): each part in its paint, lit by the board's rig with a little shine
// and darkened by the shadows, plus its glow as light of its own (a leading score's trim, a crown
// lighting up, the coin's ring on the viewer's turn), brighter than 1 in the HDR scene so it blooms
// (ADR 0060).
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

// The glow's HDR multiplier (design system 1.1, `glow-*`).
static const float GLOW = 2.0;

cbuffer Light : register(b0, space3)
{
    Rig rig;
};

struct Input
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    nointerpolation float4 paint : TEXCOORD2;
};

float4 main(Input input) : SV_Target0
{
    float3 n = normalize(input.normal);
    float3 v = normalize(rig.eye.xyz - input.world);
    float3 lit = shade(rig, input.paint.rgb, input.world, n, v, keyLight(rig, input.world), 0.35);
    return float4(max(lit + input.paint.rgb * input.paint.w * GLOW, 0.0), 1.0);
}
