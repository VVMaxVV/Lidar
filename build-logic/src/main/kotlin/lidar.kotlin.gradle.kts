// Setup shared by all modules

import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    kotlin("multiplatform")
    id("org.jlleitschuh.gradle.ktlint")
}

group = "com.lidar"
// The installer version too. MSI and DMG need a numeric MAJOR.MINOR.PATCH with MAJOR >= 1
version = "1.0.0"

repositories {
    mavenCentral()
    google()
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        jvmTest.dependencies {
            implementation(libs.findLibrary("junit").get())
        }
    }
}

// The log of the CI is all there is to find out why a test has failed there
tasks.withType<Test>().configureEach {
    testLogging { exceptionFormat = TestExceptionFormat.FULL }
}
