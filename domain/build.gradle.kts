plugins {
    id("lidar.kotlin")
}

kotlin {
    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
                api(libs.koin.core)
                api(libs.coroutines.core)
            }
        }
    }
}
