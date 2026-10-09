// The menus' painted backdrop (ADR 0130; the backdrop plan, "a canvas3d backdrop"): one
// full-screen pass over the canvas, drawn from the picture shown now and the one fading in, each
// with its mask (ADR 0129: red the flames, green the firelight; ADR 0131: blue the big fires' share
// of it). Everything is a function of the canvas's seconds, so there is no clip and no loop seam.
//
// - The picture covers the canvas: a narrower one keeps its right edge (the fire and the table are
//   at the right), a wider one its bottom; it drifts, zooming in slowly round its right half.
// - Flames lean and lick: the picture is read a little aside and from below where it is flame, and
//   their cores brighten and pulse.
// - The firelight flickers: candles breathe quick and shallow, hearths and campfires slower and
//   deeper (ADR 0131), with a warm halo.
// - Embers rise from where the fire is strongest, and on Medium and High motes drift in its light:
//   procedural sparks, one per cell of a grid that rises with them, lit by the mask where they rose.
// - A faint haze drifts over all of it; the corners darken (the menu panel reads over the middle).
// - Under reduced motion (ADR 0131) the time stands still and no embers or motes are drawn: a still.
//
// The scene is display-referred as the board is (post_final): the pictures are read as stored.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#include "noise.hlsli"

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

COMBINED Texture2D<float4> pictureA : register(t0, space2);
COMBINED SamplerState pictureASampler : register(s0, space2);
COMBINED Texture2D<float4> maskA : register(t1, space2);
COMBINED SamplerState maskASampler : register(s1, space2);
COMBINED Texture2D<float4> pictureB : register(t2, space2);
COMBINED SamplerState pictureBSampler : register(s2, space2);
COMBINED Texture2D<float4> maskB : register(t3, space2);
COMBINED SamplerState maskBSampler : register(s3, space2);

cbuffer Backdrop : register(b0, space3)
{
    // x: the canvas's width over its height; y: seconds; z: how far B has faded in, 0..1;
    // w: the fade from black as the backdrop first shows, 0..1.
    float4 frame;
    // x, y: A's and B's zoom, from 1; z, w: their drift's direction, -1 or 1.
    float4 drift;
    // x, y: A's and B's width over height; z: 1 when motes drift (Medium and High); w: 1 for a still
    // (reduced motion): no embers, no motes.
    float4 options;
};

static const float3 EMBER = float3(1.7, 0.62, 0.16);
static const float3 MOTE = float3(0.55, 0.45, 0.32);
static const float3 HALO = float3(0.38, 0.18, 0.05);
// How much the whole picture is dimmed under the menu, and the vignette's corners.
static const float DIM = 0.84;
static const float CORNER = 0.5;

// Cover: a narrower canvas keeps the picture's right edge, a wider one its bottom edge.
float2 cover(float2 uv, float aspect, float pictureAspect)
{
    float k = aspect / pictureAspect;
    return k < 1.0 ? float2(1.0 - (1.0 - uv.x) * k, uv.y) : float2(uv.x, 1.0 - (1.0 - uv.y) / k);
}

// The drift: a slow zoom round a point right of the middle, sliding a little to one side.
float2 drifted(float2 p, float zoom, float side)
{
    float2 focus = float2(0.64 + 0.06 * side * (zoom - 1.0) * 10.0, 0.56);
    return focus + (p - focus) / zoom;
}

// Rising sparks: one per cell of a `grid` over the picture, each rising through its cell over its
// life and swaying, lit by `heat` of the mask where it rose (its cell's bottom). `size` is its
// radius over the picture's height.
float3 sparks(float2 p, float t, float pictureAspect, Texture2D<float4> mask, SamplerState maskSampler,
              float2 grid, float rate, float size, float seed, float from, float to, float3 colour)
{
    float2 q = p * grid;
    float2 cell = floor(q);
    float2 f = q - cell;
    float h = hash(cell + seed);
    float life = frac(t * rate * (0.6 + 0.8 * hash(cell + seed + 7.0)) + h * 13.0);
    float2 pos = float2(0.2 + 0.6 * hash(cell + seed + 3.0) + 0.18 * sin(t * 1.9 + h * 40.0) * life, 1.0 - life);
    float2 d = (f - pos) / grid;
    d.x *= pictureAspect;
    float dot2 = dot(d, d) / (size * size);
    float2 origin = (cell + float2(pos.x, 1.0)) / grid;
    float heat = smoothstep(from, to, mask.SampleLevel(maskSampler, origin, 0.0).g);
    float fade = smoothstep(0.0, 0.15, life) * (1.0 - life) * step(0.35, h);
    return colour * exp(-dot2) * heat * fade;
}

// One picture at `p`, moving: its flames, its light, its embers and motes.
float3 backdrop(float2 p, float t, float pictureAspect, Texture2D<float4> picture, SamplerState pictureSampler,
                Texture2D<float4> mask, SamplerState maskSampler, float seed)
{
    float4 m = mask.SampleLevel(maskSampler, p, 0.0);
    float flame = m.r;
    float light = m.g;
    float hearth = m.b;
    // A flame leans and licks: read a little aside, and from below, as far as it is flame.
    float2 sway = float2(noise(float2(p.y * 90.0 + t * 1.7, p.x * 40.0 + seed)) - 0.5,
                         0.6 * (noise(float2(p.x * 70.0 + seed, t * 2.3 + p.y * 50.0)) - 0.5) + 0.25);
    float3 colour = picture.Sample(pictureSampler, p + sway * float2(0.0035, 0.0045) * flame).rgb;
    // Candles breathe quick and shallow, big fires slower and deeper; the cores pulse brighter.
    float candles = 0.05 * sin(t * 7.3 + seed) + 0.035 * sin(t * 13.1 + 1.7 + seed)
            + 0.09 * (noise(float2(t * 2.1, seed)) - 0.5);
    float fires = 0.06 * sin(t * 3.9 + 0.8 + seed) + 0.025 * sin(t * 9.4 + seed)
            + 0.16 * (noise(float2(t * 1.3, seed + 11.0)) - 0.5);
    float flicker = lerp(candles, fires, hearth);
    float core = 0.7 + 0.3 * noise(float2(t * 4.7, p.x * 30.0 + seed));
    colour *= 1.0 + light * flicker + flame * 0.3 * core;
    colour += float3(1.0, 0.6, 0.25) * flame * 0.1 * core;
    colour += HALO * light * light * (0.2 + flicker);
    // A faint haze drifting across.
    colour *= 1.0 + 0.05 * (noise(p * float2(3.0, 7.0) + float2(t * 0.035, t * 0.01) + seed) - 0.5);
    if (options.w > 0.5)
    {
        return colour;
    }
    colour += sparks(p, t, pictureAspect, mask, maskSampler, float2(70.0, 8.0), 0.28, 0.0026, seed, 0.3, 0.75, EMBER);
    colour += sparks(p, t, pictureAspect, mask, maskSampler, float2(120.0, 14.0), 0.42, 0.0017, seed + 19.0, 0.4,
                     0.85, EMBER);
    if (options.z > 0.5)
    {
        colour += sparks(p, t * 0.25, pictureAspect, mask, maskSampler, float2(46.0, 26.0), 0.05, 0.0016, seed + 41.0,
                         0.06, 0.4, MOTE * 0.35);
    }
    return colour;
}

float4 main(float2 uv : TEXCOORD0) : SV_Target0
{
    float t = frame.y;
    float2 pa = drifted(cover(uv, frame.x, options.x), drift.x, drift.z);
    float3 colour = backdrop(pa, t, options.x, pictureA, pictureASampler, maskA, maskASampler, 0.0);
    if (frame.z > 0.0)
    {
        float2 pb = drifted(cover(uv, frame.x, options.y), drift.y, drift.w);
        float3 next = backdrop(pb, t, options.y, pictureB, pictureBSampler, maskB, maskBSampler, 57.0);
        colour = lerp(colour, next, smoothstep(0.0, 1.0, frame.z));
    }
    float2 centre = (uv - 0.5) * float2(frame.x / 1.6, 1.0);
    float vignette = lerp(CORNER, 1.0, smoothstep(0.95, 0.3, length(centre)));
    return float4(colour * DIM * vignette * frame.w, 1.0);
}
