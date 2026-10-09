// A board's ground plate (ADR 0117; board-art.md 4): one half of the table, a quad 14.4 wide and
// 8.04 deep from the centre line, its six corners made from the vertex id. The near half runs
// towards +z; the far half is the same quad turned 180° about the origin (GroundMapping).
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1).

cbuffer Frame : register(b0, space1)
{
    // World space to clip space.
    row_major float4x4 viewProjection;
    // x: 1 for the near half, -1 for the far; y: the plate's width; z: its depth; w unused.
    float4 plate;
};

struct Output
{
    float3 world : TEXCOORD0;
    float2 uv : TEXCOORD1;
    nointerpolation float side : TEXCOORD2;
    float4 position : SV_Position;
};

// The corners in the plate's u (right) and v (down, from the centre line).
static const float2 CORNERS[6] = {
    float2(0.0, 0.0), float2(1.0, 0.0), float2(1.0, 1.0),
    float2(0.0, 0.0), float2(1.0, 1.0), float2(0.0, 1.0)
};

Output main(uint id : SV_VertexID)
{
    float2 uv = CORNERS[id % 6];
    float side = plate.x;
    float3 world = float3(side * (uv.x - 0.5) * plate.y, 0.0, side * uv.y * plate.z);
    Output output;
    output.world = world;
    output.uv = uv;
    output.side = side;
    output.position = mul(viewProjection, float4(world, 1.0));
    return output;
}
