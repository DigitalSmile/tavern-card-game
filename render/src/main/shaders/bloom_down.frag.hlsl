// The bloom chain's way down (ADR 0060; design system 4, "5-level down/up chain"): each level is
// half the one above, made with a 13-tap filter (Jimenez, "Next generation post processing in Call
// of Duty: Advanced Warfare", 2014). The first level keeps of each tap only what is brighter than
// the threshold, with a soft knee, before the taps are averaged (so a thin bright rim is not
// averaged away first), and weighs its groups by their brightness so a lone bright pixel does not
// flicker.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

// The level above: the HDR scene for the first level.
COMBINED Texture2D<float4> source : register(t0, space2);
COMBINED SamplerState sourceSampler : register(s0, space2);

cbuffer Down : register(b0, space3)
{
    // xy: one texel of the source in uv; z: the threshold; w: the soft knee.
    float4 texel;
    // x: 1 for the first level (threshold and weighting), 0 below; yzw unused.
    float4 mode;
};

float brightness(float3 c)
{
    return max(c.r, max(c.g, c.b));
}

// What of `c` is above the threshold, with a quadratic knee below it.
float3 prefilter(float3 c)
{
    float b = brightness(c);
    float soft = clamp(b - texel.z + texel.w, 0.0, 2.0 * texel.w);
    soft = soft * soft / (4.0 * texel.w + 1e-5);
    return c * max(soft, b - texel.z) / max(b, 1e-5);
}

float3 tap(float2 uv, float x, float y)
{
    float3 c = source.SampleLevel(sourceSampler, uv + texel.xy * float2(x, y), 0.0).rgb;
    return mode.x > 0.5 ? prefilter(c) : c;
}

// The average of a group of four taps, weighed by 1 / (1 + brightness) on the first level.
float3 group(float3 a, float3 b, float3 c, float3 d, out float weight)
{
    float3 sum = a + b + c + d;
    weight = mode.x > 0.5 ? 1.0 / (1.0 + brightness(sum * 0.25)) : 1.0;
    return sum * 0.25 * weight;
}

float4 main(float2 uv : TEXCOORD0) : SV_Target0
{
    float3 a = tap(uv, -2.0, -2.0);
    float3 b = tap(uv, 0.0, -2.0);
    float3 c = tap(uv, 2.0, -2.0);
    float3 d = tap(uv, -1.0, -1.0);
    float3 e = tap(uv, 1.0, -1.0);
    float3 f = tap(uv, -2.0, 0.0);
    float3 g = tap(uv, 0.0, 0.0);
    float3 h = tap(uv, 2.0, 0.0);
    float3 i = tap(uv, -1.0, 1.0);
    float3 j = tap(uv, 1.0, 1.0);
    float3 k = tap(uv, -2.0, 2.0);
    float3 l = tap(uv, 0.0, 2.0);
    float3 m = tap(uv, 2.0, 2.0);
    float w0, w1, w2, w3, w4;
    float3 sum = group(d, e, i, j, w0) * 0.5
               + group(a, b, f, g, w1) * 0.125
               + group(b, c, g, h, w2) * 0.125
               + group(f, g, k, l, w3) * 0.125
               + group(g, h, l, m, w4) * 0.125;
    return float4(sum / (w0 * 0.5 + (w1 + w2 + w3 + w4) * 0.125), 1.0);
}
