// The post chain's last pass (ADR 0060; design system 4, "grade, tonemap, vignette"): the HDR scene
// with its bloom added, through the tone curve into the canvas, darkened towards the corners, with
// a little grain that also dithers the 8-bit output.
//
// The scene's colours are display-referred, as the lit shaders and the colour tokens were tuned:
// below the knee the curve leaves them as they are, and above it bends what would clip towards 1.
// It acts on a colour's brightest channel and scales the colour by the same factor, so a glow
// drawn brighter than 1 (a mark's rim, the hover) keeps its hue instead of washing out to white.
// PostParameters.tone is the same curve in Java.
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
COMBINED Texture2D<float4> bloom : register(t1, space2);
COMBINED SamplerState bloomSampler : register(s1, space2);

cbuffer Final : register(b0, space3)
{
    // x: the bloom's strength (0 without bloom); y: the tone curve's knee; z: the vignette's
    // strength; w: the grain's amplitude.
    float4 grade;
    // x: the target's width over its height; y: the canvas's time in seconds; zw: unused.
    float4 frame;
};

float tone(float x)
{
    float knee = grade.y;
    float shoulder = 1.0 - knee;
    return x <= knee ? x : knee + shoulder * (1.0 - exp(-(x - knee) / shoulder));
}

// A hash of a pixel and a frame to 0..1 (Jimenez's interleaved gradient noise, shifted per frame).
float noise(float2 pixel, float time)
{
    pixel += floor(time * 24.0) * float2(47.0, 17.0);
    return frac(52.9829189 * frac(dot(pixel, float2(0.06711056, 0.00583715))));
}

float4 main(float2 uv : TEXCOORD0, float4 position : SV_Position) : SV_Target0
{
    float3 colour = scene.SampleLevel(sceneSampler, uv, 0.0).rgb;
    colour += bloom.SampleLevel(bloomSampler, uv, 0.0).rgb * grade.x;
    float peak = max(colour.r, max(colour.g, colour.b));
    colour *= peak > grade.y ? tone(peak) / peak : 1.0;
    float2 centred = (uv - 0.5) * float2(frame.x, 1.0);
    float reach = length(centred) / length(float2(frame.x, 1.0) * 0.5);
    colour *= 1.0 - grade.z * smoothstep(0.45, 1.0, reach);
    colour += (noise(position.xy, frame.y) - 0.5) * grade.w;
    return float4(saturate(colour), 1.0);
}
