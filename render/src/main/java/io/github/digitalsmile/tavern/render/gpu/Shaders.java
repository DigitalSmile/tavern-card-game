package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.ShaderCode;
import dev.goldberry.gpu.ShaderStage;

import java.io.InputStream;

/// The scene's shaders as committed by `:render:compileShaders` (ADR 0038): each in SPIR-V, DXIL and
/// MSL, with what each declares, since SDL cannot read that from the bytecode.
public enum Shaders {

    CARD_VERTEX("card.vert", ShaderStage.VERTEX, 0, 1),
    /// The face array, the shadow map and the premium cards' video slots (ADR 0072).
    // The faces, the shadow map and the video array (ADR 0108).
    CARD_FRAGMENT("card.frag", ShaderStage.FRAGMENT, 3, 1),
    BOARD_VERTEX("board.vert", ShaderStage.VERTEX, 0, 1),
    BOARD_FRAGMENT("board.frag", ShaderStage.FRAGMENT, 1, 1),
    /// A board's ground plate and rail (ADR 0117): the picture, its normal map and the shadow map.
    GROUND_VERTEX("ground.vert", ShaderStage.VERTEX, 0, 1),
    GROUND_FRAGMENT("ground.frag", ShaderStage.FRAGMENT, 3, 1),
    RAIL_VERTEX("rail.vert", ShaderStage.VERTEX, 0, 1),
    RAIL_FRAGMENT("rail.frag", ShaderStage.FRAGMENT, 3, 1),
    PROP_VERTEX("prop.vert", ShaderStage.VERTEX, 0, 1),
    PROP_FRAGMENT("prop.frag", ShaderStage.FRAGMENT, 1, 1),
    SIGN_VERTEX("sign.vert", ShaderStage.VERTEX, 0, 1),
    /// The shadow map and the table objects' pictures (ADR 0119).
    SIGN_FRAGMENT("sign.frag", ShaderStage.FRAGMENT, 2, 1),
    LABEL_VERTEX("label.vert", ShaderStage.VERTEX, 0, 1),
    LABEL_FRAGMENT("label.frag", ShaderStage.FRAGMENT, 1, 1),
    DEPTH_FRAGMENT("depth.frag", ShaderStage.FRAGMENT, 0, 0),
    CARD_SHADOW_FRAGMENT("card_shadow.frag", ShaderStage.FRAGMENT, 0, 0),
    POST_VERTEX("post.vert", ShaderStage.VERTEX, 0, 0),
    BLOOM_DOWN("bloom_down.frag", ShaderStage.FRAGMENT, 1, 1),
    BLOOM_UP("bloom_up.frag", ShaderStage.FRAGMENT, 1, 1),
    POST_FINAL("post_final.frag", ShaderStage.FRAGMENT, 3, 1),
    PARTICLE_VERTEX("particle.vert", ShaderStage.VERTEX, 0, 1, 1),
    PARTICLE_FRAGMENT("particle.frag", ShaderStage.FRAGMENT, 0, 0),
    RIBBON_VERTEX("ribbon.vert", ShaderStage.VERTEX, 0, 1),
    RIBBON_FRAGMENT("ribbon.frag", ShaderStage.FRAGMENT, 0, 0),
    DECAL_VERTEX("decal.vert", ShaderStage.VERTEX, 0, 1),
    DECAL_FRAGMENT("decal.frag", ShaderStage.FRAGMENT, 0, 0),
    DISTORT_FRAGMENT("distort.frag", ShaderStage.FRAGMENT, 1, 1),
    DOF_BLUR("dof_blur.frag", ShaderStage.FRAGMENT, 1, 1),
    ROW_EFFECT_VERTEX("row_effect.vert", ShaderStage.VERTEX, 0, 1),
    ROW_EFFECT_FRAGMENT("row_effect.frag", ShaderStage.FRAGMENT, 0, 0),
    /// The menus' backdrop (ADR 0130): the picture shown and the one fading in, each with its mask.
    MENU_BACKDROP_FRAGMENT("menu_backdrop.frag", ShaderStage.FRAGMENT, 4, 1);

    /// The resource directory the compiled shaders live in.
    public static final String DIRECTORY = "/io/github/digitalsmile/tavern/render/shaders/";

    private final String baseName;
    private final ShaderStage stage;
    private final int samplers;
    private final int uniformBuffers;
    private final int storageBuffers;

    Shaders(String baseName, ShaderStage stage, int samplers, int uniformBuffers) {
        this(baseName, stage, samplers, uniformBuffers, 0);
    }

    Shaders(String baseName, ShaderStage stage, int samplers, int uniformBuffers, int storageBuffers) {
        this.baseName = baseName;
        this.stage = stage;
        this.samplers = samplers;
        this.uniformBuffers = uniformBuffers;
        this.storageBuffers = storageBuffers;
    }

    /// `card.vert`, …: the source is `src/main/shaders/<base name>.hlsl`.
    public String baseName() {
        return baseName;
    }

    /// The code in every format that was compiled.
    public ShaderCode load() {
        return ShaderCode.load(DIRECTORY + baseName, ShaderCode.builder(stage)
                .samplers(samplers)
                .uniformBuffers(uniformBuffers)
                .storageBuffers(storageBuffers), Shaders::resource);
    }

    static InputStream resource(String name) {
        return Shaders.class.getResourceAsStream(name);
    }
}
