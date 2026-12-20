import tavern.build.data.GameDataArguments
import tavern.build.data.GameDataExtension

// A module whose tests or runs read the game's data (ADR 0214): data.json, the dump's pictures and the board art,
// named to the JVM by system properties, and data.json an input of the tests. `gameData { testsReadPictures() }`
// makes the pictures inputs too.
val gameData = extensions.create<GameDataExtension>("gameData")
val repository = rootProject.layout.projectDirectory
gameData.data.convention(
    layout.file(providers.environmentVariable("TAVERN_DATA").map(::File)).orElse(repository.file("data.json")))
gameData.assets.convention(
    layout.dir(providers.environmentVariable("TAVERN_ASSETS").map(::File)).orElse(repository.dir("dump")))
val localArt = repository.dir("assets-local/game")
val legacyArt = repository.dir("assets/game")
gameData.art.convention(
    layout.dir(providers.environmentVariable("TAVERN_ART").map(::File)).orElse(providers.provider {
        if (localArt.file("manifest.json").asFile.isFile || !legacyArt.file("manifest.json").asFile.isFile) {
            localArt
        } else {
            legacyArt
        }
    }))

fun arguments(withInputs: Boolean): GameDataArguments = objects.newInstance<GameDataArguments>().apply {
    data = gameData.data
    assets = gameData.assets
    art = gameData.art
    if (withInputs) {
        dataContent.from(gameData.data)
        pictures.from(gameData.testPictures)
    }
}

// Order combined invocations without making a download part of normal builds or launches.
val prepareCardData = ":tools:prepareCardData"
tasks.withType<Test>().configureEach {
    mustRunAfter(prepareCardData)
    jvmArgumentProviders.add(arguments(withInputs = true))
}
tasks.withType<JavaExec>().configureEach {
    if (path != prepareCardData) mustRunAfter(prepareCardData)
    jvmArgumentProviders.add(arguments(withInputs = false))
}
