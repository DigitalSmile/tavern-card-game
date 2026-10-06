// The effects' ribbons (ADR 0064; design system 5, `ribbon`): strips built on the CPU facing the eye
// (RibbonStrip), drawn as they are.
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1), and a vertex input's
// location is its TEXCOORD index.

cbuffer Frame : register(b0, space1)
{
    row_major float4x4 viewProjection;
};

struct Input
{
    [[vk::location(0)]] float3 position : TEXCOORD0;
    // Premultiplied light; alpha 0, so it adds.
    [[vk::location(1)]] float4 light : TEXCOORD1;
    // u along from the tail 0 to the head 1, v across from -1 to 1.
    [[vk::location(2)]] float2 uv : TEXCOORD2;
};

struct Output
{
    float4 light : TEXCOORD0;
    float2 uv : TEXCOORD1;
    float4 position : SV_Position;
};

Output main(Input input)
{
    Output output;
    output.light = input.light;
    output.uv = input.uv;
    output.position = mul(viewProjection, float4(input.position, 1.0));
    return output;
}
