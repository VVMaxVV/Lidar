plugins {
    `kotlin-dsl`
    alias(libs.plugins.ktlint)
}

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.compose.gradle.plugin)
    implementation(libs.compose.compiler.gradle.plugin)
    implementation(libs.ktlint.gradle.plugin)
}

ktlint {
    filter {
        // kotlin-dsl generates these, they are not ours to format
        exclude { "generated-sources" in it.file.path }
    }
}
