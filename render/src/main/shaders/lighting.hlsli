// The light rig (ADR 0052; design system 2.3), shared by the lit fragment shaders: a warm key light,
// a hemisphere fill and a cool rim light, and the effects' point lights (ADR 0064; design system 4,
// "dynamic lights: forward, up to 8"). The struct is the first member of each shader's cbuffer;
// LightRig.put and BoardRenderer write it from Java in this order.

// The point lights the rig holds.
#define POINT_LIGHTS 8

struct Rig
{
    // Towards the key light, world space, length 1; w unused.
    float4 toKey;
    // The key light's colour times its intensity.
    float4 key;
    // The hemisphere fill from above and from below.
    float4 sky;
    float4 ground;
    // Towards the rim light, length 1, and its colour times its intensity.
    float4 toRim;
    float4 rim;
    // The camera, world space; w is the canvas's time in seconds.
    float4 eye;
    // World space to the shadow map's clip space.
    row_major float4x4 lightViewProjection;
    // x: one shadow-map texel in uv; y: depth bias; z: how dark full shadow is (0..1); w unused.
    float4 shadow;
    // x: how many point lights shine; yzw unused.
    float4 points;
    // Each point light: its position (xyz) and reach (w), world units; its colour times its
    // intensity (rgb).
    float4 pointPosition[POINT_LIGHTS];
    float4 pointColour[POINT_LIGHTS];
};

// `albedo` lit by `rig` at the point `world` of a surface with normal `n` (length 1) seen along `v`
// (towards the eye, length 1), `lit` of the key light reaching it (1 out of shadow), with a specular
// glint of `shine`. The point lights fall off with the square of how near they are to their reach.
float3 shade(Rig rig, float3 albedo, float3 world, float3 n, float3 v, float lit, float shine)
{
    float3 points = float3(0.0, 0.0, 0.0);
    int count = (int) rig.points.x;
    [loop]
    for (int i = 0; i < count; i++)
    {
        float3 toLight = rig.pointPosition[i].xyz - world;
        float distance = length(toLight);
        float reach = saturate(1.0 - distance / rig.pointPosition[i].w);
        float3 l = toLight / max(distance, 1e-4);
        float falloff = reach * reach;
        points += rig.pointColour[i].rgb * falloff
                  * (albedo * saturate(dot(n, l)) + shine * pow(saturate(dot(n, normalize(l + v))), 32.0));
    }
    float3 ambient = lerp(rig.ground.rgb, rig.sky.rgb, n.y * 0.5 + 0.5);
    float3 l = rig.toKey.xyz;
    float diffuse = saturate(dot(n, l)) * lit;
    float specular = pow(saturate(dot(n, normalize(l + v))), 48.0) * shine * lit;
    float rim = pow(1.0 - saturate(dot(n, v)), 4.0) * saturate(dot(n, rig.toRim.xyz));
    return albedo * (ambient + rig.key.rgb * diffuse) + rig.key.rgb * specular + rig.rim.rgb * rim + points;
}
