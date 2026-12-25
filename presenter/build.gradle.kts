plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

group = "com.lidar"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    google()
}

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        val jvmTest by getting {
            dependencies {
                implementation(project(":data"))
                implementation("junit:junit:4.13.2")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-debug:1.11.0")
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(project(":core"))
                implementation(project(":domain"))

                implementation("tech.annexflow.compose:constraintlayout-compose-multiplatform:0.8.3")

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
