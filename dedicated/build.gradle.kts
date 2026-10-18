plugins {
    id("gwent.application")
    id("gwent.game-data")
}

// gwent-host (ADR 0201): the game's engine started headless as a dedicated host. A launcher and a
// control channel over :net, not a second implementation (game-flow 7.5).
dependencies {
    implementation(project(":net"))
    implementation(project(":cards"))
    testImplementation(testFixtures(project(":net")))
}

application {
    applicationName = "gwent-host"
    mainClass = "io.github.digitalsmile.gwent.dedicated.HostMain"
}
