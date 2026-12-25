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
                implementation(project(":domain"))
            }
        }
    }
}
