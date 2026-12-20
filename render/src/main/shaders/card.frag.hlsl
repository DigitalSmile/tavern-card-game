// The card's surface: a procedural frame, art window, power badge and card back, under the composed
// face and back of the face cache where a card has them (ADR 0049: premultiplied texels over the
// procedural albedo), lit by the board's rig (ADR 0052), with the hover and selection glows and the
// mark rim of a card the player can act on (ADR 0043). Its marks (ADR 0053): the live power and armor
// in the card database's digits from the number sheet, a layer of the same array, and the Shield status as a
// golden ward; since ADR 0068 its other statuses too (status.hlsli). Its glows are drawn brighter
// than 1 into the HDR scene, for the bloom (ADR 0060).
// Opaque, so premultiplied too. Cards cast the key light's shadows and receive them (ADR 0062): the
// faces are read trilinearly and the shadow map through a comparison sampler, each slot its own.
// A premium card's moving art (ADR 0072): its video's slot, a layer of the video array (ADR 0108),
// under the overlay (the face without its art), faded in over the still; its border is foil (ADR 0073).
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

#include "lighting.hlsli"

// The key light's shadow map (ADR 0052), read through a comparison sampler.
COMBINED Texture2D<float> shadowMap : register(t1, space2);
COMBINED SamplerComparisonState shadowSampler : register(s1, space2);

#include "shadow.hlsli"

// The premium cards' video slots: the layers of one array (VideoSlots), each read trilinearly from
// its mip chain (ADR 0108).
COMBINED Texture2DArray<float4> videos : register(t2, space2);
COMBINED SamplerState videoSampler : register(s2, space2);

cbuffer Light : register(b0, space3)
{
    Rig rig;
    // The number sheet (NumberSheet): the power layer, the armor layer (-1 for none), the columns
    // of their grids, and the icon's layer.
    float4 sheet;
    // A grid cell's stride on its layer (xy) and the gutter around its inside (zw).
    float4 cellSize;
    // Where the power, the armor and the armor's shield icon go on a face, and the icon's place on
    // the armor layer: (u0, v0, u1, v1).
    float4 powerBox;
    float4 armorBox;
    float4 iconBox;
    float4 iconCell;
    // A power above the sheet's cells is written from the digit sheet (ADR 0120): x its layer (-1
    // for none), y the height of a line of its digits over the power box's height; zw unused.
    float4 digitSheet;
    // Each digit's glyph on that layer (u0, v0, u1, v1), and their widths over their heights, four
    // to a float4.
    float4 glyphs[10];
    float4 glyphAspects[3];
};

// The colour tokens of a power above and below its printed value, and of the Shield status
// (colors.json: boost, damage, shield).
static const float3 BOOST = float3(0.52, 1.0, 0.51);
static const float3 DAMAGE = float3(0.97, 0.08, 0.07);
static const float3 SHIELD = float3(0.95, 0.83, 0.42);
// A frosted card's rime (ADR 0069).
static const float3 FROST_RIME = float3(0.85, 0.93, 1.05);
// The glows' HDR multipliers (design system 1.1, `glow-*`; ADR 0060): drawn brighter than 1, they
// keep their hue through the tone curve and bloom.
static const float GLOW_HOVER = 1.0;
static const float GLOW_SHIELD = 1.4;
static const float GLOW_MARK = 2.2;
// The mark's band: its solid width and the soft fade inside it, in card heights, thinner again after
// ADR 0080 (ADR 0081, ADR 0082); and its green. Its brightest channel goes past the bloom's threshold by 1.2, a little
// more than ADR 0080's 0.6 at the owner's request (ADR 0089) and still well short of the 2.0 that made a halo
// (GLOW_MARK was 3.0), so it glows around a thin edge.
static const float MARK_BAND = 0.012;
static const float MARK_SOFT = 0.007;
static const float3 MARK_GREEN = float3(0.42, 1.0, 0.5);
// Cells per kind of number on the sheet: 0 to 20.
static const float CELLS = 21.0;
// A layer's size in texels (FaceImage.WIDTH, HEIGHT).
static const float2 LAYER = float2(256.0, 368.0);

struct Input
{
    float3 world : TEXCOORD0;
    float3 normal : TEXCOORD1;
    float3 surface : TEXCOORD2;
    // Per card, not interpolated (card.vert): an interpolated 2007 can arrive as 2006.9998 and read
    // the cell of the next digit.
    nointerpolation float4 tint : TEXCOORD3;
    nointerpolation float4 params : TEXCOORD4;
    nointerpolation float4 faces : TEXCOORD5;
    // The effects on its surface (ADR 0063): light and flash; dissolve, sweep and glow.
    nointerpolation float4 fxLight : TEXCOORD6;
    nointerpolation float4 fxShape : TEXCOORD7;
    // The overlay's layer, the video's slot (-1 for none), how far it has faded in (ADR 0072); 1 in w
    // for a premium card (ADR 0073).
    nointerpolation float4 premium : TEXCOORD8;
};

// The card's width over its height (CardMesh.WIDTH).
static const float ASPECT = 0.697;

// How far `p` (card units, from the top left) is from the face's nearest edge.
float edgeDistance(float2 p)
{
    return min(min(p.x, ASPECT - p.x), min(p.y, 1.0 - p.y));
}

#include "dissolve.hlsli"
#include "status.hlsli"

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

// How `uv` changes across a pixel, taken in main before any branch: sampling in a branch that some
// pixels of a quad skip would leave the mip level undefined at its edge.
struct Gradients
{
    float2 dx;
    float2 dy;
};

// `albedo` under the face cache's layer `layer` at `uv`, or alone when the layer is negative.
float3 composed(float3 albedo, float2 uv, float layer, Gradients g)
{
    if (layer < 0.0)
    {
        return albedo;
    }
    float4 texel = faces.SampleGrad(faceSampler, float3(uv, layer), g.dx, g.dy);
    return albedo * (1.0 - texel.a) + texel.rgb;
}

// What video slot `slot` shows at `uv`: the art, full bleed, as the static art is.
float3 videoArt(int slot, float2 uv, Gradients g)
{
    float4 texel = videos.SampleGrad(videoSampler, float3(uv, slot), g.dx, g.dy);
    return texel.rgb;
}

// The front's composed face over `albedo`; a premium card's video under its overlay, faded in over
// that still by `premium.z`.
float3 frontLayered(float3 albedo, float2 uv, float layer, float4 premium, Gradients g)
{
    float3 still = composed(albedo, uv, layer, g);
    if (premium.y < 0.0 || premium.z <= 0.0)
    {
        return still;
    }
    float3 moving = composed(videoArt((int) round(premium.y), uv, g), uv, premium.x, g);
    return lerp(still, moving, premium.z);
}

// What `area` of `layer` holds where `uv` falls in `box` on the face; transparent outside the box.
// Sampled everywhere and masked, with the gradients scaled from the face to the area and capped so
// the filter stays inside the area's gutter of `gutter` texels: a coarser mip level would blend the
// neighbouring cells in.
float4 placed(float2 uv, float4 box, float4 area, float layer, Gradients g, float gutter)
{
    float2 boxSize = box.zw - box.xy;
    float2 areaSize = area.zw - area.xy;
    float2 local = (uv - box.xy) / boxSize;
    float inside = all(local >= 0.0) && all(local <= 1.0) ? 1.0 : 0.0;
    float2 scale = areaSize / boxSize;
    float2 dx = g.dx * scale;
    float2 dy = g.dy * scale;
    float footprint = max(length(dx * LAYER), length(dy * LAYER));
    float limit = max(1.0, gutter);
    if (footprint > limit)
    {
        dx *= limit / footprint;
        dy *= limit / footprint;
    }
    float4 texel = faces.SampleGrad(faceSampler, float3(lerp(area.xy, area.zw, saturate(local)), layer), dx, dy);
    return texel * inside;
}

// The gutter of the grids' cells, in texels.
float gutterTexels()
{
    return min(cellSize.z * LAYER.x, cellSize.w * LAYER.y);
}

// The inside of the grid cell of `number` (a whole number) on a layer of the sheet.
float4 cellOf(float number)
{
    float row = floor((number + 0.5) / sheet.z);
    float column = number - row * sheet.z;
    float2 origin = float2(column, row) * cellSize.xy;
    return float4(origin + cellSize.zw, origin + cellSize.xy - cellSize.zw);
}

// The glyphs' room on the digit sheet's layer, in texels (FaceComposer.DIGIT_GUTTER).
static const float GLYPH_GUTTER = 10.0;
// The most digits a power is written with.
static const float LARGEST_WRITTEN = 999.0;

float glyphAspect(int digit)
{
    float4 four = glyphAspects[digit / 4];
    int lane = digit % 4;
    return lane == 0 ? four.x : (lane == 1 ? four.y : (lane == 2 ? four.z : four.w));
}

// A power above the sheet's cells (21 to 999) written from the digit sheet: its digits side by side,
// centred on the power box, a line `digitSheet.y` of the box high, narrowed to the box's width.
float4 writtenPower(float2 uv, float power, Gradients g)
{
    int digits[3] = {(int) (power / 100.0) % 10, (int) (power / 10.0) % 10, (int) power % 10};
    int first = power >= 100.0 ? 0 : 1;
    // A glyph's aspect is in the layer's pixels, and the face's u and v span its 256 and 368 of them.
    float height = (powerBox.w - powerBox.y) * digitSheet.y;
    float total = 0.0;
    for (int i = first; i < 3; i++)
    {
        total += glyphAspect(digits[i]) * height * LAYER.y / LAYER.x;
    }
    float boxWidth = powerBox.z - powerBox.x;
    float fit = min(1.0, boxWidth / total);
    float2 centre = (powerBox.xy + powerBox.zw) * 0.5;
    float x = centre.x - total * fit * 0.5;
    float top = centre.y - height * fit * 0.5;
    float4 written = float4(0.0, 0.0, 0.0, 0.0);
    for (int j = first; j < 3; j++)
    {
        float width = glyphAspect(digits[j]) * height * LAYER.y / LAYER.x * fit;
        float4 box = float4(x, top, x + width, top + height * fit);
        float4 texel = placed(uv, box, glyphs[digits[j]], digitSheet.x, g, GLYPH_GUTTER);
        written = written * (1.0 - texel.a) + texel;
        x += width;
    }
    return written;
}

// `albedo` with the card's marks drawn over it: the power (packed with its tone as power + 1000 ×
// tone, negative for none) and the armor (plus 1000 when shielded).
float3 numbers(float3 albedo, float2 uv, float4 marks, Gradients g)
{
    float packedPower = round(marks.z);
    if (sheet.x >= 0.0 && packedPower >= 0.0)
    {
        float tone = floor(packedPower / 1000.0);
        float power = packedPower - tone * 1000.0;
        bool cell = power <= CELLS - 1.0;
        if (cell || (digitSheet.x >= 0.0 && power <= LARGEST_WRITTEN))
        {
            float4 texel = cell ? placed(uv, powerBox, cellOf(power), sheet.x, g, gutterTexels())
                                : writtenPower(uv, power, g);
            float3 rgb = texel.rgb;
            if (tone > 0.5)
            {
                float light = dot(texel.rgb, float3(0.3, 0.59, 0.11));
                rgb = (tone < 1.5 ? BOOST : DAMAGE) * light * 1.15;
            }
            albedo = albedo * (1.0 - texel.a) + rgb;
        }
    }
    float armor = fmod(round(marks.w), 1000.0);
    if (sheet.y >= 0.0 && armor > 0.5 && armor <= CELLS - 1.0)
    {
        if (sheet.w >= 0.0)
        {
            // The icon is alone on its layer, with the layer's room around it.
            float4 icon = placed(uv, iconBox, iconCell, sheet.w, g, 64.0);
            albedo = albedo * (1.0 - icon.a) + icon.rgb;
        }
        float4 texel = placed(uv, armorBox, cellOf(armor), sheet.y, g, gutterTexels());
        albedo = albedo * (1.0 - texel.a) + texel.rgb;
    }
    return albedo;
}

// How wide the border is, in card units (the card database's frame: about 35 of 1,424 pixels), and how far
// the foil fades in from there.
static const float FOIL_BAND = 0.026;
static const float FOIL_FADE = 0.016;
static const float FOIL_STRENGTH = 0.2;
// How much of the rainbow shows over a white sheen.
static const float FOIL_COLOUR = 0.55;

// A premium card's foil border (design system 3.2, "foil response on the border"; ADR 0073): a
// rainbow sheen on the border whose colours slide as the card turns to the eye and as a slow band
// of light runs round it.
float3 foil(float2 p, float faceEdge, float3 n, float3 v, float time)
{
    float band = 1.0 - smoothstep(FOIL_BAND, FOIL_BAND + FOIL_FADE, faceEdge);
    if (band <= 0.0)
    {
        return 0.0;
    }
    float facing = dot(n, v);
    float hue = frac(facing * 1.6 + (p.x + p.y) * 0.9 + time * 0.05);
    float3 rainbow = lerp(1.0, saturate(abs(hue * 6.0 - float3(3.0, 2.0, 4.0)) * float3(1.0, -1.0, -1.0)
                                        + float3(-1.0, 2.0, 2.0)), FOIL_COLOUR);
    float sweep = frac((p.x - p.y) * 0.6 - time * 0.12);
    // A square, not pow: pow of a negative is undefined (ADR 0120).
    float off = (sweep - 0.5) / 0.06;
    float glint = exp(-off * off);
    return rainbow * band * FOIL_STRENGTH * (0.55 + 0.45 * pow(1.0 - saturate(facing), 2.0) + glint);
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
    // The dissolve (ADR 0063): the burned part is gone, the edge of what is left glows.
    float dissolve = input.fxShape.x;
    float burn = dissolve > 0.0 ? burnOrder(input.surface.xy, input.params.w) : 1.0;
    if (burned(burn, dissolve))
    {
        discard;
    }
    float3 n = normalize(input.normal);
    float3 v = normalize(rig.eye.xyz - input.world);
    float3 frame = lerp(float3(0.50, 0.34, 0.22), float3(0.86, 0.68, 0.30), input.tint.w);
    float shine = 0.15;
    Gradients g;
    g.dx = ddx(input.surface.xy);
    g.dy = ddy(input.surface.xy);
    float3 albedo;
    bool front = input.surface.z > 0.5;
    uint statuses = front ? statusBits(input.faces.w) : 0u;
    float2 p = float2(input.surface.x * ASPECT, input.surface.y);
    float glyph = 0.0;
    if (front)
    {
        albedo = numbers(frontLayered(frontFace(input.surface.xy, input.tint, input.params.w, frame, shine),
                                      input.surface.xy, input.faces.x, input.premium, g), input.surface.xy, input.faces, g);
        if ((statuses & STATUS_LOCK) != 0u)
        {
            albedo = locked(albedo, p, shine);
        }
        albedo = marked(albedo, p, statuses, glyph);
    }
    else if (input.surface.z < -0.5)
    {
        albedo = composed(backFace(input.surface.xy), input.surface.xy, input.faces.y, g);
    }
    else
    {
        albedo = frame * 0.8;
    }
    float3 colour = shade(rig, albedo, input.world, n, v, keyLight(rig, input.world), shine);
    colour += STATUS_ICON * glyph * 0.6;
    float time = rig.eye.w;
    float faceEdge = edgeDistance(p);
    if (front && input.premium.w > 0.5)
    {
        colour += foil(p, faceEdge, n, v, time);
    }
    if ((statuses & STATUS_POISON) != 0u)
    {
        colour = poisoned(colour, p, time, input.params.w);
    }
    if ((statuses & STATUS_DOOMED) != 0u)
    {
        colour = doomed(colour, faceEdge);
    }
    if ((statuses & STATUS_VEIL) != 0u)
    {
        colour = veiled(colour, p, faceEdge, time);
    }
    // Hover: a warm glow that breathes with the canvas's clock. Selection: a cool wash.
    float hover = input.params.x * (0.16 + 0.05 * sin(rig.eye.w * 6.0));
    colour += float3(1.0, 0.82, 0.45) * hover * GLOW_HOVER;
    colour = lerp(colour, float3(0.35, 0.85, 1.0), input.params.y * 0.2);
    // Shield: a golden ward along the face's edge and a warm wash, breathing slowly, and a barrier
    // brightening where the card turns away from the eye (fresnel; ADR 0068).
    if ((statuses & STATUS_SHIELD) != 0u)
    {
        float ward = (1.0 - smoothstep(0.0, 0.08, faceEdge)) * (0.75 + 0.25 * sin(time * 2.5));
        colour = lerp(colour, SHIELD * GLOW_SHIELD, ward * 0.7) + SHIELD * 0.08;
        colour += SHIELD * GLOW_SHIELD * pow(1.0 - saturate(dot(n, v)), 4.0) * 0.6;
    }
    // Mark: a thin green band along the face's edge (and the whole rim) with a soft inner fade,
    // breathing with the canvas's clock; bright enough to glow softly (ADR 0079 to ADR 0081).
    float edge = abs(input.surface.z) > 0.5 ? edgeDistance(float2(input.surface.x * ASPECT, input.surface.y)) : 0.0;
    float band = 1.0 - smoothstep(MARK_BAND, MARK_BAND + MARK_SOFT, edge);
    float rim = input.params.z * band * (0.82 + 0.18 * sin(rig.eye.w * 3.0));
    colour = lerp(colour, MARK_GREEN * GLOW_MARK, rim * 0.92);
    // The effects (ADR 0063), in their light: the flash a rim and a wash, the glow the whole card, the
    // sweep a band rising from the bottom, the dissolve's edge burning.
    float3 fx = input.fxLight.rgb;
    float flashRim = 1.0 - smoothstep(0.0, 0.12, edge);
    colour += fx * input.fxLight.w * (0.35 + 1.2 * flashRim);
    colour += fx * input.fxShape.z * 0.5;
    if (input.fxShape.y >= 0.0)
    {
        float band = (input.surface.y - (1.15 - 1.3 * input.fxShape.y)) / 0.09;
        colour += fx * exp(-band * band) * 0.9;
    }
    // Frost (ADR 0069; design system 5, `frost`): a frosted row's rime creeping in from the edges,
    // crystalline and glinting, and a cold cast over the whole card.
    float frost = input.fxShape.w;
    if (frost > 0.0 && abs(input.surface.z) > 0.5)
    {
        float n = noise(p * 22.0 + input.params.w * 0.1) * 0.6 + noise(p * 55.0) * 0.4;
        float rime = frost * (1.0 - smoothstep(0.02, 0.22, faceEdge - 0.1 * n));
        float glint = step(0.92, noise(p * 90.0 + floor(time * 2.0))) * rime;
        colour = lerp(colour, colour * float3(0.82, 0.92, 1.12), frost * 0.5);
        colour = lerp(colour, FROST_RIME * (0.85 + 0.3 * n), rime * 0.75) + FROST_RIME * glint;
    }
    if (dissolve > 0.0)
    {
        float into = (burn - dissolve * (1.0 + BURN_EDGE) + BURN_EDGE) / BURN_EDGE;
        colour = lerp(fx * 2.0, colour, saturate(into));
    }
    // HDR (ADR 0060): the post chain's tone curve brings it into the canvas.
    return float4(max(colour, 0.0), 1.0);
}
