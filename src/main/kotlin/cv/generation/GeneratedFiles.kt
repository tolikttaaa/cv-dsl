package cv.generation

import java.nio.file.DirectoryNotEmptyException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.readLines
import kotlin.io.path.writeLines

/**
 * The files that cv-dsl owns in one output directory.
 *
 * Their list is kept in [listFile], outside [directory], so it never ends up on
 * a published site. It tells files of an earlier run, which are removed once
 * they are no longer generated, from files that a user added, which stay.
 */
internal class GeneratedFiles(private val directory: Path, private val listFile: Path) {
    /**
     * Replaces the generated files with those that [generate] writes into the
     * empty directory it receives. If it fails, the earlier files stay as they are.
     */
    @OptIn(ExperimentalPathApi::class)
    fun replace(generate: (Path) -> Unit) {
        val staging = listFile.resolveSibling("${listFile.fileName}.new")
        staging.deleteRecursively()
        Files.createDirectories(staging)
        try {
            generate(staging)
            val files = staging.relativeFiles()
            // Removing comes first: where file names ignore case, a file that
            // was only renamed from "Talks" to "talks" would vanish otherwise.
            (earlierFiles() - files.toSet()).forEach(::remove)
            listFile.writeLines(files)
            Files.createDirectories(directory)
            files.forEach { file ->
                val target = directory.resolve(file).createParentDirectories()
                Files.move(staging.resolve(file), target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun earlierFiles(): List<String> = if (listFile.exists()) listFile.readLines() else emptyList()

    private fun remove(file: String) {
        val target = directory.resolve(file).normalize()
        if (!target.startsWith(directory) || target == directory) return
        target.deleteIfExists()
        generateSequence(target.parent) { it.parent }
            .takeWhile { it != directory }
            .forEach { if (!it.deleteIfEmpty()) return }
    }

    private fun Path.deleteIfEmpty(): Boolean = try {
        deleteIfExists()
        true
    } catch (_: DirectoryNotEmptyException) {
        false
    }

    private fun Path.relativeFiles(): List<String> = Files.walk(this).use { paths ->
        paths.filter(Files::isRegularFile).map { relativize(it).invariantSeparatorsPathString }.sorted().toList()
    }

    companion object {
        /** Subdirectory of the build directory that holds the lists. */
        const val STATE_DIRECTORY = "cv-dsl"

        /** Name of the list for the output directory called [name]. */
        fun listFileName(name: String) = "$STATE_DIRECTORY/$name.files"
    }
}
