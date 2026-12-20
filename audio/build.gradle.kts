plugins {
    id("tavern.java-library")
}

// Sound (plan section 4, :audio): the cue model and the hand-edited cue map (ADR 0041). It has no
// mixer and plays nothing; `tavern-tools cues` checks the map.
dependencies {
    implementation(project(":json"))
}
