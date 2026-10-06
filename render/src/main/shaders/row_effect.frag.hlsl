// A layer of a row's weather volume (ADR 0069; design system 5, `row_effect`: "row volume: layered
// noise, tint, light"), premultiplied "over" the scene: drifting noise in its haze, thinning to
// nothing at the quad's edges, as dense as its weather's density over the layers, brighter by its
// glow (a gas, a red sky) and by a lightning flash or a strike.

#include "noise.hlsli"

struct Input
{
    float2 local : TEXCOORD0;
    float2 world : TEXCOORD1;
    nointerpolation float4 shape : TEXCOORD2;
    nointerpolation float4 haze : TEXCOORD3;
    nointerpolation float4 extra : TEXCOORD4;
};

// RowVolume.LAYERS, and fog's code (Weather.code), which billows larger.
static const float LAYERS = 3.0;
static const float FOG = 2.0;

float4 main(Input input) : SV_Target0
{
    float layer = input.shape.x;
    float amount = input.shape.z;
    float age = input.shape.w;
    float edge = (1.0 - smoothstep(0.55, 1.0, abs(input.local.x))) * (1.0 - smoothstep(0.3, 1.0, abs(input.local.y)));
    float scale = abs(input.shape.y - FOG) < 0.5 ? 1.1 : 1.9;
    float2 drift = float2(0.07, 0.025) * age * (1.0 + 0.5 * layer);
    float n = noise(input.world * scale + drift + layer * 7.3) * 0.65
            + noise(input.world * scale * 2.7 - drift * 1.7 + layer * 3.1) * 0.35;
    float body = smoothstep(0.2, 0.85, n);
    float alpha = saturate(input.haze.w * body * edge * amount * 1.6 / LAYERS);
    float3 colour = input.haze.rgb * (1.0 + 1.5 * input.extra.x) * (1.0 + 2.0 * input.extra.y);
    return float4(colour * alpha, alpha);
}
