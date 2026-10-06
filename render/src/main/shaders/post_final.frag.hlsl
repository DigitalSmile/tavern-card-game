// The post chain's last pass (ADR 0060; design system 4, "grade, tonemap, vignette"): the HDR scene
// with its bloom added, through the tone curve into the canvas, darkened towards the corners, with
// a little grain that also dithers the 8-bit output.
//
// Behind a panel (ADR 0067) the board goes out of focus: the scene gives way to its blurred copy
// (dof_blur; the scene itself where there is no depth of field, on Low) and dims. The effects'
// screen impulses deepen the vignette and pull red and blue apart towards the edges.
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
COMBINED Texture2D<float4> blurred : register(t2, space2);
COMBINED SamplerState blurredSampler : register(s2, space2);

cbuffer Final : register(b0, space3)
{
    // x: the bloom's strength (0 without bloom); y: the tone curve's knee; z: the vignette's
    // strength; w: the grain's amplitude.
    float4 grade;
    // x: the target's width over its height; y: the canvas's time in seconds; zw: unused.
    float4 frame;
    // x: how far out of focus the board is, 0..1; y: how much it dims fully out of focus; z: the
    // vignette impulse; w: the chromatic impulse, in screen heights at the edge.
    float4 focus;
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
    if (focus.w > 0.0)
    {
        // Red outward, blue inward, by as much as the impulse at the edge and nothing at the centre.
        float2 shift = (uv - 0.5) * 2.0 * focus.w * float2(1.0 / frame.x, 1.0);
        colour.r = scene.SampleLevel(sceneSampler, uv + shift, 0.0).r;
        colour.b = scene.SampleLevel(sceneSampler, uv - shift, 0.0).b;
    }
    if (focus.x > 0.0)
    {
        colour = lerp(colour, blurred.SampleLevel(blurredSampler, uv, 0.0).rgb, focus.x);
    }
    colour += bloom.SampleLevel(bloomSampler, uv, 0.0).rgb * grade.x;
    colour *= 1.0 - focus.x * focus.y;
    float peak = max(colour.r, max(colour.g, colour.b));
    colour *= peak > grade.y ? tone(peak) / peak : 1.0;
    float2 centred = (uv - 0.5) * float2(frame.x, 1.0);
    float reach = length(centred) / length(float2(frame.x, 1.0) * 0.5);
    colour *= 1.0 - saturate(grade.z + focus.z) * smoothstep(0.45 - 0.3 * focus.z, 1.0, reach);
    colour += (noise(position.xy, frame.y) - 0.5) * grade.w;
    return float4(saturate(colour), 1.0);
}
