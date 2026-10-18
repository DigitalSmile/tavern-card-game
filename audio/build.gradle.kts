plugins {
    id("gwent.java-library")
}

// Sound (plan section 4, :audio): the cue model and the hand-edited cue map (ADR 0041). It has no
// mixer and plays nothing; `gwent-tools cues` checks the map.
dependencies {
    implementation(project(":json"))
}
