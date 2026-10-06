// A card in the shadow pass (ADR 0063): writes depth alone, as depth.frag does, but leaves out the
// part of the card a dissolve has burned away (design system 5, "shadow_depth honors dissolve
// cutout"). Its input is card.vert's output.

struct Input
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 surface : TEXCOORD2;
    nointerpolation float4 tint : TEXCOORD3;
    nointerpolation float4 params : TEXCOORD4;
    nointerpolation float4 faces : TEXCOORD5;
    nointerpolation float4 fxLight : TEXCOORD6;
    nointerpolation float4 fxShape : TEXCOORD7;
};

// The card's width over its height (CardMesh.WIDTH).
static const float ASPECT = 0.697;

// How far `p` (card units, from the top left) is from the face's nearest edge.
float edgeDistance(float2 p)
{
    return min(min(p.x, ASPECT - p.x), min(p.y, 1.0 - p.y));
}

#include "dissolve.hlsli"

void main(Input input)
{
    float dissolve = input.fxShape.x;
    if (dissolve > 0.0 && burned(burnOrder(input.surface.xy, input.params.w), dissolve))
    {
        discard;
    }
}
