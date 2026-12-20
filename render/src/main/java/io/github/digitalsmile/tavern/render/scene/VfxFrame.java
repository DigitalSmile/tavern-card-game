package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.vfx.DecalMark;
import io.github.digitalsmile.tavern.render.vfx.PointLight;
import io.github.digitalsmile.tavern.render.vfx.RibbonPath;
import io.github.digitalsmile.tavern.render.vfx.Wave;

import java.util.List;

/// What the effects draw at one moment of the scene's clock, from one reading of where the cards are
/// (ADR 0207): the renderer asks for it once a frame.
///
/// @param now     the scene's time they were taken at, in seconds
/// @param lights  the point lights, the brightest first, at most `PointLights.MAX`
/// @param ribbons the ribbons
/// @param decals  the marks on the table
/// @param waves   the shockwaves
public record VfxFrame(double now, List<PointLight> lights, List<RibbonPath> ribbons, List<DecalMark> decals,
                       List<Wave> waves) {

    public VfxFrame {
        lights = List.copyOf(lights);
        ribbons = List.copyOf(ribbons);
        decals = List.copyOf(decals);
        waves = List.copyOf(waves);
    }
}
