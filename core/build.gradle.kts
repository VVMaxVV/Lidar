plugins {
    id("lidar.kotlin")
    id("lidar.compose")
}

kotlin {
    sourceSets {
        val jvmMain by getting {
            dependencies {
                api(compose.desktop.currentOs)
                api(libs.koin.core)
                implementation(libs.material.icons.extended)
            }
        }
        val jvmTest by getting {
            dependencies {
                implementation(compose.desktop.uiTestJUnit4)
                implementation(compose.desktop.currentOs)
            }
        }
    }
}
