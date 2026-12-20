# ADR 0238 — Metal card art and turn controls

Status: Accepted (2026-12-20). Amends [ADR 0125](0125-rows-chosen-on-the-board-and-the-coin-as-the-turn-button.md).

## Goldberry

The 2026-11-28 tests used Goldberry build 27 (`2026.2-20261128.075817-27`). Tavern Card Game now uses the 2026.3 release from Maven Central under [ADR 0233](0233-goldberry-2026-3.md). Both versions package the codec library in the `natives-<platform>` classifier of `goldberry-media` and SDL in the `<platform>` classifier of `goldberry-natives`. Build 27 supplied both compute-sampler overloads requested in GB-035. The particle simulation uses a storage buffer. [Published snapshot metadata](https://central.sonatype.com/repository/maven-snapshots/dev/goldberry/goldberry-media/2026.2-SNAPSHOT/maven-metadata.xml) · [GB-035](../goldberry-issues.md#gb-035-computepass-cannot-bind-the-samplers-its-code-declares)

The media probe reads video dimensions, pixel format and frame rate by name. Goldberry can report the VP9 pixel format when the container supplies it. For WebM it derives the rate from the frame period in whole nanoseconds. The premium baker accepts rounding or truncation of less than one nanosecond per frame when comparing a bake with its source. This preserves the distinction between 60 fps and 60000/1001 fps. [Premium bake](../tools/premium.md)

## Metal rendering

SPIRV-Cross assigned texture slots in declaration order. On Metal the card shader consequently read the shadow map as its video, and the board chips read it as their artwork. Shader compilation now preserves the HLSL binding numbers with `--msl-decoration-binding`. Cards bind faces, shadows and video at slots 0, 1 and 2. Board signs bind shadows at 0 and artwork at 1. SDL also places uniform buffers ahead of storage buffers on Metal, so the two particle stages place uniforms at 0 and particles at 1. [Shader compilation](../render.md#shaders)

## Turn control

The turn label and coin share the same click and hold actions. The caption painter reports the area occupied by the localised text and its padding after fitting the plaque to the window. The pointer uses that area for hover, press and click. Clicking **End turn** after playing a card gives the opponent the turn. Holding **Hold to pass** for one second when offered passes for the round. [Match controls](../render.md)

## Verification

The match-screen test clicks the text outside the coin after playing a card. On the next turn it checks both a tap and a hold over **Hold to pass**. Shader tests check the emitted Metal bindings on any host. GPU pixel tests on an Apple M1 Pro check the frame inside a card’s border, the artwork on the coin and the particles drawn over the board. A 480-frame match with focused premium playback presented through Metal and captured the match HUD. A fresh bake of card 112101 produced its VP9 board loop, AV1 inspect loop and both posters.

On build 27, the JDK 25 Gradle build passed with 4,153 registered cases across the game modules. Running the 52 render and match GPU tests on the macOS first thread passed 51. In the row-weather image, 4.16% of pixels exceeded the reference’s channel tolerance. Builds 14 and 27 produced byte-identical weather images with the corrected shaders.
