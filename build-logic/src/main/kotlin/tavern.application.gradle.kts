// An application module of the game (ADR 0214): the game, the console and calibration runners, the tools and
// tavern-host.
plugins {
    id("tavern.java")
    application
}

distributions {
    main {
        contents {
            from(rootProject.layout.projectDirectory.file("LICENSE"))
        }
    }
}
