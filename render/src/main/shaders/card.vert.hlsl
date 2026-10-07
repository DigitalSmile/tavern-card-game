// The instanced card (plan section 6, "Cards"; ADR 0038): one rounded thin box, drawn once per card
// with the card's model matrix and look from a per-instance vertex buffer.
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
    // Per vertex: CardMesh.
    [[vk::location(0)]] float3 position : TEXCOORD0;
    [[vk::location(1)]] float3 normal : TEXCOORD1;
    // u, v over the face from its top left; face 1 front, -1 back, 0 rim.
    [[vk::location(2)]] float3 surface : TEXCOORD2;
    // Per instance: CardInstance. The model matrix's first three rows.
    [[vk::location(3)]] float4 model0 : TEXCOORD3;
    [[vk::location(4)]] float4 model1 : TEXCOORD4;
    [[vk::location(5)]] float4 model2 : TEXCOORD5;
    // Tint rgb; w is 1 for a gold frame.
    [[vk::location(6)]] float4 tint : TEXCOORD6;
    // Hover, selected, mark, pattern seed.
    [[vk::location(7)]] float4 params : TEXCOORD7;
    // The face texture array's layers of the front and the back, -1 for none (ADR 0049); zw: the
    // packed power and armor (ADR 0053).
    [[vk::location(8)]] float4 faces : TEXCOORD8;
    // The effects on its surface (CardSurface, ADR 0063): the light (rgb) and the flash; the
    // dissolve, the sweep (negative for none) and the glow.
    [[vk::location(9)]] float4 fxLight : TEXCOORD9;
    [[vk::location(10)]] float4 fxShape : TEXCOORD10;
    // The moving art (ADR 0072): the overlay's layer, the video's slot (-1 for none) and how far
    // it has faded in; w is 1 for a premium card, whose border is foil (ADR 0073).
    [[vk::location(11)]] float4 premium : TEXCOORD11;
};

struct Output
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 surface : TEXCOORD2;
    // Per card, not interpolated: the packed numbers in `faces` must arrive exact (ADR 0053).
    nointerpolation float4 tint : TEXCOORD3;
    nointerpolation float4 params : TEXCOORD4;
    nointerpolation float4 faces : TEXCOORD5;
    nointerpolation float4 fxLight : TEXCOORD6;
    nointerpolation float4 fxShape : TEXCOORD7;
    nointerpolation float4 premium : TEXCOORD8;
    float4 position : SV_Position;
};

Output main(Input input)
{
    float4 local = float4(input.position, 1.0);
    float3 world = float3(dot(input.model0, local), dot(input.model1, local), dot(input.model2, local));
    // The model matrix is rigid, so its rotation turns normals too.
    float3 normal = float3(dot(input.model0.xyz, input.normal), dot(input.model1.xyz, input.normal),
                           dot(input.model2.xyz, input.normal));
    Output output;
    output.world = world;
    output.normal = normal;
    output.surface = input.surface;
    output.tint = input.tint;
    output.params = input.params;
    output.faces = input.faces;
    output.fxLight = input.fxLight;
    output.fxShape = input.fxShape;
    output.premium = input.premium;
    output.position = mul(viewProjection, float4(world, 1.0));
    return output;
}
