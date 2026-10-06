// The particles' quads (ADR 0061; design system 5, `particle_draw`): one instance per slot of the
// particle buffer, six vertices each, facing the camera. An empty slot's quad is outside clip space.
// It is born at full light, as a burst is, and fades out over its life; it grows by its growth. A
// stretched one is drawn out along its motion into a streak (ADR 0069).
//
// SDL_GPU's bindings: a vertex shader's storage buffers are (t[n], space0) after its textures, its
// uniform buffers (b[n], space1).

#include "particle.hlsli"

StructuredBuffer<Particle> particles : register(t0, space0);

cbuffer View : register(b0, space1)
{
    row_major float4x4 viewProjection;
    // The camera's right and up, world space, length 1; w unused.
    float4 right;
    float4 up;
};

struct Output
{
    float2 corner : TEXCOORD0;
    float4 light : TEXCOORD1;
    float4 position : SV_Position;
};

// The quad's corners, two triangles counter-clockwise.
static const float2 CORNERS[6] = {
    float2(-1.0, -1.0), float2(1.0, -1.0), float2(1.0, 1.0),
    float2(-1.0, -1.0), float2(1.0, 1.0), float2(-1.0, 1.0)
};

Output main(uint vertex : SV_VertexID, uint instance : SV_InstanceID)
{
    Particle p = particles[instance];
    float2 corner = CORNERS[vertex];
    Output output;
    output.corner = corner;
    if (p.velocityLife.w <= 0.0)
    {
        output.light = float4(0.0, 0.0, 0.0, 0.0);
        output.position = float4(2.0, 2.0, 2.0, 1.0);
        return output;
    }
    float t = saturate(p.positionAge.w / p.velocityLife.w);
    float fade = (1.0 - t) * (1.0 - t);
    float extent = 0.5 * p.colourSize.w * lerp(1.0, p.motion.x, t);
    float3 across = right.xyz;
    float3 along = up.xyz;
    float reach = extent;
    if (p.shape.x > 0.0)
    {
        // A streak (ADR 0069): the quad's long side along the particle's motion as the camera sees it,
        // as long as its travel over `shape.x` seconds, its short side across it.
        float3 v = p.velocityLife.xyz;
        float3 seen = v - dot(v, cross(right.xyz, up.xyz)) * cross(right.xyz, up.xyz);
        if (dot(seen, seen) > 1e-6)
        {
            along = normalize(seen);
            across = normalize(cross(along, cross(right.xyz, up.xyz)));
            reach = max(extent, 0.5 * length(seen) * p.shape.x);
        }
    }
    float3 world = p.positionAge.xyz + across * corner.x * extent + along * corner.y * reach;
    output.light = float4(p.colourSize.rgb * fade, p.motion.w * fade);
    output.position = mul(viewProjection, float4(world, 1.0));
    return output;
}
