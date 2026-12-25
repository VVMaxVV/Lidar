plugins {
    id("lidar.kotlin")
}

kotlin {
    sourceSets {
        jvmTest.dependencies {
            implementation(libs.coroutines.test)
        }
        jvmMain.dependencies {
            implementation(project(":core"))
            implementation(project(":domain"))
        }
    }
}
