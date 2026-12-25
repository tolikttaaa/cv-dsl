package cv.render

import cv.model.CodeHost
import cv.model.Organization
import cv.render.latex.LatexValues
import cv.render.markdown.MarkdownText
import cv.render.web.renderWeb
import kotlin.test.Test
import kotlin.test.assertEquals

class RepositoryOrganizationTest {
    private val engine = Organization.repository(CodeHost.GITHUB, "ada", "engine")

    @Test
    fun `repository factory names the repository and links to it on its host`() {
        assertEquals(Organization("engine", "https://github.com/ada/engine", CodeHost.GITHUB), engine)
        assertEquals(
            "https://gitlab.com/ada/notes",
            Organization.repository(CodeHost.GITLAB, "ada", "notes").url,
        )
        assertEquals(
            "https://bitbucket.org/ada/tables",
            Organization.repository(CodeHost.BITBUCKET, "ada", "tables").url,
        )
    }

    @Test
    fun `LaTeX passes the host with its icon and name inside the link`() {
        assertEquals(
            """\cvdslLink{https://github.com/ada/engine}{engine\cvdslCodeHost{github}{GitHub}}""",
            LatexValues.organization(engine),
        )
        assertEquals(
            """notes\cvdslCodeHost{gitlab}{GitLab}""",
            LatexValues.organization(Organization("notes", host = CodeHost.GITLAB)),
        )
        assertEquals(
            """tables\cvdslCodeHost{bitbucket}{Bitbucket}""",
            LatexValues.organization(Organization("tables", host = CodeHost.BITBUCKET)),
        )
    }

    @Test
    fun `web appends the host name and brand icon in the same style inside the link`() {
        assertEquals(
            "<a href=\"https://github.com/ada/engine\" target=\"_blank\" rel=\"noopener\">" +
                "<strong>engine | GitHub <i class=\"fa-brands fa-github\" aria-hidden=\"true\"></i></strong></a>",
            engine.renderWeb(emphasized = true),
        )
        assertEquals(
            "notes | GitLab <i class=\"fa-brands fa-gitlab\" aria-hidden=\"true\"></i>",
            Organization("notes", host = CodeHost.GITLAB).renderWeb(emphasized = false),
        )
        assertEquals(
            "tables | Bitbucket <i class=\"fa-brands fa-bitbucket\" aria-hidden=\"true\"></i>",
            Organization("tables", host = CodeHost.BITBUCKET).renderWeb(emphasized = false),
        )
    }

    @Test
    fun `Markdown appends the host name inside the link`() {
        assertEquals("[engine \\| GitHub](https://github.com/ada/engine)", MarkdownText.organization(engine))
        val notes = Organization("notes", host = CodeHost.GITLAB)
        assertEquals("notes \\| GitLab", MarkdownText.organization(notes))
    }

    @Test
    fun `organizations without a host render as before`() {
        val plain = Organization("Azul", "https://www.azul.com/")
        assertEquals("""\cvdslLink{https://www.azul.com/}{Azul}""", LatexValues.organization(plain))
        assertEquals(
            "<a href=\"https://www.azul.com/\" target=\"_blank\" rel=\"noopener\"><strong>Azul</strong></a>",
            plain.renderWeb(emphasized = true),
        )
        assertEquals("[Azul](https://www.azul.com/)", MarkdownText.organization(plain))
    }
}
