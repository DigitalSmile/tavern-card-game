plugins {
    id("tavern.java-library")
}

// Card faces from the baked frame set (ADR 0040, ADR 0049): the atlas manifest, the sprite keys and
// which sprites a card's face stacks; and the premium bake's catalogue (ADR 0072). Shared by the
// bakers (:tools) and the game (:app).
dependencies {
    api(project(":json"))
    api(project(":rules"))
}
