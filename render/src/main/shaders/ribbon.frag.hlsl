// A ribbon (ADR 0064): soft across, with a white-hot core, brightest at its head; premultiplied with
// alpha 0, so the "over" blend adds it to the HDR scene, where it blooms.

struct Input
{
    float4 light : TEXCOORD0;
    float2 uv : TEXCOORD1;
};

float4 main(Input input) : SV_Target0
{
    float across = 1.0 - abs(input.uv.y);
    float soft = across * across;
    float core = pow(across, 8.0);
    float peak = max(input.light.r, max(input.light.g, input.light.b));
    float3 colour = input.light.rgb * soft + float3(1.0, 1.0, 1.0) * core * peak * 0.5;
    return float4(colour, 0.0);
}
