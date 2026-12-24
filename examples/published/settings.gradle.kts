// A clean consumer of the published artifacts: unlike ../simple, it never sees
// the sources of this repository. CI and the publish workflow run it with:
//   -PcvDslVersion      version to test
//   -PcvDslRepository   repository to test before the artifacts are released
//   -PkotlinVersion     Kotlin version of the consumer
pluginManagement {
    val cvDslVersion = providers.gradleProperty("cvDslVersion")
    val cvDslRepository = providers.gradleProperty("cvDslRepository")
    val kotlinVersion = providers.gradleProperty("kotlinVersion")
    repositories {
        if (cvDslRepository.isPresent) maven(cvDslRepository.get())
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("org.jetbrains.kotlin.jvm") version kotlinVersion.get()
        id("io.github.tolikttaaa.cv-dsl") version cvDslVersion.get()
    }
}

dependencyResolutionManagement {
    val cvDslRepository = providers.gradleProperty("cvDslRepository")
    repositories {
        if (cvDslRepository.isPresent) maven(cvDslRepository.get())
        mavenCentral()
    }
}

rootProject.name = "cv-dsl-published-example"
