// The play surface of the Spike A blockout (ADR 0038): one quad in the xz plane, its six corners
// made from the vertex id, so the pipeline reads no vertex buffer.

cbuffer Frame : register(b0, space1)
{
    // World space to clip space.
    row_major float4x4 viewProjection;
    // Half the surface's width (x) and depth (z); zw unused.
    float4 extent;
};

struct Output
{
    float3 world : TEXCOORD0;
    float4 position : SV_Position;
};

static const float2 CORNERS[6] = {
    float2(-1.0, -1.0), float2(-1.0, 1.0), float2(1.0, 1.0),
    float2(-1.0, -1.0), float2(1.0, 1.0), float2(1.0, -1.0)
};

Output main(uint id : SV_VertexID)
{
    float2 corner = CORNERS[id % 6] * extent.xy;
    float3 world = float3(corner.x, 0.0, corner.y);
    Output output;
    output.world = world;
    output.position = mul(viewProjection, float4(world, 1.0));
    return output;
}
