// A board's rail (ADR 0117): RailMesh's boxes, transformed by one matrix, with the frame of their
// surface (normal, tangent, bitangent) and their u and v in world units.
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1), and a vertex input's
// location is its TEXCOORD index.

cbuffer Frame : register(b0, space1)
{
    // World space to clip space.
    row_major float4x4 viewProjection;
};

struct Input
{
    [[vk::location(0)]] float3 position : TEXCOORD0;
    [[vk::location(1)]] float3 normal : TEXCOORD1;
    [[vk::location(2)]] float3 tangent : TEXCOORD2;
    [[vk::location(3)]] float3 bitangent : TEXCOORD3;
    [[vk::location(4)]] float2 uv : TEXCOORD4;
};

struct Output
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 tangent : TEXCOORD2;
    float3 bitangent : TEXCOORD3;
    float2 uv : TEXCOORD4;
    float4 position : SV_Position;
};

Output main(Input input)
{
    Output output;
    output.world = input.position;
    output.normal = input.normal;
    output.tangent = input.tangent;
    output.bitangent = input.bitangent;
    output.uv = input.uv;
    output.position = mul(viewProjection, float4(input.position, 1.0));
    return output;
}
