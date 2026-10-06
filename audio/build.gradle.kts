plugins {
    `java-library`
}

// Sound (plan section 4, :audio): for now the cue model and the hand-edited cue map (ADR 0041);
// the mixer, cue player, voice queue and music streams follow with M3 and M5.
dependencies {
    implementation(project(":json"))
}
