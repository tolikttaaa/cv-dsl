package cv.generation

import cv.model.Cv
import cv.render.CvRendererFactory
import cv.render.RenderFormat
import java.nio.file.Path

/** Output selections understood by the reusable CV command-line application. */
enum class GenerationTarget {
    Latex,
    Web,
    Markdown,
    All,
    ;

    internal val formats: List<RenderFormat>
        get() = when (this) {
            Latex -> listOf(RenderFormat.Latex)
            Web -> listOf(RenderFormat.Web)
            Markdown -> listOf(RenderFormat.Markdown)
            All -> listOf(RenderFormat.Latex, RenderFormat.Web, RenderFormat.Markdown)
        }

    companion object {
        /** Parses the stable lower-case value accepted by Gradle generation tasks; `md` is a Markdown alias. */
        fun parse(value: String): GenerationTarget = entries.firstOrNull {
            it.name.equals(value, ignoreCase = true)
        } ?: Markdown.takeIf { value.equals("md", ignoreCase = true) }
            ?: throw IllegalArgumentException(
                "Unknown target \"$value\" — expected latex, web, markdown or all",
            )
    }
}

/**
 * Reusable entry point that renders a [Cv] and copies its content-owned assets.
 *
 * Consumer modules only need to construct this class with their DSL model and
 * delegate their `main` function to [run]. By default, assets such as the
 * profile photo are loaded from the consumer's runtime classpath.
 */
class CvApplication(
    private val cv: Cv,
    private val assetSource: CvAssetSource = ClasspathCvAssetSource(),
    private val report: (String) -> Unit = ::println,
) {
    /**
     * Generates the target selected by `[root, target, buildDirectory]`
     * command-line arguments. All of them are optional: the root defaults to
     * `.`, the target to `all` and the build directory to `build` in the root.
     * The Gradle plugin passes the build directory of its project.
     */
    fun run(args: Array<String>) {
        val root = Path.of(args.getOrElse(0) { "." })
        val target = GenerationTarget.parse(args.getOrElse(1) { "all" })
        generateInto(args.getOrNull(2)?.let(Path::of) ?: root.resolve(DEFAULT_BUILD_DIRECTORY), target)
    }

    /** Generates [target] beneath the `build` directory of [root]. */
    fun generate(root: Path, target: GenerationTarget = GenerationTarget.All) {
        generateInto(root.resolve(DEFAULT_BUILD_DIRECTORY), target)
    }

    /**
     * Generates [target] into one subdirectory of [buildDirectory] per format,
     * such as `latex`. Files that an earlier run created there and this one does
     * not are removed; files that were added by hand stay.
     */
    fun generateInto(buildDirectory: Path, target: GenerationTarget = GenerationTarget.All) {
        target.formats.forEach { format ->
            generateFormat(buildDirectory.toAbsolutePath().normalize(), format)
        }
    }

    private fun generateFormat(buildDirectory: Path, format: RenderFormat) {
        val formatName = format.directoryName
        val outputDirectory = buildDirectory.resolve(formatName)
        val listFile = buildDirectory.resolve(GeneratedFiles.listFileName(formatName))
        GeneratedFiles(outputDirectory, listFile).replace { directory ->
            CvRendererFactory.create(format).render(cv, directory)
            cv.photo?.let { photo ->
                val photoTarget = directory.resolve(photo.file).normalize()
                require(photoTarget.startsWith(directory)) {
                    "CV asset path must remain inside the $formatName output directory: ${photo.file}"
                }
                assetSource.copy(photo.file, photoTarget)
            }
        }
        report("Generated ${format.displayName} sources in $outputDirectory")
    }

    private companion object {
        const val DEFAULT_BUILD_DIRECTORY = "build"
    }
}

private val RenderFormat.directoryName: String
    get() = when (this) {
        RenderFormat.Latex -> "latex"
        RenderFormat.Web -> "web"
        RenderFormat.Markdown -> "markdown"
    }

private val RenderFormat.displayName: String
    get() = when (this) {
        RenderFormat.Latex -> "LaTeX"
        RenderFormat.Web -> "web portfolio"
        RenderFormat.Markdown -> "Markdown"
    }
