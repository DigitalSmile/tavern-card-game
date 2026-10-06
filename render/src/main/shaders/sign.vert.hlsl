// The board's signs (ADR 0056): the coin, crowns, medallions, row tiles and pile diamonds of
// SignMesh, drawn once per sign with its model matrix and three paints from a per-instance vertex
// buffer (SignProp). The matrix is the camera's for the scene, the key light's for the shadow pass.
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1), and a vertex input's
// location is its TEXCOORD index. Matrices are row_major, so the floats pushed from Java are the
// rows in order.

cbuffer Frame : register(b0, space1)
{
    // World space to clip space.
    row_major float4x4 viewProjection;
};

struct Input
{
    // Per vertex: SignMesh.
    [[vk::location(0)]] float3 position : TEXCOORD0;
    [[vk::location(1)]] float3 normal : TEXCOORD1;
    // Which paint colours the vertex: 0, 1 or 2.
    [[vk::location(2)]] float slot : TEXCOORD2;
    // Per instance: SignProp. The model matrix's first three rows, then the paints, rgb and glow.
    [[vk::location(3)]] float4 model0 : TEXCOORD3;
    [[vk::location(4)]] float4 model1 : TEXCOORD4;
    [[vk::location(5)]] float4 model2 : TEXCOORD5;
    [[vk::location(6)]] float4 paintA : TEXCOORD6;
    [[vk::location(7)]] float4 paintB : TEXCOORD7;
    [[vk::location(8)]] float4 paintC : TEXCOORD8;
};

struct Output
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    nointerpolation float4 paint : TEXCOORD2;
    float4 position : SV_Position;
};

Output main(Input input)
{
    float4 local = float4(input.position, 1.0);
    float3 world = float3(dot(input.model0, local), dot(input.model1, local), dot(input.model2, local));
    // Rotation and a uniform scale: the normal turns with the matrix and is normalised later.
    float3 normal = float3(dot(input.model0.xyz, input.normal), dot(input.model1.xyz, input.normal),
                           dot(input.model2.xyz, input.normal));
    Output output;
    output.world = world;
    output.normal = normal;
    output.paint = input.slot < 0.5 ? input.paintA : (input.slot < 1.5 ? input.paintB : input.paintC);
    output.position = mul(viewProjection, float4(world, 1.0));
    return output;
}
