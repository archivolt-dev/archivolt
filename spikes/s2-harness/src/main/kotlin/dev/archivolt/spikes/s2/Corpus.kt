package dev.archivolt.spikes.s2

import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.readLines
import kotlin.io.path.relativeTo
import kotlin.io.path.walk

/** One source of the mini ground truth: a checked-out repository and its expected facts. */
data class CorpusSource(
    val repositoryId: String,
    val root: Path,
    val sourceRoots: List<String>,
    val groundTruth: Path,
) {
    /** Java and Kotlin files under [sourceRoots], with paths relative to [root]. */
    fun files(): List<SourceFile> = sourceRoots.map(root::resolve).filter { it.exists() }
        .flatMap { directory -> directory.walk().filter { it.isRegularFile() }.toList() }
        .mapNotNull { file ->
            val language = when (file.extension) {
                "java" -> Language.JAVA
                "kt" -> Language.KOTLIN
                else -> return@mapNotNull null
            }
            SourceFile(repositoryId, file.relativeTo(root).invariantSeparatorsPathString, language)
        }
        .sortedBy { it.path }
}

/** Locations of the corpus inside the Archivolt repository, and checkouts of the pinned reference projects. */
class Corpus(private val repository: Path, private val cache: Path) {
    private val corpus = repository.resolve("corpus")

    fun sources(): List<CorpusSource> = listOf(
        CorpusSource("spring-petclinic", checkout("spring-petclinic"), listOf("src/main"), corpus.resolve("spike-gt/c1-petclinic.json")),
        CorpusSource(
            "spring-petclinic-kotlin",
            checkout("spring-petclinic-kotlin"),
            listOf("src/main"),
            corpus.resolve("spike-gt/c3-petclinic-kotlin.json"),
        ),
        CorpusSource("spike-edge-cases", corpus.resolve("spike-edge-cases"), listOf("."), corpus.resolve("spike-gt/edge-cases.json")),
    )

    /** Checks out the project [name] from `corpus/manifest.yaml` at its pinned commit, once. */
    fun checkout(name: String): Path {
        val project = manifest().getValue(name)
        val target = cache.resolve(name)
        val head = target.resolve(".git")
        if (head.exists() && git(target, "rev-parse", "HEAD").trim() == project.commit) return target
        target.toFile().mkdirs()
        git(target, "init", "-q")
        git(target, "fetch", "-q", "--depth", "1", project.url, project.commit)
        git(target, "checkout", "-q", "FETCH_HEAD")
        return target
    }

    private data class Pinned(val url: String, val commit: String)

    /** Minimal reader for the flat project list in the manifest (no YAML library in the spike). */
    private fun manifest(): Map<String, Pinned> {
        val projects = mutableMapOf<String, Pinned>()
        var name: String? = null
        var url: String? = null
        for (line in corpus.resolve("manifest.yaml").readLines()) {
            val (key, value) = Regex("""^\s*-?\s*(\w+):\s*(\S+)""").find(line)?.destructured ?: continue
            when (key) {
                "name" -> name = value
                "url" -> url = value
                "commit" -> projects[requireNotNull(name)] = Pinned(requireNotNull(url), value)
            }
        }
        return projects
    }

    private fun git(directory: Path, vararg arguments: String): String {
        val process = ProcessBuilder(listOf("git", *arguments)).directory(directory.toFile()).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "git ${arguments.joinToString(" ")} failed: $output" }
        return output
    }

    companion object {
        /** The corpus of the repository this build lives in; checkouts go to `spikes/.cache/`. */
        fun ofRepository(repository: Path = Path(System.getProperty("archivolt.repository", "..")).toAbsolutePath().normalize()) =
            Corpus(repository, repository.resolve("spikes/.cache"))
    }
}
