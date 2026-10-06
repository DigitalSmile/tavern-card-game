// The distortion pass (ADR 0064; design system 4, "distortion: scene color copy + offset map"):
// the HDR scene read again with its picture bent outward around each shockwave's ring, into a
// second HDR texture the bloom and the final pass then read. The waves are analytic rings, up to
// four (Ripples.MAX), rather than an offset map: what the board's effects send out so far.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

COMBINED Texture2D<float4> scene : register(t0, space2);
COMBINED SamplerState sceneSampler : register(s0, space2);

cbuffer Waves : register(b0, space3)
{
    // x: the screen's width over its height; y: how many waves; z: a ring's half thickness, in
    // screen heights; w unused.
    float4 frame;
    // Each wave: its centre in uv (xy), its ring's radius in screen heights (z), its strength (w).
    float4 waves[4];
};

float4 main(float2 uv : TEXCOORD0) : SV_Target0
{
    float2 offset = float2(0.0, 0.0);
    int count = (int) frame.y;
    for (int i = 0; i < count; i++)
    {
        float2 d = (uv - waves[i].xy) * float2(frame.x, 1.0);
        float distance = length(d);
        float ring = (distance - waves[i].z) / frame.z;
        float push = exp(-ring * ring) * waves[i].w;
        offset += distance > 1e-5 ? d / distance * push / float2(frame.x, 1.0) : float2(0.0, 0.0);
    }
    return float4(scene.SampleLevel(sceneSampler, uv - offset, 0.0).rgb, 1.0);
}
