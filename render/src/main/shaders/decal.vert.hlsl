// The marks on the table (ADR 0064; design system 5, `decal`): one quad per mark lying on the play
// surface, just over it, turned by its angle; six vertices made from the vertex id.
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1), and a vertex input's
// location is its TEXCOORD index.

cbuffer Frame : register(b0, space1)
{
    row_major float4x4 viewProjection;
};

struct Input
{
    // Per instance (DecalMark): x, z, half its size, its angle; its kind, opacity, age and seed.
    [[vk::location(0)]] float4 place : TEXCOORD0;
    [[vk::location(1)]] float4 mark : TEXCOORD1;
};

struct Output
{
    float2 local : TEXCOORD0;
    nointerpolation float4 mark : TEXCOORD1;
    float4 position : SV_Position;
};

static const float2 CORNERS[6] = {
    float2(-1.0, -1.0), float2(1.0, -1.0), float2(1.0, 1.0),
    float2(-1.0, -1.0), float2(1.0, 1.0), float2(-1.0, 1.0)
};

// Over the play surface, under a card lying on it.
static const float HEIGHT = 0.002;

Output main(Input input, uint vertex : SV_VertexID)
{
    float2 corner = CORNERS[vertex];
    float c = cos(input.place.w);
    float s = sin(input.place.w);
    float2 turned = float2(corner.x * c - corner.y * s, corner.x * s + corner.y * c) * input.place.z;
    Output output;
    output.local = corner;
    output.mark = input.mark;
    output.position = mul(viewProjection, float4(input.place.x + turned.x, HEIGHT, input.place.y + turned.y, 1.0));
    return output;
}
