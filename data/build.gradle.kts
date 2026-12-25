plugins {
    id("lidar.kotlin")
}

kotlin {
    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
                implementation(project(":domain"))
            }
        }
    }
}
