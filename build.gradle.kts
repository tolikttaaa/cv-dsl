import com.vanniktech.maven.publish.GradlePublishPlugin
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.plugin.compatibility.compatibility
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

// Standalone reusable toolkit and Gradle plugin. Consumers apply
// io.github.tolikttaaa.cv-dsl, which adds the artifact tasks and this library.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
    alias(libs.plugins.plugin.publish)
    alias(libs.plugins.maven.publish)
    jacoco
}

group = "io.github.tolikttaaa"
version = providers.gradleProperty("cvDslVersion")
    .orElse(providers.environmentVariable("CV_DSL_VERSION"))
    .orElse(libs.versions.cv.dsl)
    .map { it.removePrefix("v") }
    .get()

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
    // Older than the compiler of this build, so consumers are not forced to
    // use the same Kotlin version.
    val artifactKotlin = libs.versions.artifact.kotlin.get()
    coreLibrariesVersion = artifactKotlin
    compilerOptions {
        val level = KotlinVersion.fromVersion(artifactKotlin.substringBeforeLast('.'))
        languageVersion.set(level)
        apiVersion.set(level)
    }
}

// WebPageTest checks the page of the simple example.
kotlin.sourceSets.test { kotlin.srcDir("examples/simple/src/main/kotlin") }

java {
    withSourcesJar()
    withJavadocJar()
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test-junit5"))
    testImplementation(gradleTestKit())
    testImplementation(libs.pdfbox)
    testImplementation(libs.selenium.chrome)
    testRuntimeOnly(libs.axe.core)
    testImplementation("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
}

gradlePlugin {
    website.set("https://github.com/tolikttaaa/cv-dsl")
    vcsUrl.set("https://github.com/tolikttaaa/cv-dsl")
    plugins {
        // The older id cv.dsl.generation is a plain descriptor under
        // src/main/resources/META-INF/gradle-plugins.
        create("cvDsl") {
            id = "io.github.tolikttaaa.cv-dsl"
            implementationClass = "cv.gradle.CvDslPlugin"
            displayName = "CV DSL"
            description = "Write a CV in a type-safe Kotlin DSL and generate a static portfolio site, " +
                "a LuaLaTeX PDF and a Markdown document from it."
            tags.set(listOf("cv", "resume", "dsl", "latex", "pdf"))
            compatibility {
                features {
                    configurationCache = true
                }
            }
        }
    }
}

// CvDslPlugin adds the library in its own version.
tasks.processResources {
    val coordinates = "${project.group}:${project.name}:${project.version}"
    inputs.property("coordinates", coordinates)
    filesMatching("cv/gradle/artifact.properties") { expand("coordinates" to coordinates) }
}

// The Javadoc tool finds nothing in Kotlin sources, so the jar holds the Dokka pages.
tasks.named<Jar>("javadocJar") {
    from(tasks.dokkaGeneratePublicationHtml)
}

extensions.configure<DetektExtension> {
    toolVersion = libs.versions.detekt.get()
    buildUponDefaultConfig = true
    parallel = true
}

tasks.withType<Detekt>().configureEach {
    reports {
        checkstyle.required.set(true)
        html.required.set(true)
        sarif.required.set(true)
        markdown.required.set(true)
    }
}

tasks.test {
    useJUnitPlatform()
    // As an input, because a cached run that skipped the LaTeX or browser tests must
    // not satisfy the CI job that requires them. Setting any variable below makes the
    // configuration cache store all of them, so these two are read again here.
    for (variable in listOf("CV_DSL_REQUIRE_LATEX", "CV_DSL_REQUIRE_BROWSER")) {
        val required = providers.environmentVariable(variable).orElse("false").get()
        inputs.property(variable, required)
        environment(variable, required)
    }
    // By default, Selenium reports its usage and downloads Chrome if it is missing.
    environment("SE_AVOID_STATS", "true")
    environment("SE_AVOID_BROWSER_DOWNLOAD", "true")
    // ContractReferenceTest and HtmlTemplateTest read them.
    inputs.files("docs/contract.md", "docs/architecture.md").withPathSensitivity(PathSensitivity.RELATIVE)
    finalizedBy(tasks.jacocoTestReport)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.withType<JacocoReport>().configureEach {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
}

tasks.withType<JacocoCoverageVerification>().configureEach {
    dependsOn(tasks.test)
    violationRules {
        rule {
            limit {
                minimum = libs.versions.minimum.coverage.get().toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

mavenPublishing {
    configure(GradlePublishPlugin())
    // Uploads wait for a manual "Publish" in the Central Portal, see docs/releasing.md.
    publishToMavenCentral()
    // Only the publish workflow has the key; JitPack and local builds stay unsigned.
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()
}

publishing {
    repositories {
        // Lets examples/published test the exact artifacts before they are uploaded.
        maven {
            name = "releaseCheck"
            url = uri(layout.buildDirectory.dir("release-check"))
        }
    }
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("cv-dsl")
            description.set("A type-safe Kotlin DSL that renders one CV model as a static portfolio and LuaLaTeX PDF sources.")
            url.set("https://github.com/tolikttaaa/cv-dsl")
            licenses {
                license {
                    name.set("MIT License")
                    url.set("https://opensource.org/license/mit")
                }
            }
            developers {
                developer {
                    id.set("tolikttaaa")
                    name.set("Anatolii Anishchenko")
                    url.set("https://github.com/tolikttaaa")
                }
            }
            scm {
                connection.set("scm:git:https://github.com/tolikttaaa/cv-dsl.git")
                developerConnection.set("scm:git:ssh://git@github.com/tolikttaaa/cv-dsl.git")
                url.set("https://github.com/tolikttaaa/cv-dsl")
            }
        }
    }
}
