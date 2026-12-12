import java.net.URI

plugins {
    id("archivolt.kotlin-jvm")
    antlr
    application
}

dependencies {
    implementation(project(":s2-harness"))
    antlr(spikeLibs.antlr.tool)
    implementation(spikeLibs.antlr.runtime)
}

kotlin {
    compilerOptions.optIn.add("dev.archivolt.core.ExperimentalArchivoltApi")
}

// Grammars are fetched from antlr/grammars-v4 at a pinned commit (Java: BSD, Kotlin: Apache 2.0), not copied here.
val grammarsCommit = "3c1a786e186aae5323f3336a2a0a10b73ec8dcd7"
val grammarFiles = listOf(
    "java/java/JavaLexer.g4", "java/java/JavaParser.g4", "java/java/Java/JavaParserBase.java",
    "kotlin/kotlin/KotlinLexer.g4", "kotlin/kotlin/KotlinParser.g4", "kotlin/kotlin/UnicodeClasses.g4",
)
val generatedPackage = "dev.archivolt.spikes.s2.antlr.generated"
val grammarDirectory = layout.buildDirectory.dir("grammars")

val fetchGrammars by tasks.registering {
    description = "Downloads the Java and Kotlin grammars from grammars-v4 at the pinned commit."
    inputs.property("commit", grammarsCommit)
    outputs.dir(grammarDirectory)
    val target = grammarDirectory.map { it.asFile }
    doLast {
        val directory = target.get().apply { mkdirs() }
        grammarFiles.forEach { path ->
            val text = URI("https://raw.githubusercontent.com/antlr/grammars-v4/$grammarsCommit/$path").toURL().readText()
            val name = path.substringAfterLast('/')
            val content = if (name.endsWith(".java")) "package $generatedPackage;\n$text" else text
            File(directory, name).writeText(content)
        }
    }
}

val generatedDirectory = layout.buildDirectory.dir("generated-src/antlr")

// The built-in `antlr` plugin passes one -lib directory; the Kotlin lexer imports UnicodeClasses and the parsers need
// the lexers' .tokens files, so the tool runs directly in the grammar directory.
val generateParsers by tasks.registering(JavaExec::class) {
    dependsOn(fetchGrammars)
    inputs.dir(grammarDirectory)
    outputs.dir(generatedDirectory)
    classpath = configurations["antlr"]
    mainClass = "org.antlr.v4.Tool"
    workingDir(grammarDirectory)
    val output = generatedDirectory.get().dir(generatedPackage.replace('.', '/')).asFile
    args("-o", output.absolutePath, "-package", generatedPackage, "-visitor", "-no-listener", "-lib", ".")
    args("JavaLexer.g4", "JavaParser.g4", "KotlinLexer.g4", "KotlinParser.g4")
    doLast { grammarDirectory.get().file("JavaParserBase.java").asFile.copyTo(File(output, "JavaParserBase.java"), overwrite = true) }
}

sourceSets.main {
    java.srcDir(generatedDirectory)
}

tasks.generateGrammarSource { enabled = false }
tasks.compileJava { dependsOn(generateParsers) }

tasks.named("compileKotlin") { dependsOn(generateParsers) }

application {
    mainClass = "dev.archivolt.spikes.s2.antlr.MainKt"
}

tasks.named<JavaExec>("run") {
    systemProperty("archivolt.repository", rootProject.layout.projectDirectory.dir("..").asFile.absolutePath)
    args(layout.projectDirectory.dir("results").asFile.absolutePath)
}
