import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("archivolt.kotlin-serialization")
}

dependencies {
    api(libs.kotlinx.serialization.json)
}

// The IR is experimental until spike S2 settles it; only core's own tests opt in globally.
tasks.named<KotlinCompile>("compileTestKotlin") {
    compilerOptions.optIn.add("dev.archivolt.core.ExperimentalArchivoltApi")
}
