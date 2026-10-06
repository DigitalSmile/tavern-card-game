// A particle as the GPU keeps it (ADR 0061), 80 bytes: Particle.put writes it from Java in this
// order.

struct Particle
{
    // xyz: world space; w: age in seconds.
    float4 positionAge;
    // xyz: units a second; w: life in seconds, 0 for an empty slot.
    float4 velocityLife;
    // rgb: its light, HDR and premultiplied; w: a side of its quad, in world units.
    float4 colourSize;
    // x: the size's growth by the end; y: drag a second; z: gravity; w: opacity.
    float4 motion;
    // x: how far its quad is drawn out along its motion, in seconds of it (ADR 0069); yzw unused.
    float4 shape;
};
