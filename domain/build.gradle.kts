plugins {
    id("lidar.kotlin")
    id("lidar.compose")
}

kotlin {
    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
            }
        }
    }
}
