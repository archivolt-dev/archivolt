plugins {
    id("archivolt.kotlin-jvm")
    application
}

dependencies {
    implementation(project(":s2-harness"))
    implementation(spikeLibs.javaparser.core)
    implementation(spikeLibs.javaparser.symbol.solver)
}

kotlin {
    compilerOptions.optIn.add("dev.archivolt.core.ExperimentalArchivoltApi")
}

application {
    mainClass = "dev.archivolt.spikes.s2.javaparser.MainKt"
}

tasks.named<JavaExec>("run") {
    systemProperty("archivolt.repository", rootProject.layout.projectDirectory.dir("..").asFile.absolutePath)
    args(layout.projectDirectory.dir("results").asFile.absolutePath)
}
