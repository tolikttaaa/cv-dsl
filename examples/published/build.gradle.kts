import cv.model.RenderTarget

plugins {
    kotlin("jvm")
    id("io.github.tolikttaaa.cv-dsl")
}

kotlin {
    jvmToolchain(21)
}

cvGeneration {
    mainClass.set("example.MainKt")
    formats.set(setOf(RenderTarget.MARKDOWN))
}
