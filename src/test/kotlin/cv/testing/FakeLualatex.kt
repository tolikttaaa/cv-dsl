package cv.testing

import java.nio.file.Path
import kotlin.io.path.writeText

/**
 * Creates a shell script at [script] that behaves like LuaLaTeX, so no TeX
 * installation is needed. It writes an empty `cv.pdf` and, when [marks] is set,
 * `cv.pagemarks` (with `\n` escapes) into the output directory.
 */
internal fun fakeLualatex(script: Path, marks: String? = null): Path {
    script.writeText(
        """
        #!/bin/sh
        for arg in "$@"; do
          case "${'$'}arg" in -output-directory=*) out="${'$'}{arg#*=}";; esac
        done
        [ -n "${'$'}out" ] || exit 0
        : > "${'$'}out/cv.pdf"
        ${marks?.let { "printf '$it' > \"${'$'}out/cv.pagemarks\"" }.orEmpty()}
        """.trimIndent(),
    )
    script.toFile().setExecutable(true)
    return script
}
