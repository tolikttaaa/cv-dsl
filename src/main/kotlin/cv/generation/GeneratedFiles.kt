package cv.generation

import java.nio.file.DirectoryNotEmptyException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.isSymbolicLink
import kotlin.io.path.readBytes
import kotlin.io.path.readLines
import kotlin.io.path.writeLines

/**
 * The files that cv-dsl owns in one output directory.
 *
 * [listFile] holds their paths and checksums. It lies outside [directory], so
 * it never ends up on a published site. An earlier file that is no longer
 * generated is removed only if it is on this list and has not changed since.
 * Everything else belongs to the user and stays, unless a generated file has
 * the same path. Symbolic links below [directory] are never followed.
 */
internal class GeneratedFiles(private val directory: Path, private val listFile: Path) {
    private val list = ChecksumList(listFile)

    /**
     * Replaces the generated files with those that [generate] writes into the
     * empty directory it receives. If it fails, or if a generated file cannot
     * take its place, the earlier files stay as they are.
     */
    @OptIn(ExperimentalPathApi::class)
    fun replace(generate: (Path) -> Unit) {
        Files.createDirectories(listFile.parent)
        // Unique, so that runs at the same time do not share it.
        val staging = Files.createTempDirectory(listFile.parent, "${listFile.fileName}.")
        try {
            generate(staging)
            val files = staging.regularFiles().associateWith { staging.resolve(it).checksum() }
            require(files.keys.none { file -> file.any { it == '\n' || it == '\r' } }) {
                "Names of generated files must not contain line breaks: ${files.keys.filter { it.lines().size > 1 }}"
            }
            synchronized(lock) { publish(staging, files) }
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun publish(staging: Path, files: Map<String, String>) {
        val owned = list.read().toMutableMap()
        val outdated = owned.keys - files.keys
        val removable = outdated.filterTo(mutableSetOf()) { isUnchanged(it, owned.getValue(it)) }
        files.keys.forEach { file ->
            conflict(file, removable)?.let {
                error("Cannot write $file into $directory: $it. Move it away and try again.")
            }
        }
        try {
            // Removing comes first: where file names ignore case, a file that
            // was only renamed from "Talks" to "talks" would vanish otherwise.
            removable.forEach(::remove)
            owned -= outdated
            files.forEach { (file, checksum) ->
                val target = directory.resolve(file).createParentDirectories()
                Files.move(staging.resolve(file), target, StandardCopyOption.REPLACE_EXISTING)
                owned[file] = checksum
            }
        } finally {
            list.write(owned)
        }
    }

    /** What keeps [file] from being written once the [removable] files are gone, or `null`. */
    private fun conflict(file: String, removable: Set<String>): String? {
        val target = directory.resolve(file)
        val parents = target.parentsInside()
        return parents.find { it.isSymbolicLink() }?.let { "$it is a symbolic link" }
            ?: parents.find { it.exists() && !it.isDirectory() && it.relative() !in removable }?.let { "$it is a file" }
            ?: "$target is a directory".takeIf {
                target.isDirectory(NOFOLLOW_LINKS) && !target.regularFiles().all { "$file/$it" in removable }
            }
    }

    private fun isUnchanged(file: String, checksum: String): Boolean {
        val target = directory.resolve(file).normalize()
        return target.startsWith(directory) &&
            target.parentsInside().none { it.isSymbolicLink() } &&
            target.isRegularFile(NOFOLLOW_LINKS) &&
            target.checksum() == checksum
    }

    private fun remove(file: String) {
        val target = directory.resolve(file).normalize()
        target.deleteIfExists()
        target.parentsInside().forEach { if (!it.deleteIfEmpty()) return }
    }

    /** Parents of a path below [directory], from the innermost to the outermost, without [directory] itself. */
    private fun Path.parentsInside(): List<Path> =
        generateSequence(parent) { it.parent }.takeWhile { it != directory }.toList()

    private fun Path.relative(): String = directory.relativize(this).invariantSeparatorsPathString

    companion object {
        /** Subdirectory of the build directory that holds the lists. */
        const val STATE_DIRECTORY = "cv-dsl"

        private val lock = Any()

        /** Name of the list for the output directory called [name]. */
        fun listFileName(name: String) = "$STATE_DIRECTORY/$name.files"
    }
}

/** Checksums by path, stored in [file] like the output of `sha256sum`. */
private class ChecksumList(private val file: Path) {
    /** Reads the list. Lines that [write] did not produce are ignored. */
    fun read(): Map<String, String> {
        if (!file.exists()) return emptyMap()
        return file.readLines().mapNotNull(line::matchEntire).associate { match ->
            val (checksum, path) = match.destructured
            path to checksum
        }
    }

    /** Replaces the list in one step, so it is never left half-written. */
    fun write(checksums: Map<String, String>) {
        val temporary = Files.createTempFile(file.parent, "${file.fileName}.", ".list")
        temporary.writeLines(checksums.toSortedMap().map { (path, checksum) -> "$checksum  $path" })
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
    }

    private companion object {
        val line = Regex("([0-9a-f]{64}) {2}(.+)")
    }
}

/** Paths of everything in this directory that is not a directory itself. */
private fun Path.regularFiles(): List<String> = Files.walk(this).use { paths ->
    paths.filter { !it.isDirectory(NOFOLLOW_LINKS) }
        .map { relativize(it).invariantSeparatorsPathString }
        .sorted()
        .toList()
}

private fun Path.checksum(): String =
    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(readBytes()))

private fun Path.deleteIfEmpty(): Boolean = try {
    deleteIfExists()
    true
} catch (_: DirectoryNotEmptyException) {
    false
}
