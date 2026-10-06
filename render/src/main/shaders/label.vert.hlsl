// The counts on the board's signs (ADR 0056): one quad per digit (DigitQuad), its model matrix
// placing the unit square flat on its sign, its glyph's box on the digit sheet's layer of the face
// array, and its paint.
//
// SDL_GPU's bindings: a vertex shader's uniform buffers are (b[n], space1), and a vertex input's
// location is its TEXCOORD index. Matrices are row_major, so the floats pushed from Java are the
// rows in order.

cbuffer Frame : register(b0, space1)
{
    // World space to clip space.
    row_major float4x4 viewProjection;
};

struct Input
{
    // Per vertex: the unit square's corner, x and y from 0 to 1.
    [[vk::location(0)]] float2 corner : TEXCOORD0;
    // Per instance: DigitQuad. The model matrix's first three rows, the glyph's box (u0, v0, u1, v1)
    // and the paint, rgb and glow.
    [[vk::location(1)]] float4 model0 : TEXCOORD1;
    [[vk::location(2)]] float4 model1 : TEXCOORD2;
    [[vk::location(3)]] float4 model2 : TEXCOORD3;
    [[vk::location(4)]] float4 glyph : TEXCOORD4;
    [[vk::location(5)]] float4 paint : TEXCOORD5;
};

struct Output
{
    float2 uv : TEXCOORD0;
    nointerpolation float4 paint : TEXCOORD1;
    float4 position : SV_Position;
};

Output main(Input input)
{
    float4 local = float4(input.corner, 0.0, 1.0);
    float3 world = float3(dot(input.model0, local), dot(input.model1, local), dot(input.model2, local));
    Output output;
    // The layer's v runs down the glyph, the quad's y up it.
    output.uv = float2(lerp(input.glyph.x, input.glyph.z, input.corner.x), lerp(input.glyph.w, input.glyph.y, input.corner.y));
    output.paint = input.paint;
    output.position = mul(viewProjection, float4(world, 1.0));
    return output;
}
