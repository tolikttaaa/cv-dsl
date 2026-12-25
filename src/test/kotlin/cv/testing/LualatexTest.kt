package cv.testing

import org.opentest4j.AssertionFailedError
import org.opentest4j.TestAbortedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LualatexTest {
    private val missing = listOf("definitely-not-a-real-lualatex-command")

    @Test
    fun `a missing LuaLaTeX skips the test by default`() {
        assertFailsWith<TestAbortedException> { Lualatex.executable(missing, required = false) }
    }

    @Test
    fun `a missing LuaLaTeX fails the test when it is required`() {
        val error = assertFailsWith<AssertionFailedError> { Lualatex.executable(missing, required = true) }

        assertTrue(error.message.orEmpty().contains("LuaLaTeX is not installed, but CV_DSL_REQUIRE_LATEX is set"))
        assertTrue(error.message.orEmpty().contains(missing.single()))
    }

    @Test
    fun `the first runnable candidate is used`() {
        assertEquals("java", Lualatex.executable(missing + "java", required = true))
    }
}
