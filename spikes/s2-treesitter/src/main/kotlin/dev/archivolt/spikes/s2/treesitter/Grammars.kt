package dev.archivolt.spikes.s2.treesitter

import io.github.treesitter.jtreesitter.Language
import java.lang.foreign.Arena
import java.lang.foreign.SymbolLookup
import kotlin.io.path.Path

/** Java and Kotlin grammars loaded from the native libraries built by `buildNativeLibraries`. */
class Grammars(val java: Language, val kotlin: Language) {
    companion object {
        fun load(): Grammars {
            val native = Path(System.getProperty("archivolt.native"))
            fun language(library: String, symbol: String) =
                Language.load(SymbolLookup.libraryLookup(native.resolve(System.mapLibraryName(library)), Arena.global()), symbol)
            return Grammars(language("tree-sitter-java", "tree_sitter_java"), language("tree-sitter-kotlin", "tree_sitter_kotlin"))
        }
    }
}
