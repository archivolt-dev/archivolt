import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("archivolt.kotlin-serialization")
}

dependencies {
    api("dev.archivolt:archivolt-core")
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.optIn.add("dev.archivolt.core.ExperimentalArchivoltApi")
}

tasks.test {
    systemProperty("archivolt.repository", rootProject.layout.projectDirectory.dir("..").asFile.absolutePath)
}
