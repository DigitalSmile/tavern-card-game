// The depth of field's blur (ADR 0067; design system 4, "depth of field: half-res blur"): one pass
// of a separable 9-tap Gaussian along one direction, into a target of half the scene's size. The
// post chain runs it four times, across then down, twice, the second round spreading twice as far:
// the board behind the picker, the inspect view and the browser goes soft. Every panel covers the
// whole board, so there is no layer mask: everything in the scene blurs.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

COMBINED Texture2D<float4> source : register(t0, space2);
COMBINED SamplerState sourceSampler : register(s0, space2);

cbuffer Blur : register(b0, space3)
{
    // xy: from one tap to the next, in uv; zw unused.
    float4 step;
};

// The Gaussian's weights for the centre and each pair of taps out from it (sigma about 1.75).
static const float WEIGHTS[5] = {0.2270270270, 0.1945945946, 0.1216216216, 0.0540540541, 0.0162162162};

float4 main(float2 uv : TEXCOORD0) : SV_Target0
{
    float3 colour = source.SampleLevel(sourceSampler, uv, 0.0).rgb * WEIGHTS[0];
    for (int i = 1; i < 5; i++)
    {
        float2 offset = step.xy * i;
        colour += source.SampleLevel(sourceSampler, uv + offset, 0.0).rgb * WEIGHTS[i];
        colour += source.SampleLevel(sourceSampler, uv - offset, 0.0).rgb * WEIGHTS[i];
    }
    return float4(colour, 1.0);
}
