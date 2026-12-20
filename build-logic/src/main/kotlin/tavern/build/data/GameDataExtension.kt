package tavern.build.data

import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import javax.inject.Inject

/**
 * Where the game's data lives outside the repository's tracked files, for the tests and the applications that
 * read it (`gameData { }`, the tavern.game-data plugin):
 * - [data], the local card dump (ADR 0017), `$TAVERN_DATA` or the ignored `data.json` in the repository;
 * - [assets], the grabbed pictures (the git-ignored ./dump, ADR 0049), `$TAVERN_ASSETS` or ./dump;
 * - [art], the optional prepared board art, `$TAVERN_ART` or ./assets-local/game.
 */
abstract class GameDataExtension @Inject constructor(private val objects: ObjectFactory) {

    abstract val data: RegularFileProperty

    abstract val assets: DirectoryProperty

    abstract val art: DirectoryProperty

    /** The pictures the tests read, as their inputs; empty unless [testsReadPictures]. */
    abstract val testPictures: ConfigurableFileCollection

    /**
     * Makes the pictures the game reads inputs of the tests, so changed pictures rerun them instead of serving a
     * cached result (ADR 0207): the dump's folders the game reads (its 24 GB of video sources stay out) and the art.
     */
    fun testsReadPictures() {
        testPictures.from(objects.fileTree().from(assets).matching {
            include("art/max/**", "atlas/**", "ui/ss/font/**", "premium-baked/**")
        })
        testPictures.from(objects.fileTree().from(art))
    }
}
