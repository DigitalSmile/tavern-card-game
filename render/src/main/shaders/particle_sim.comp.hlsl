// The particles' simulation (ADR 0061; design system 5, `particle_sim`): every slot one thread.
// A live particle ages by the step, falls by its gravity, slows by its drag and moves; it bounces
// off the table losing most of its speed; it dies when its age reaches its life.
//
// SDL_GPU's compute bindings: read-write storage buffers are (u[n], space1), uniform buffers
// (b[n], space2).

#include "particle.hlsli"

RWStructuredBuffer<Particle> particles : register(u0, space1);

cbuffer Step : register(b0, space2)
{
    // x: the step in seconds; y: how many slots there are; zw: unused.
    float4 step;
};

// How high over the table a particle rests: over the play surface, under a card's face.
static const float FLOOR = 0.003;
// How much of its speed a bounce keeps, up and along the table.
static const float BOUNCE = 0.25;
static const float SLIDE = 0.6;

[numthreads(64, 1, 1)]
void main(uint3 id : SV_DispatchThreadID)
{
    if (id.x >= (uint) step.y)
    {
        return;
    }
    Particle p = particles[id.x];
    if (p.velocityLife.w <= 0.0)
    {
        return;
    }
    float dt = step.x;
    p.positionAge.w += dt;
    if (p.positionAge.w >= p.velocityLife.w)
    {
        p.velocityLife.w = 0.0;
        particles[id.x] = p;
        return;
    }
    float3 v = p.velocityLife.xyz;
    v.y -= p.motion.z * dt;
    v *= exp(-p.motion.y * dt);
    float3 position = p.positionAge.xyz + v * dt;
    if (position.y < FLOOR && v.y < 0.0)
    {
        position.y = FLOOR;
        v = float3(v.x * SLIDE, -v.y * BOUNCE, v.z * SLIDE);
    }
    p.positionAge.xyz = position;
    p.velocityLife.xyz = v;
    particles[id.x] = p;
}
