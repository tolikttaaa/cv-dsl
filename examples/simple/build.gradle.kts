plugins {
    alias(libs.plugins.kotlin.jvm)
    application
    // Also adds the cv-dsl library; the included build supplies both.
    id("io.github.tolikttaaa.cv-dsl")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("example.MainKt")
}

cvGeneration {
    mainClass.set("example.MainKt")
}
