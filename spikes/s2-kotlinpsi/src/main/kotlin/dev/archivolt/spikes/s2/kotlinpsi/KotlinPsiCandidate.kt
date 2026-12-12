package dev.archivolt.spikes.s2.kotlinpsi

import dev.archivolt.core.ir.Fact
import dev.archivolt.core.ir.Language
import dev.archivolt.core.port.SourceFile
import dev.archivolt.spikes.s2.Candidate
import dev.archivolt.spikes.s2.SpringRules
import org.jetbrains.kotlin.cli.extensionsStorage
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.jetbrains.kotlin.com.intellij.lang.java.JavaLanguage
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.com.intellij.psi.PsiFileFactory
import org.jetbrains.kotlin.com.intellij.psi.PsiJavaFile
import org.jetbrains.kotlin.config.CommonConfigurationKeys
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.psi.KtPsiFactory
import java.nio.file.Path
import kotlin.io.path.readText

/**
 * Kotlin compiler PSI (kotlin-compiler-embeddable): the compiler's own Kotlin parser plus the IntelliJ Java parser
 * bundled with it, used for syntax only (no classpath, no semantic analysis).
 */
class KotlinPsiCandidate : Candidate {
    override val name = "kotlinpsi"

    private val environment = KotlinCoreEnvironment.createForProduction(
        Disposer.newDisposable("s2-kotlinpsi"),
        CompilerConfiguration().apply {
            put(CommonConfigurationKeys.MODULE_NAME, "s2-kotlinpsi")
            // required since Kotlin 2.x even when no compiler plugins are used
            extensionsStorage = CompilerPluginRegistrar.ExtensionStorage()
        },
        EnvironmentConfigFiles.JVM_CONFIG_FILES,
    )
    private val kotlinFactory = KtPsiFactory(environment.project, markGenerated = false)
    private val fileFactory = PsiFileFactory.getInstance(environment.project)

    override fun extract(root: Path, files: List<SourceFile>): List<Fact> {
        if (files.isEmpty()) return emptyList()
        val models = files.map { file ->
            val text = root.resolve(file.path).readText().replace("\r\n", "\n")
            when (file.language) {
                Language.KOTLIN -> KotlinPsiReader(file.path, text).read(kotlinFactory.createFile(file.path.substringAfterLast('/'), text))
                Language.JAVA -> JavaPsiReader(file.path, text).read(
                    fileFactory.createFileFromText(file.path.substringAfterLast('/'), JavaLanguage.INSTANCE, text) as PsiJavaFile,
                )
            }
        }
        return SpringRules(files.first().repositoryId, name, models).facts()
    }
}

/** 1-based line of a character offset. */
internal fun lineOf(text: String, offset: Int): Int = 1 + (0 until offset.coerceAtMost(text.length)).count { text[it] == '\n' }
