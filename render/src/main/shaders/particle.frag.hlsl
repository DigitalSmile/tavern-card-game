// A particle (ADR 0061): a soft round spot of its light, premultiplied for the "over" blend, so an
// opacity of 0 adds light alone and more covers what is behind it. Drawn into the HDR scene,
// tested against its depth without writing it.

struct Input
{
    float2 corner : TEXCOORD0;
    float4 light : TEXCOORD1;
};

float4 main(Input input) : SV_Target0
{
    float r = length(input.corner);
    float spot = 1.0 - smoothstep(0.0, 1.0, r);
    spot *= spot;
    return float4(input.light.rgb * spot, input.light.a * spot);
}
