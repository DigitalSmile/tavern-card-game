// The counts on the board's signs (ADR 0056): the digit sheet's white glyph in the quad's paint,
// brightened by its glow, premultiplied for the "over" blend. Unlit, so a count reads the same
// under every light.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

// The face cache's texture array; the digit sheet is one of its layers.
COMBINED Texture2DArray<float4> faces : register(t0, space2);
COMBINED SamplerState faceSampler : register(s0, space2);

cbuffer Sheet : register(b0, space3)
{
    // x: the digit sheet's layer; yzw unused.
    float4 sheet;
};

struct Input
{
    float2 uv : TEXCOORD0;
    nointerpolation float4 paint : TEXCOORD1;
};

float4 main(Input input) : SV_Target0
{
    float coverage = faces.Sample(faceSampler, float3(input.uv, sheet.x)).a;
    float3 colour = saturate(input.paint.rgb * (1.0 + input.paint.w * 0.5));
    return float4(colour * coverage, coverage);
}
