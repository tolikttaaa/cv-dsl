package cv.testing

import com.sun.net.httpserver.HttpServer
import com.sun.net.httpserver.SimpleFileServer
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Assumptions.abort
import org.openqa.selenium.By
import org.openqa.selenium.Dimension
import org.openqa.selenium.WebDriverException
import org.openqa.selenium.WebElement
import org.openqa.selenium.chrome.ChromeDriver
import org.openqa.selenium.chrome.ChromeOptions
import org.openqa.selenium.interactions.Actions
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Path
import java.util.Base64
import java.util.Properties

/**
 * Chrome with a generated site. It has no access to the internet, so the tests
 * do not depend on fonts and scripts of other servers.
 *
 * Without Chrome the tests are skipped. CI sets [REQUIRED_VARIABLE], which turns
 * the skip into a failure.
 */
internal class Browser private constructor(private val driver: ChromeDriver, private val server: HttpServer) :
    AutoCloseable {

    /** The part of the address after the page, for example `#projects`. */
    val hash: String get() = script("return location.hash") as String

    /** Opens the page with [suffix] in the address. */
    fun open(suffix: String = "") {
        // Without another page in between, a new hash would not load the page again.
        driver.get("about:blank")
        driver.get("http://$HOST:${server.address.port}/$suffix")
    }

    fun back() = driver.navigate().back()

    fun forward() = driver.navigate().forward()

    fun resize(width: Int, height: Int) = driver.manage().window().setSize(Dimension(width, height))

    /** Runs [code] in every page that is opened later, before the scripts of the page. */
    fun runBeforePage(code: String) {
        driver.executeCdpCommand("Page.addScriptToEvaluateOnNewDocument", mapOf("source" to code))
    }

    /** Sizes that a window cannot have, such as the one of a small phone. */
    fun emulateScreen(width: Int, height: Int) {
        val metrics = mapOf("width" to width, "height" to height, "deviceScaleFactor" to 1, "mobile" to false)
        driver.executeCdpCommand("Emulation.setDeviceMetricsOverride", metrics)
    }

    /** Shows the page with the styles of the printed page. */
    fun emulatePrinter() {
        driver.executeCdpCommand("Emulation.setEmulatedMedia", mapOf("media" to "print"))
    }

    /** Opens the page like a browser without JavaScript. The functions of this class still work. */
    fun openWithoutJavaScript() {
        disableJavaScript(true)
        open()
        // This does not run the scripts of the opened page, but axe-core needs it.
        disableJavaScript(false)
    }

    private fun disableJavaScript(disabled: Boolean) {
        driver.executeCdpCommand("Emulation.setScriptExecutionDisabled", mapOf("value" to disabled))
    }

    /** Presses the keys one after another, or together if the first one is a modifier. */
    fun press(vararg keys: CharSequence) {
        if (keys.size == 1) Actions(driver).sendKeys(*keys).perform()
        else Actions(driver).keyDown(keys.first()).sendKeys(*keys.drop(1).toTypedArray()).keyUp(keys.first()).perform()
    }

    fun click(selector: String) = driver.findElement(By.cssSelector(selector)).click()

    /** The visible elements that match [selector]. */
    fun visible(selector: String): List<WebElement> =
        driver.findElements(By.cssSelector(selector)).filter { it.isDisplayed }

    fun script(code: String): Any? = driver.executeScript(code)

    /** Waits until [condition] holds, because the browser handles a new address later than the click. */
    fun waitUntil(description: String, condition: () -> Boolean) {
        val end = System.nanoTime() + WAIT_NANOS
        while (!condition()) {
            if (System.nanoTime() > end) fail<Unit>("Waited in vain for: $description")
            Thread.sleep(PAUSE_MILLIS)
        }
    }

    /** Text of the page as it is printed. */
    fun printedText(): String {
        val data = driver.executeCdpCommand("Page.printToPDF", emptyMap<String, Any>()).getValue("data") as String
        return Loader.loadPDF(Base64.getDecoder().decode(data)).use { PDFTextStripper().getText(it) }
    }

    /** Everything that axe-core reports for the current state of the page. */
    fun accessibilityProblems(): List<String> {
        script(axe)
        val problems = driver.executeAsyncScript(
            """
            const done = arguments[0];
            axe.run().then(
              result => done(result.violations.flatMap(rule =>
                rule.nodes.map(node => rule.id + ': ' + node.html + ' ' + node.failureSummary))),
              error => done(['axe failed: ' + error]));
            """.trimIndent(),
        )
        return (problems as List<*>).map { it.toString() }
    }

    override fun close() {
        driver.quit()
        server.stop(0)
    }

    companion object {
        const val REQUIRED_VARIABLE = "CV_DSL_REQUIRE_BROWSER"

        // Not the loopback address of Java, which can be the one of IPv6.
        private const val HOST = "127.0.0.1"
        private const val WAIT_NANOS = 5_000_000_000L
        private const val PAUSE_MILLIS = 20L

        private val axe: String by lazy {
            val version = Properties().apply { load(resource("maven/org.webjars.npm/axe-core/pom.properties")) }
            resource("resources/webjars/axe-core/${version["version"]}/axe.min.js").reader().readText()
        }

        private fun resource(path: String) =
            checkNotNull(Browser::class.java.getResourceAsStream("/META-INF/$path")) { "$path is not on the classpath" }

        /** Opens the page in [site] in a new browser window. */
        fun open(site: Path): Browser {
            val driver = start()
            val address = InetSocketAddress(InetAddress.getByName(HOST), 0)
            val server = SimpleFileServer
                .createFileServer(address, site.toRealPath(), SimpleFileServer.OutputLevel.NONE)
            server.start()
            return Browser(driver, server)
        }

        private fun start(): ChromeDriver {
            val options = ChromeOptions().addArguments(
                "--headless=new", "--window-size=1400,900", "--host-resolver-rules=MAP * ~NOTFOUND , EXCLUDE $HOST",
            )
            return try {
                ChromeDriver(options)
            } catch (error: WebDriverException) {
                val reason = "Chrome cannot be started: ${error.message}"
                if (System.getenv(REQUIRED_VARIABLE).toBoolean()) fail(reason, error) else abort(reason)
            }
        }
    }
}
