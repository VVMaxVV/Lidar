// Setup shared by all modules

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
        val jvmTest by getting {
            dependencies {
                implementation(libs.findLibrary("junit").get())
            }
        }
    }
}
