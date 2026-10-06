// Hashed value noise shared by the effects' shaders.

// Value noise, 0..1 (ADR 0063, ADR 0064): where a dissolve burns first, the shape of a scorch.
float hash(float2 p)
{
    return frac(sin(dot(p, float2(127.1, 311.7))) * 43758.5453);
}

float noise(float2 p)
{
    float2 i = floor(p);
    float2 f = frac(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return lerp(lerp(hash(i), hash(i + float2(1.0, 0.0)), u.x), lerp(hash(i + float2(0.0, 1.0)), hash(i + 1.0), u.x),
                u.y);
}
