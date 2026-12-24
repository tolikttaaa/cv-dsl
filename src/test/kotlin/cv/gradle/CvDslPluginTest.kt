package cv.gradle

import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.jetbrains.kotlin.gradle.plugin.KotlinPluginWrapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CvDslPluginTest {
    @Test
    fun `published id adds the tasks and the library`() {
        val project = project("io.github.tolikttaaa.cv-dsl")

        assertTrue(project.tasks.names.contains("generateCv"))
        assertEquals(listOf(CvDslPlugin.libraryCoordinates()), project.cvDslDependencies())
    }

    @Test
    fun `library coordinates are filled in at build time`() {
        val (group, name, version) = CvDslPlugin.libraryCoordinates().split(":")

        assertEquals("io.github.tolikttaaa", group)
        assertEquals("cv-dsl", name)
        assertFalse(version.isBlank() || version.contains('$'), "Unresolved version: $version")
    }

    @Test
    fun `older id keeps the tasks but leaves dependencies to the consumer`() {
        val project = project("cv.dsl.generation")

        assertTrue(project.tasks.names.contains("generateCv"))
        assertEquals(emptyList(), project.cvDslDependencies())
    }

    @Test
    fun `both ids can be applied to the same project`() {
        val project = project("cv.dsl.generation", "io.github.tolikttaaa.cv-dsl")

        assertEquals(1, project.cvDslDependencies().size)
    }

    private fun project(vararg pluginIds: String): Project = ProjectBuilder.builder().build().also { project ->
        pluginIds.forEach(project.pluginManager::apply)
        project.pluginManager.apply(KotlinPluginWrapper::class.java)
    }

    private fun Project.cvDslDependencies(): List<String> =
        configurations.getByName("implementation").dependencies
            .filter { it.name == "cv-dsl" }
            .map { "${it.group}:${it.name}:${it.version}" }
}
