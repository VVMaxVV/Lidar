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
            api(libs.koin.core)
            api(libs.coroutines.core)
        }
    }
}
