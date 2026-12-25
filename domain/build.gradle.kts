plugins {
    id("lidar.kotlin")
}

kotlin {
    sourceSets {
        val jvmTest by getting {
            dependencies {
                implementation(libs.coroutines.test)
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
                api(libs.koin.core)
                api(libs.coroutines.core)
            }
        }
    }
}
