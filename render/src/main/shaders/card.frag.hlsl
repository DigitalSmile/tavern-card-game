// The card's surface: a procedural frame, art window, power badge and card back, under the composed
// face and back of the face cache where a card has them (ADR 0049: premultiplied texels over the
// procedural albedo), lit by one directional light, with the hover and selection glows and the mark
// rim of a card the player can act on (ADR 0043). Opaque, so premultiplied too.
//
// SDL_GPU's bindings: a fragment shader's textures and samplers are (t[n], space2) and (s[n], space2),
// combined in SPIR-V, and its uniform buffers (b[n], space3).

#ifdef __spirv__
#define COMBINED [[vk::combinedImageSampler]]
#else
#define COMBINED
#endif

// The face cache: one layer per composed face or back, with mips (FaceImage).
COMBINED Texture2DArray<float4> faces : register(t0, space2);
COMBINED SamplerState faceSampler : register(s0, space2);

cbuffer Light : register(b0, space3)
{
    // Towards the light, world space, length 1; w unused.
    float4 toLight;
    // The camera, world space; w is the canvas's time in seconds.
    float4 eye;
};

struct Input
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 surface : TEXCOORD2;
    float4 tint : TEXCOORD3;
    float4 params : TEXCOORD4;
    float4 faces : TEXCOORD5;
};

// The card's width over its height (CardMesh.WIDTH).
static const float ASPECT = 0.697;

// How far `p` (card units, from the top left) is from the face's nearest edge.
float edgeDistance(float2 p)
{
    return min(min(p.x, ASPECT - p.x), min(p.y, 1.0 - p.y));
}

float3 frontFace(float2 uv, float4 tint, float seed, float3 frame, inout float shine)
{
    float2 p = float2(uv.x * ASPECT, uv.y);
    float edge = edgeDistance(p);
    float3 albedo;
    if (edge < 0.035)
    {
        albedo = frame;
        shine = 0.25 + 0.6 * tint.w;
    }
    else if (edge < 0.045)
    {
        albedo = frame * 0.45;
    }
    else
    {
        // The art window: the faction tint, darker towards the bottom, with a soft pattern per card.
        float2 q = p * 6.0 + seed * 0.013;
        float wave = sin(q.x * 1.7 + sin(q.y * 1.3 + seed)) * 0.5 + 0.5;
        float shade = lerp(0.55, 1.0, 1.0 - uv.y * 0.6);
        albedo = tint.rgb * shade * lerp(0.75, 1.1, wave);
        // The name banner.
        if (uv.y > 0.80)
        {
            albedo = lerp(albedo, float3(0.08, 0.07, 0.06), 0.75);
        }
    }
    // The power badge, top left.
    float badge = length(p - float2(0.12, 0.12));
    if (badge < 0.085)
    {
        albedo = badge > 0.07 ? frame : float3(0.10, 0.09, 0.08);
    }
    return albedo;
}

// `albedo` under the face cache's layer `layer` at `uv`, or alone when the layer is negative.
float3 composed(float3 albedo, float2 uv, float layer)
{
    if (layer < 0.0)
    {
        return albedo;
    }
    float4 texel = faces.Sample(faceSampler, float3(uv, layer));
    return albedo * (1.0 - texel.a) + texel.rgb;
}

float3 backFace(float2 uv)
{
    float2 p = float2(uv.x * ASPECT, uv.y);
    float2 centre = abs(p - float2(ASPECT / 2.0, 0.5));
    float diamond = step(centre.x * 1.4 + centre.y, 0.22);
    float3 field = lerp(float3(0.20, 0.12, 0.08), float3(0.55, 0.40, 0.22), diamond);
    return edgeDistance(p) < 0.03 ? float3(0.30, 0.20, 0.12) : field;
}

float4 main(Input input) : SV_Target0
{
    float3 n = normalize(input.normal);
    float3 l = normalize(toLight.xyz);
    float3 v = normalize(eye.xyz - input.world);
    float3 frame = lerp(float3(0.50, 0.34, 0.22), float3(0.86, 0.68, 0.30), input.tint.w);
    float shine = 0.15;
    float3 albedo;
    if (input.surface.z > 0.5)
    {
        albedo = composed(frontFace(input.surface.xy, input.tint, input.params.w, frame, shine), input.surface.xy,
                          input.faces.x);
    }
    else if (input.surface.z < -0.5)
    {
        albedo = composed(backFace(input.surface.xy), input.surface.xy, input.faces.y);
    }
    else
    {
        albedo = frame * 0.8;
    }
    float diffuse = saturate(dot(n, l));
    float specular = pow(saturate(dot(n, normalize(l + v))), 48.0) * shine;
    float3 colour = albedo * (0.5 + 0.6 * diffuse) + specular;
    // Hover: a warm glow that breathes with the canvas's clock. Selection: a cool wash.
    float hover = input.params.x * (0.16 + 0.05 * sin(eye.w * 6.0));
    colour += float3(1.0, 0.82, 0.45) * hover;
    colour = lerp(colour, float3(0.35, 0.85, 1.0), input.params.y * 0.2);
    // Mark: a green rim along the face's edge (and the whole rim), pulsing with the canvas's clock.
    float edge = abs(input.surface.z) > 0.5 ? edgeDistance(float2(input.surface.x * ASPECT, input.surface.y)) : 0.0;
    float rim = input.params.z * (1.0 - smoothstep(0.0, 0.05, edge)) * (0.65 + 0.35 * sin(eye.w * 4.0));
    colour = lerp(colour, float3(0.55, 1.0, 0.62), rim * 0.85);
    return float4(saturate(colour), 1.0);
}
