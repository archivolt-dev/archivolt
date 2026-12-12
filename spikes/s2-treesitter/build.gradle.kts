import org.gradle.internal.os.OperatingSystem

plugins {
    id("archivolt.kotlin-jvm")
    application
}

dependencies {
    implementation(project(":s2-harness"))
    implementation(spikeLibs.jtreesitter)
}

kotlin {
    compilerOptions.optIn.add("dev.archivolt.core.ExperimentalArchivoltApi")
}

// jtreesitter ships no native code: the core library and both grammars are built here from pinned sources with zig.
val grammarSources = mapOf(
    "tree-sitter" to Triple("https://github.com/tree-sitter/tree-sitter.git", "v0.27.2", listOf("lib/src/lib.c")),
    "tree-sitter-java" to Triple("https://github.com/tree-sitter/tree-sitter-java.git", "v0.23.5", listOf("src/parser.c")),
    "tree-sitter-kotlin" to Triple("https://github.com/fwcd/tree-sitter-kotlin.git", "0.3.8", listOf("src/parser.c", "src/scanner.c")),
    // the 0.3.8 tag is 166 commits behind main (2026-10-31), which adds explicit backing fields; measured as a variant
    "tree-sitter-kotlin-main" to Triple("https://github.com/fwcd/tree-sitter-kotlin.git", "d6af96d2e23ef0a8ff5ab512864378cf08fba311", listOf("src/parser.c", "src/scanner.c")),
)
val cacheDirectory = rootProject.layout.projectDirectory.dir(".cache/treesitter")
val nativeDirectory = layout.buildDirectory.dir("native")
val operatingSystem = OperatingSystem.current()

val buildNativeLibraries by tasks.registering {
    description = "Clones tree-sitter and the Java/Kotlin grammars at pinned tags and compiles them with zig cc."
    outputs.dir(nativeDirectory)
    inputs.property("sources", grammarSources.toString())
    val cache = cacheDirectory.asFile
    val native = nativeDirectory.map { it.asFile }
    val libraryName = { name: String -> operatingSystem.getSharedLibraryName(name) }
    doLast {
        val out = native.get().apply { mkdirs() }
        fun run(directory: File, vararg command: String) {
            val process = ProcessBuilder(*command).directory(directory).inheritIO().start()
            check(process.waitFor() == 0) { "failed: ${command.joinToString(" ")}" }
        }
        grammarSources.forEach { (name, source) ->
            val (url, tag, files) = source
            val checkout = File(cache, "$name-$tag")
            if (!checkout.exists()) {
                checkout.mkdirs()
                run(checkout, "git", "init", "-q")
                run(checkout, "git", "fetch", "-q", "--depth", "1", url, tag)
                run(checkout, "git", "checkout", "-q", "FETCH_HEAD")
            }
            val includes = listOf("lib/include", "lib/src", "src").map { "-I" + File(checkout, it).path }
            run(checkout, "zig", "cc", "-shared", "-O2", "-o", File(out, libraryName(name)).path, *includes.toTypedArray(), *files.toTypedArray())
        }
    }
}

val nativeAccess = listOf("--enable-native-access=ALL-UNNAMED")

application {
    mainClass = "dev.archivolt.spikes.s2.treesitter.MainKt"
    applicationDefaultJvmArgs = nativeAccess
}

tasks.named<JavaExec>("run") {
    dependsOn(buildNativeLibraries)
    val native = nativeDirectory.map { it.asFile.absolutePath }
    systemProperty("archivolt.repository", rootProject.layout.projectDirectory.dir("..").asFile.absolutePath)
    systemProperty("archivolt.native", native.get())
    systemProperty("java.library.path", native.get())
    environment("PATH", native.get() + File.pathSeparator + System.getenv("PATH"))
    args(layout.projectDirectory.dir("results").asFile.absolutePath)
}

tasks.test {
    dependsOn(buildNativeLibraries)
    jvmArgs(nativeAccess)
    val native = nativeDirectory.map { it.asFile.absolutePath }
    systemProperty("archivolt.native", native.get())
    systemProperty("java.library.path", native.get())
    environment("PATH", native.get() + File.pathSeparator + System.getenv("PATH"))
}
