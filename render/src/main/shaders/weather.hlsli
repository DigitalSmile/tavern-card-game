// The rows' weather on the ground (ADR 0069; design system 6.4, "ground blend mask"), shared by the
// blockout's play surface (board.frag) and a board's ground plate (ground.frag, ADR 0117). Include
// lighting.hlsli and noise.hlsli first.
//
// Ice creeps over the ground under frost; it is damp under fog; wet, darker and glossy with rings
// spreading under rain and storm; scorched with glowing cracks under a cataclysm; tinged green under a
// Dragon's Dream; stained red under a Blood Moon.

// The weathers' codes (Weather.code).
static const float FROST = 1.0;
static const float FOG = 2.0;
static const float RAIN = 3.0;
static const float STORM = 4.0;
static const float CATACLYSM = 5.0;
static const float DRAGONS_DREAM = 6.0;
static const float BLOOD_MOON = 7.0;
// How long ice takes to creep over a frosted row.
static const float ICE_CREEP = 2.5;

// What the weather made of a point of the ground: its colour, its normal, its glint and its glow.
struct Ground
{
    float3 colour;
    float3 normal;
    float shine;
    float3 glow;
};

// The height of the rings rain makes at `p` at `time`, and its slope (xy): one ring at a time in
// each cell of a grid, spreading and fading, at a place drawn per cell and round.
float3 ripples(float2 p, float time)
{
    float2 cell = floor(p * 2.5);
    float3 rings = float3(0.0, 0.0, 0.0);
    for (int i = 0; i < 2; i++)
    {
        float offset = hash(cell + i * 7.1);
        float round_ = floor(time * 1.4 + offset);
        float t = frac(time * 1.4 + offset);
        float2 centre = (cell + 0.2 + 0.6 * float2(hash(cell + round_ * 1.3 + i), hash(cell + round_ * 2.9 + i))) / 2.5;
        float2 d = p - centre;
        float r = length(d);
        float wave = r - t * 0.25;
        float envelope = exp(-wave * wave * 2500.0) * (1.0 - t);
        float slope = -2.0 * wave * 2500.0 * envelope * 0.006;
        rings.x += envelope * 0.006;
        rings.yz += r > 1e-4 ? d / r * slope : float2(0.0, 0.0);
    }
    return rings;
}

// `ground` at the table's point `p` (x, z) under the rows' `weather` (per row: its code, how far it
// has faded in, its age in seconds and the row's z), with `lanes` (melee z, ranged z, a row's half
// depth and half width) at `time` seconds.
Ground weathered(Ground ground, float2 p, float4 lanes, float4 weather[4], float time)
{
    for (int i = 0; i < 4; i++)
    {
        float code = weather[i].x;
        if (code < 0.5)
        {
            continue;
        }
        float age = weather[i].z;
        float across = 1.0 - smoothstep(lanes.w - 0.1, lanes.w + 0.15, abs(p.x));
        float along = 1.0 - smoothstep(lanes.z - 0.05, lanes.z + 0.12, abs(p.y - weather[i].w));
        float m = across * along * weather[i].y;
        if (m <= 0.0)
        {
            continue;
        }
        float n = noise(p * 4.0) * 0.6 + noise(p * 13.0) * 0.4;
        if (code < FROST + 0.5)
        {
            float ice = m * smoothstep(n - 0.05, n + 0.05, saturate(age / ICE_CREEP) * 0.85);
            ground.colour = lerp(ground.colour, float3(0.62, 0.72, 0.82) * (0.85 + 0.3 * noise(p * 31.0)), ice * 0.65);
            ground.shine = max(ground.shine, 0.5 * ice);
        }
        else if (code < FOG + 0.5)
        {
            ground.colour = lerp(ground.colour, ground.colour * 0.82 + 0.04, m * 0.5);
        }
        else if (code < STORM + 0.5)
        {
            ground.colour = lerp(ground.colour, ground.colour * 0.55, m);
            ground.shine = max(ground.shine, 0.65 * m);
            float3 ring = ripples(p, time);
            ground.normal = normalize(ground.normal + float3(-ring.y, 0.0, -ring.z) * m);
        }
        else if (code < CATACLYSM + 0.5)
        {
            ground.colour = lerp(ground.colour, float3(0.22, 0.08, 0.05), m * 0.45);
            float vein = noise(p * 2.2) * 0.7 + noise(p * 7.0) * 0.3;
            float crack = smoothstep(0.485, 0.5, vein) * (1.0 - smoothstep(0.5, 0.515, vein));
            ground.glow += float3(0.9, 0.18, 0.04) * crack * m * (0.6 + 0.4 * sin(time * 2.0 + p.x));
        }
        else if (code < DRAGONS_DREAM + 0.5)
        {
            ground.colour = lerp(ground.colour, float3(0.2, 0.34, 0.12), m * 0.35);
        }
        else
        {
            // Blood Moon (ADR 0111): the ground stained dark red, pulsing faintly with the moon
            ground.colour = lerp(ground.colour, float3(0.24, 0.03, 0.04), m * 0.5);
            ground.glow += float3(0.45, 0.02, 0.04) * m * 0.25 * (0.8 + 0.2 * sin(time * 0.7));
        }
    }
    return ground;
}
