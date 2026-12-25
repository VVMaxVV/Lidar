import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("lidar.kotlin")
    id("lidar.compose")
}

kotlin {
    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
                implementation(project(":data"))
                implementation(project(":domain"))
                implementation(project(":presenter"))
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Lidar"
            packageVersion = version.toString()
        }
    }
}
