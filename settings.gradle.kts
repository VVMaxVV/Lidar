pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }

    plugins {
        kotlin("multiplatform").version(extra["kotlin.version"] as String)
        id("org.jetbrains.compose").version(extra["compose.version"] as String)
        id("org.jetbrains.kotlin.plugin.compose").version(extra["kotlin.version"] as String)
        id("org.jlleitschuh.gradle.ktlint") version "15.0.1" apply false
    }
}

rootProject.name = "Lidar"

include("core")
include("data")
include("domain")
include("presenter")
