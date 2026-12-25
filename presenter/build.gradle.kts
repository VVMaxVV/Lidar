plugins {
    id("lidar.kotlin")
    id("lidar.compose")
}

kotlin {
    sourceSets {
        val jvmTest by getting {
            dependencies {
                implementation(project(":data"))
                implementation(libs.coroutines.debug)
                implementation(libs.coroutines.test)
                implementation(compose.desktop.uiTestJUnit4)
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
                implementation(project(":domain"))
                implementation(compose.desktop.currentOs)
                implementation(libs.material.icons.extended)
            }
        }
    }
}

// Benchmarks run only on request: ./gradlew :presenter:jvmTest -Pbenchmark=<label>
tasks.named<Test>("jvmTest") {
    failOnNoDiscoveredTests = false
    val label = providers.gradleProperty("benchmark").orNull
    if (label == null) {
        exclude("**/benchmark/**")
    } else {
        outputs.upToDateWhen { false }
        forkEvery = 1
        jvmArgs("-Xms512m", "-Xmx512m", "-XX:+EnableDynamicAgentLoading")
        systemProperty("benchmark.out", rootProject.file("benchmarks/raw/$label.txt").absolutePath)
        systemProperty("benchmark.probes", providers.gradleProperty("probes").isPresent)
    }
}
