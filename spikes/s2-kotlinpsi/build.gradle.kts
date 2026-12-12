plugins {
    id("archivolt.kotlin-jvm")
    application
}

dependencies {
    implementation(project(":s2-harness"))
    implementation(spikeLibs.kotlin.compiler.embeddable)
}

kotlin {
    compilerOptions.optIn.addAll(
        "dev.archivolt.core.ExperimentalArchivoltApi",
        // the compiler environment API is marked for rework in Kotlin 2.5; there is no stable alternative for PSI parsing
        "org.jetbrains.kotlin.CoreEnvironmentDeprecation",
        "org.jetbrains.kotlin.config.CompilerConfiguration.Internals",
        "org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi",
    )
}

application {
    mainClass = "dev.archivolt.spikes.s2.kotlinpsi.MainKt"
}

tasks.named<JavaExec>("run") {
    systemProperty("archivolt.repository", rootProject.layout.projectDirectory.dir("..").asFile.absolutePath)
    args(layout.projectDirectory.dir("results").asFile.absolutePath)
}
