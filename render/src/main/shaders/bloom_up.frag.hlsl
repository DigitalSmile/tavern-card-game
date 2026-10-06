// The bloom chain's way up (ADR 0060): the level below, spread with a 3 × 3 tent filter, added onto
// the level above it (the pipeline blends additively), from the smallest level to the largest.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

// The level below.
COMBINED Texture2D<float4> source : register(t0, space2);
COMBINED SamplerState sourceSampler : register(s0, space2);

cbuffer Up : register(b0, space3)
{
    // xy: one texel of the source in uv; z: the tent's radius in texels; w: unused.
    float4 texel;
};

float3 tap(float2 uv, float x, float y)
{
    return source.SampleLevel(sourceSampler, uv + texel.xy * texel.z * float2(x, y), 0.0).rgb;
}

float4 main(float2 uv : TEXCOORD0) : SV_Target0
{
    float3 sum = tap(uv, 0.0, 0.0) * 4.0
               + (tap(uv, -1.0, 0.0) + tap(uv, 1.0, 0.0) + tap(uv, 0.0, -1.0) + tap(uv, 0.0, 1.0)) * 2.0
               + tap(uv, -1.0, -1.0) + tap(uv, 1.0, -1.0) + tap(uv, -1.0, 1.0) + tap(uv, 1.0, 1.0);
    return float4(sum / 16.0, 1.0);
}
