package cv.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import java.util.Properties

/**
 * The published `io.github.tolikttaaa.cv-dsl` plugin: the CV tasks of
 * [CvGenerationPlugin] plus the cv-dsl library in the version of the plugin,
 * so a consumer declares that version only once.
 *
 * The older `cv.dsl.generation` id applies [CvGenerationPlugin] alone. Its
 * consumers get the library from JitPack under other coordinates, and adding
 * these here would put every class on their classpath twice.
 */
class CvDslPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.apply(CvGenerationPlugin::class.java)
        project.pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
            project.dependencies.add("implementation", libraryCoordinates())
        }
    }

    internal companion object {
        private const val ARTIFACT_RESOURCE = "artifact.properties"

        /** Maven coordinates of the library this plugin was built with. */
        fun libraryCoordinates(): String {
            val stream = CvDslPlugin::class.java.getResourceAsStream(ARTIFACT_RESOURCE)
                ?: error("Bundled plugin resource not found: $ARTIFACT_RESOURCE")
            return stream.use { Properties().apply { load(it) } }.getProperty("coordinates")
        }
    }
}
