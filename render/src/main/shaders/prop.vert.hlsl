// The blockout board's frame (ADR 0052): flat-coloured boxes from BlockoutMesh, transformed by one
// matrix: the camera's for the scene, the key light's for the shadow pass.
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
    [[vk::location(2)]] float3 colour : TEXCOORD2;
};

struct Output
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 colour : TEXCOORD2;
    float4 position : SV_Position;
};

Output main(Input input)
{
    Output output;
    output.world = input.position;
    output.normal = input.normal;
    output.colour = input.colour;
    output.position = mul(viewProjection, float4(input.position, 1.0));
    return output;
}
