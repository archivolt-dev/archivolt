import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("archivolt.kotlin-jvm")
}

dependencies {
    implementation(project(":archivolt-core"))
}

tasks.named<KotlinCompile>("compileTestKotlin") {
    compilerOptions.optIn.add("dev.archivolt.core.ExperimentalArchivoltApi")
}

// Tests read the corpus from the repository; re-run them whenever it changes.
val corpusDirectory = rootProject.layout.projectDirectory.dir("corpus")
tasks.test {
    inputs.dir(corpusDirectory).withPropertyName("corpus").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("archivolt.corpus", corpusDirectory.asFile.absolutePath)
}
