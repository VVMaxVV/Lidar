plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

group = "com.lidar"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    google()
}

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        val jvmMain by getting {
            dependencies {
                api(compose.desktop.currentOs)
                api("io.insert-koin:koin-core:4.2.2")
                implementation("org.jetbrains.compose.material:material-icons-extended-desktop:1.7.3")
            }
        }
        val jvmTest by getting {
            dependencies {
                implementation(compose.desktop.uiTestJUnit4)
                implementation(compose.desktop.currentOs)
                api("junit:junit:4.13.2")
                api("io.mockk:mockk:1.14.13")
            }
        }
    }
}
