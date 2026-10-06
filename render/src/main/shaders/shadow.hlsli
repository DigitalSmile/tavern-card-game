// The key light's shadow (ADR 0052), for a fragment shader that declares `shadowMap` (the depth of
// the shadow pass) and `shadowSampler` (a comparison sampler, less or equal) and includes
// lighting.hlsli first: 3 × 3 percentage-closer filtering of the hardware comparison.

// How much of the key light reaches `world`: 1 in the light, down to 1 - strength in full shadow,
// 1 outside the shadow map.
float keyLight(Rig rig, float3 world)
{
    float4 clip = mul(rig.lightViewProjection, float4(world, 1.0));
    float3 ndc = clip.xyz / clip.w;
    float2 uv = float2(ndc.x * 0.5 + 0.5, 0.5 - ndc.y * 0.5);
    if (any(uv < 0.0) || any(uv > 1.0) || ndc.z > 1.0)
    {
        return 1.0;
    }
    float depth = ndc.z - rig.shadow.y;
    float sum = 0.0;
    [unroll]
    for (int y = -1; y <= 1; y++)
    {
        [unroll]
        for (int x = -1; x <= 1; x++)
        {
            sum += shadowMap.SampleCmpLevelZero(shadowSampler, uv + float2(x, y) * rig.shadow.x, depth);
        }
    }
    return lerp(1.0 - rig.shadow.z, 1.0, sum / 9.0);
}
