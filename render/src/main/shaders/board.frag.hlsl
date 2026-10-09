// The play surface (ADR 0038): wood grain, the four rows darker, a centre line and a vignette
// towards the edges; lit by the board's rig and darkened by the cards' shadows (ADR 0052).
//
// Under a row's weather (ADR 0069; design system 6.4, "ground blend mask") the ground changes: ice
// creeps over it under frost; it is damp under fog; wet, darker and glossy with rings spreading
// under rain and storm; scorched with glowing cracks under a cataclysm; tinged green under a
// Dragon's Dream.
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
#include "noise.hlsli"

cbuffer Board : register(b0, space3)
{
    Rig rig;
    // Melee row z, ranged row z (both sides, ±), a row's half depth and half width.
    float4 lanes;
    // Half the surface's width and depth; zw unused.
    float4 extent;
    // Per row (Weathers.ROWS): its weather's code (0 none), how far it has faded in, its age in
    // seconds and the row's z.
    float4 weather[4];
};

// The weathers' codes (Weather.code).
static const float FROST = 1.0;
static const float FOG = 2.0;
static const float RAIN = 3.0;
static const float STORM = 4.0;
static const float CATACLYSM = 5.0;
static const float DRAGONS_DREAM = 6.0;
static const float BLOOD_MOON = 7.0;
// How long ice takes to creep over a frosted row.
static const float ICE_CREEP = 2.5;

// The height of the rings rain makes at `p` at `time`, and its slope (xy): one ring at a time in
// each cell of a grid, spreading and fading, at a place drawn per cell and round.
float3 ripples(float2 p, float time)
{
    float2 cell = floor(p * 2.5);
    float3 rings = float3(0.0, 0.0, 0.0);
    for (int i = 0; i < 2; i++)
    {
        float offset = hash(cell + i * 7.1);
        float round_ = floor(time * 1.4 + offset);
        float t = frac(time * 1.4 + offset);
        float2 centre = (cell + 0.2 + 0.6 * float2(hash(cell + round_ * 1.3 + i), hash(cell + round_ * 2.9 + i))) / 2.5;
        float2 d = p - centre;
        float r = length(d);
        float wave = r - t * 0.25;
        float envelope = exp(-wave * wave * 2500.0) * (1.0 - t);
        float slope = -2.0 * wave * 2500.0 * envelope * 0.006;
        rings.x += envelope * 0.006;
        rings.yz += r > 1e-4 ? d / r * slope : float2(0.0, 0.0);
    }
    return rings;
}

float4 main(float3 world : TEXCOORD0) : SV_Target0
{
    float2 p = world.xz;
    float grain = sin(p.x * 3.1 + sin(p.y * 0.7) * 2.0) * 0.5 + 0.5;
    float3 base = lerp(float3(0.33, 0.24, 0.15), float3(0.42, 0.31, 0.19), grain);
    float z = abs(p.y);
    float inRowX = step(abs(p.x), lanes.w);
    float rows = (step(abs(z - lanes.x), lanes.z) + step(abs(z - lanes.y), lanes.z)) * inRowX;
    float3 colour = lerp(base, base * 0.62, saturate(rows));
    colour = lerp(colour, float3(0.62, 0.48, 0.26), step(z, 0.02) * inRowX);
    colour *= p.y > 0.0 ? 1.04 : 0.96;
    float3 normal = float3(0.0, 1.0, 0.0);
    float shine = 0.0;
    float3 glow = float3(0.0, 0.0, 0.0);
    for (int i = 0; i < 4; i++)
    {
        float code = weather[i].x;
        if (code < 0.5)
        {
            continue;
        }
        float age = weather[i].z;
        float across = 1.0 - smoothstep(lanes.w - 0.1, lanes.w + 0.15, abs(p.x));
        float along = 1.0 - smoothstep(lanes.z - 0.05, lanes.z + 0.12, abs(p.y - weather[i].w));
        float m = across * along * weather[i].y;
        if (m <= 0.0)
        {
            continue;
        }
        float n = noise(p * 4.0) * 0.6 + noise(p * 13.0) * 0.4;
        if (code < FROST + 0.5)
        {
            float ice = m * smoothstep(n - 0.05, n + 0.05, saturate(age / ICE_CREEP) * 0.85);
            colour = lerp(colour, float3(0.62, 0.72, 0.82) * (0.85 + 0.3 * noise(p * 31.0)), ice * 0.65);
            shine = max(shine, 0.5 * ice);
        }
        else if (code < FOG + 0.5)
        {
            colour = lerp(colour, colour * 0.82 + 0.04, m * 0.5);
        }
        else if (code < STORM + 0.5)
        {
            colour = lerp(colour, colour * 0.55, m);
            shine = max(shine, 0.65 * m);
            float3 ring = ripples(p, rig.eye.w);
            normal = normalize(normal + float3(-ring.y, 0.0, -ring.z) * m);
        }
        else if (code < CATACLYSM + 0.5)
        {
            colour = lerp(colour, float3(0.22, 0.08, 0.05), m * 0.45);
            float vein = noise(p * 2.2) * 0.7 + noise(p * 7.0) * 0.3;
            float crack = smoothstep(0.485, 0.5, vein) * (1.0 - smoothstep(0.5, 0.515, vein));
            glow += float3(0.9, 0.18, 0.04) * crack * m * (0.6 + 0.4 * sin(rig.eye.w * 2.0 + p.x));
        }
        else if (code < DRAGONS_DREAM + 0.5)
        {
            colour = lerp(colour, float3(0.2, 0.34, 0.12), m * 0.35);
        }
        else
        {
            // Blood Moon (ADR 0111): the ground stained dark red, pulsing faintly with the moon
            colour = lerp(colour, float3(0.24, 0.03, 0.04), m * 0.5);
            glow += float3(0.45, 0.02, 0.04) * m * 0.25 * (0.8 + 0.2 * sin(rig.eye.w * 0.7));
        }
    }
    float2 towardsEdge = abs(p) / extent.xy;
    float vignette = 1.0 - 0.35 * saturate(max(towardsEdge.x, towardsEdge.y) - 0.7) / 0.3;
    float3 v = normalize(rig.eye.xyz - world);
    float3 lit = shade(rig, colour, world, normal, v, keyLight(rig, world), shine) + glow;
    return float4(max(lit * vignette, 0.0), 1.0);
}
