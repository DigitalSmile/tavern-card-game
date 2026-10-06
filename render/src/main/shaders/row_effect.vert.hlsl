// A row's weather volume (ADR 0069; design system 5, `row_effect`): each instance one of its layers,
// a quad over the row at a height its weather and layer give; six vertices made from the vertex id.
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1), and a vertex input's
// location is its TEXCOORD index.

cbuffer Frame : register(b0, space1)
{
    row_major float4x4 viewProjection;
};

struct Input
{
    // Per instance (RowVolume): x, z, half its width and depth; its layer, weather code, amount
    // and age; its haze and density; its glow and flash.
    [[vk::location(0)]] float4 place : TEXCOORD0;
    [[vk::location(1)]] float4 shape : TEXCOORD1;
    [[vk::location(2)]] float4 haze : TEXCOORD2;
    [[vk::location(3)]] float4 extra : TEXCOORD3;
};

struct Output
{
    float2 local : TEXCOORD0;
    float2 world : TEXCOORD1;
    nointerpolation float4 shape : TEXCOORD2;
    nointerpolation float4 haze : TEXCOORD3;
    nointerpolation float4 extra : TEXCOORD4;
    float4 position : SV_Position;
};

static const float2 CORNERS[6] = {
    float2(-1.0, -1.0), float2(1.0, -1.0), float2(1.0, 1.0),
    float2(-1.0, -1.0), float2(1.0, 1.0), float2(-1.0, 1.0)
};

// The layers' heights per weather (Weather.code 1 to 6): frost a low mist, fog thick and high,
// rain and storm a haze up into the falling rain, a cataclysm's red air, a Dragon's Dream's gas.
static const float3 HEIGHTS[6] = {
    float3(0.04, 0.1, 0.18),
    float3(0.08, 0.25, 0.45),
    float3(0.2, 0.5, 0.85),
    float3(0.2, 0.55, 0.95),
    float3(0.1, 0.35, 0.7),
    float3(0.05, 0.18, 0.35)
};

Output main(Input input, uint vertex : SV_VertexID)
{
    float2 corner = CORNERS[vertex];
    int code = clamp((int) round(input.shape.y), 1, 6) - 1;
    int layer = clamp((int) round(input.shape.x), 0, 2);
    float height = HEIGHTS[code][layer];
    float2 world = input.place.xy + corner * input.place.zw;
    Output output;
    output.local = corner;
    output.world = world;
    output.shape = input.shape;
    output.haze = input.haze;
    output.extra = input.extra;
    output.position = mul(viewProjection, float4(world.x, height, world.y, 1.0));
    return output;
}
