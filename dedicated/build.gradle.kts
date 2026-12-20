plugins {
    id("tavern.application")
    id("tavern.game-data")
}

// tavern-host (ADR 0201): the game's engine started headless as a dedicated host. A launcher and a
// control channel over :net, not a second implementation (game-flow 7.5).
dependencies {
    implementation(project(":net"))
    implementation(project(":cards"))
    testImplementation(testFixtures(project(":net")))
}

application {
    applicationName = "tavern-host"
    mainClass = "io.github.digitalsmile.tavern.dedicated.HostMain"
}
