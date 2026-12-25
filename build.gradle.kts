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

// build-logic is a build of its own: the tasks of this one do not include its tasks
listOf("ktlintCheck", "ktlintFormat").forEach { name ->
    tasks.named(name) { dependsOn(gradle.includedBuild("build-logic").task(":$name")) }
}
